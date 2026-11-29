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
- Nada de `android.media.audiofx.Visualizer` nem `RECORD_AUDIO`.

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
