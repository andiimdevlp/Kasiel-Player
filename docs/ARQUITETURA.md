# Arquitetura do Kasiel-Player

## Visão geral

```
┌──────────────────────────────────────────────────────────────┐
│ Compose (MainScreen, telas, componentes)                     │
│  LibraryViewModel            PlaybackViewModel               │
└───────────────┬──────────────────────────┬───────────────────┘
                │                          │
┌───────────────▼──────────────┐  ┌────────▼───────────────────┐
│ MusicRepository              │  │ MediaController (Media3)    │
│ PlaylistDb (SQLite)          │  │   ↕                         │
│ CoverRepository (HTTP+disco) │  │ PlaybackService              │
└───────────────┬──────────────┘  │  └ ExoPlayer + FftTap        │
                │                 └────────┬───────────────────┘
        MediaStore / filesDir               │
                                  Notificação / BT / lockscreen
```

O app é um único módulo Gradle, sem injeção de dependência: `KasielApp` cria um `AppContainer`
com `AppPrefs`, `PlaylistDb`, `MusicRepository`, `CoverRepository` e `MediaDeleter`.

## Modelo de dados

### `Track`

```kotlin
data class Track(
    val id: Long,            // _ID do MediaStore
    val volume: String,      // external_primary, 1234-5678...
    val uri: String,         // content://media/<volume>/audio/media/<id>
    val title: String, artist: String, album: String, albumId: Long,
    val durationMs: Long, sizeBytes: Long, dateAdded: Long,
    val folderKey: String,   // "<volume>|<caminho relativo>"
    val folderLabel: String, folderPath: String,
    ...
) {
    val key: String = "$volume:$id"   // identidade lógica usada nas playlists
}
```

`key` inclui o volume porque `_ID` só é único dentro de um volume do MediaStore (interno e
cartão SD podem ter o mesmo número).

### Playlists e favoritas

```sql
CREATE TABLE playlists (
    _id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL COLLATE NOCASE UNIQUE,
    created_at INTEGER NOT NULL
);

CREATE TABLE playlist_tracks (
    playlist_id INTEGER NOT NULL,
    track_key TEXT NOT NULL,          -- "volume:id"
    added_at INTEGER NOT NULL,
    PRIMARY KEY (playlist_id, track_key),
    FOREIGN KEY (playlist_id) REFERENCES playlists(_id) ON DELETE CASCADE
);

CREATE TABLE favorites (
    track_key TEXT PRIMARY KEY,
    added_at INTEGER NOT NULL
);
```

**Não existe coluna de caminho, URI ou blob de áudio.** A playlist é uma lista de chaves
estrangeiras lógicas; o arquivo continua existindo uma única vez no armazenamento. A chave
primária composta é a garantia no banco contra duplicatas. `cleanupMissing()` remove chaves de
faixas que sumiram do MediaStore depois de uma exclusão.

### Varredura

`MediaStoreScanner`:

- API 29+: `MediaStore.getExternalVolumeNames()` + `RELATIVE_PATH`.
- API 26–28: `EXTERNAL_CONTENT_URI` + `DATA` para derivar a pasta.
- Filtro `SIZE > 0`, sem `IS_MUSIC`: o usuário decide pelas pastas, então gravações longas em
  `Download` também aparecem se a pasta estiver marcada.

`MusicRepository` mantém `allTracks`, `visibleTracks`, `folders` e `tracksByKey` em `StateFlow`.
O filtro/ordenação é em memória (`TrackQuery`) porque a lista é pequena e muda de seleção com
frequência — evita nova consulta ao MediaStore a cada toque.

### Pastas

`FolderSelection` define as regras:

- primeira execução: todas as pastas marcadas, menos `Ringtones`, `Notifications`, `Alarms`, `UI`
  e caminhos dentro de `Android/`;
- depois: pastas novas entram marcadas, mas uma pasta desmarcada pelo usuário continua desmarcada;
- `null` (não inicializado) = todas; conjunto vazio = nenhuma.

## Reprodução

`PlaybackService` é um `MediaSessionService` com `ExoPlayer`:

- áudio com `USAGE_MEDIA`, foco automático e pausa ao desconectar fone (`setHandleAudioBecomingNoisy`);
- `MediaSession` fornece notificação, Bluetooth, lockscreen e botões de mídia;
- `MediaController` no `PlaybackViewModel` mantém a UI sincronizada por listener;
- a fila é uma lista de `MediaItem` cujo `mediaId` é a chave da faixa; a URI aponta para o
  `content://` do MediaStore, sem cópia;
- repeat (off → fila → faixa), shuffle, seek e fila editável.

### Visualizador FFT sem microfone

`TapRenderersFactory` substitui o `AudioSink` padrão por um que inclui um `TeeAudioProcessor`:

```
ExoPlayer → decoder → TeeAudioProcessor → AudioTrack
                         └→ FftTap → 1024 amostras → FftRadix2 → 32 bandas → VisualizerBus
```

- `FftTap` recebe buffers PCM 16-bit, mistura canais, aplica janela de Hann e calcula a FFT.
- As bandas são mapeadas de forma logarítmica entre 40 Hz e 16 kHz, com pico adaptativo e
  suavização ataque/liberação.
- `VisualizerBus` publica um `FloatArray(32)` que o Canvas do Compose consome por frame.
- Para acompanhar a batida, o serviço publica no máximo a cada 16 ms, a liberação do `FftTap` é
  0,45 por publicação e o Compose usa ataque de 90/s e liberação de 35/s. Não há camada sintética
  sobre o sinal real; o fallback determinístico só aparece quando a FFT ainda não existe.
- Nada de `android.media.audiofx.Visualizer` nem `RECORD_AUDIO`.

### Palco fixo (capa / visualizador / capa + visualizador)

- `ArtDisplayMode` (`Cover`, `Visualizer`, `CoverWithVisualizer`) é salvo em
  `AppPrefs.artDisplay`, fora do estado da faixa. Trocar de música ou reiniciar o app não muda a
  escolha.
- `VisualizerStage` recebe o modo e desenha:
  - `Cover`: capa em tela cheia;
  - `Visualizer`: FFT ao vivo, disco central com ícone de equalizador (sem capa);
  - `CoverWithVisualizer`: FFT ao vivo com a miniatura da capa no disco central.
- O seletor de três segmentos e o botão no canto do palco mudam a preferência; ela também aparece
  em **Estilo**, junto dos modos Auto/Graves/Agudos/Equilibrado/Desligado.
- Escolher um modo com FFT religa o visualizador se ele estiver desligado.

### Widgets

- Cinco providers (`SmallCoverWidgetProvider`, `SmallWaveWidgetProvider`, `MediumCoverWidgetProvider`,
  `MediumWaveWidgetProvider`, `LargeWidgetProvider`) declaram modelos 2×1, 4×1 e 4×2 com
  `RemoteViews`, sem Glance/Compose.
- Cada modelo tem seu layout (`widget_small_cover`, `widget_small_wave`, `widget_medium_cover`,
  `widget_medium_wave`, `widget_large`) e usa cores `values`/`values-night`; os modelos de
  visualizador mantêm o card escuro do design.
- Os modelos de visualizador usam `ViewFlipper` com quatro frames de onda gerados a partir da FFT e
  de uma fase animada; o launcher alterna os frames sem novas atualizações do app.
- `WidgetStore` guarda um snapshot (título, artista, capa, progresso, fila, tocando/ativo) em
  SharedPreferences; o widget continua legível mesmo se o processo da UI morrer.
- `PlaybackService` publica o snapshot em transições de faixa/metadados, play/pause e seek.
- `WidgetArt` gera capa quadrada/larga, mini-wave determinística e miniatura da próxima faixa; a
  decodificação acontece em uma thread própria.
- Os `PendingIntent` de anterior/tocar/próxima vão para o serviço. Se o serviço não estiver ativo
  ou a fila tiver sido perdida, os controles abrem o app em vez de falhar silenciosamente.

### Capas

Ordem em `CoverRepository.ensureCover()`:

1. memória (`LruCache` de 24 MB);
2. arquivo em `filesDir/covers/track_<chave>.jpg`;
3. arte embutida do MP3/FLAC via `MediaMetadataRetriever`;
4. internet: iTunes (`entity=song`, arte 100 → 600 px) e, se a pontuação for baixa, Deezer.

`CoverMatcher` pontua título (0,65) + artista (0,35), rejeita abaixo de 0,48 e normaliza
acentos/`feat.`/`remaster`. O arquivo é salvo também por álbum (`album_<volume>_<albumId>.jpg`)
para reaproveitar em faixas do mesmo disco. Quando a capa chega com a música tocando, o item
atual da fila é atualizado (`replaceMediaItem`) para a notificação exibir a arte — teste manual
confirmou que a posição continua.

### Exclusão

- Android 11+ (`usesSystemConsent`): `MediaStore.createDeleteRequest` devolve um `IntentSender`;
  a UI lança com `StartIntentSenderForResult`. O sistema mostra “Permitir que o Kasiel Player
  exclua este arquivo?”; só depois do OK o arquivo é removido.
- Android 8–10: `ContentResolver.delete` com `WRITE_EXTERNAL_STORAGE`.
- Depois de excluir: `refresh()` relê o MediaStore e `cleanupMissing()` limpa as referências.

## Renomear arquivo

- `MediaRenamer` usa `MediaStore.createWriteRequest` (Android 11+) para obter o consentimento do
  sistema antes de alterar `DISPLAY_NAME`; em Android 8–10 usa a permissão de escrita legada.
- A extensão é separada por `FileName` e nunca editada pelo usuário.
- O MediaStore ignora alterações diretas em `TITLE` de áudio (o título vem das tags). Por isso o
  nome escolhido é salvo em `track_overrides(track_key, display_name)` e aplicado ao `Track` no
  `MusicRepository`, sem tocar no arquivo de áudio novamente.
- `track_key = volume:id` não muda ao renomear, então playlists e favoritos continuam válidos.
- `cleanupMissing()` remove overrides de faixas que não existem mais.

## Atualizações e versionamento

### Versão automática (branch `Release`)

- `main` é desenvolvimento: a CI roda testes e publica apenas um APK de debug como artefato.
- Cada push na branch `Release` executa `.github/workflows/release.yml`:
  - `versionName = 1.0.<github.run_number>` e `versionCode = <github.run_number>`;
  - build assinado com a keystore de release (secrets do GitHub);
  - verificação do fingerprint do certificado;
  - tag `v1.0.<run>` e GitHub Release com `Kasiel-Player-*.apk` + `SHA256SUMS.txt`.
- O Gradle recebe a versão por `-PkasielVersionName` / `-PkasielVersionCode`; sem esses
  parâmetros, builds locais usam `1.0.0` / `1`.

### Verificador no app

`UpdateApi` consulta `GET /repos/andiimdevlp/Kasiel-Player/releases/latest` (JSON pequeno, sem
token) e `UpdateParser` extrai versão, notas e assets. A checagem automática roda no máximo uma vez
por dia em builds de release e é silenciosa em caso de erro; a manual mostra mensagem.

`UpdateViewModel` compara a tag com `BuildConfig.VERSION_NAME`, publica um banner na biblioteca,
uma seção em Ajustes e uma notificação (uma vez por versão). O download só acontece por ação do
usuário.

`UpdateDownloader` então:

1. valida cada URL e cada redirecionamento (HTTPS, hosts do GitHub);
2. baixa para `cacheDir/updates` com limite de 50 MB;
3. confere o SHA-256 do `SHA256SUMS.txt`;
4. abre o APK com `PackageManager.getPackageArchiveInfo`, exige o mesmo pacote, `versionCode`
   maior e o mesmo certificado do app instalado;
5. entrega o arquivo ao `UpdateInstaller`, que usa `FileProvider` + `ACTION_VIEW` e o diálogo de
   instalação do Android (`REQUEST_INSTALL_PACKAGES`).

Se qualquer etapa falhar, o APK é apagado e nada é instalado. O certificado é comparado por
SHA-256 do signer (`apkContentsSigners` na API 28+, `signatures` nas anteriores).

## UI

- Navegação própria por estado (sem `navigation-compose`): 4 abas + detalhe de playlist +
  overlay do player em tela cheia.
- Folhas modais Material 3 para fila, estilo, adicionar à playlist e criar playlist.
- Tema em `KasielTheme` com `KasielColors` (tokens semânticos) e `MaterialTheme` mapeado.
  Escuro `#171A20`, superfícies `#1F242C`, borda `#2E3540`, laranja `#FC941C`, azul `#5CB3FF`.
- Miniaturas sem capa: `fingerprintFor()` gera barras radiais determinísticas a partir de
  `chave + título`; a mesma faixa sempre tem a mesma “impressão digital”.

## Decisões de tamanho

| Decisão | Efeito |
| --- | --- |
| Sem Hilt/Koin | menos código gerado; container manual |
| SQLite direto em vez de Room | evita KSP/Room runtime |
| `LruCache` + `BitmapFactory` em vez de Coil/Glide | ~100 linhas, sem dependência |
| Ícones em `ImageVector` | sem `material-icons-extended` |
| Navegação por estado | sem `navigation-compose` |
| R8 + `shrinkResources` | APK de 2,53 MB |

## Testes

Os testes puros cobrem `TrackQuery`, `FolderSelection`, `CoverMatcher`, `FftRadix2`, formatação,
similaridade e fingerprint. O teste instrumentado cobre o banco de playlists, inclusive a
verificação de que `playlist_tracks` não tem colunas de arquivo.
