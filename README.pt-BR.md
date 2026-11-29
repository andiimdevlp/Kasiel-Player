# Kasiel Player

<p align="center">
  <img src="docs/assets/banner.png" alt="Kasiel Player — sua música, suas pastas, zero duplicatas" width="100%">
</p>

<h3 align="center">Um player de música local, pequeno e honesto para Android.</h3>

<p align="center">
  Lê a biblioteca inteira do aparelho, respeita as pastas que você escolher<br>
  e <b>nunca copia um arquivo</b> só para colocar a faixa em uma playlist.
</p>

<p align="center">
  <a href="https://github.com/andiimdevlp/Kasiel-Player/releases/latest">
    <img src="https://img.shields.io/badge/Baixar-APK%20%C2%B7%202%2C6%20MB-FC941C?style=for-the-badge&logo=android&logoColor=white" alt="Baixar APK">
  </a>
  <a href="https://github.com/andiimdevlp/Kasiel-Player/actions/workflows/android.yml">
    <img src="https://github.com/andiimdevlp/Kasiel-Player/actions/workflows/android.yml/badge.svg" alt="CI">
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8+">
  <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose">
  <img src="https://img.shields.io/badge/Media3-ExoPlayer-1F6FEB" alt="Media3">
  <img src="https://img.shields.io/github/v/release/andiimdevlp/Kasiel-Player?style=flat-square&color=FC941C" alt="Último release">
  <img src="https://img.shields.io/github/downloads/andiimdevlp/Kasiel-Player/total?style=flat-square&color=FC941C" alt="Downloads">
  <img src="https://img.shields.io/badge/Licen%C3%A7a-MIT-blue.svg" alt="MIT">
</p>

<p align="center">
  <b>Português</b> · <a href="README.md">English</a>
</p>

---

## Por que mais um player?

A maioria dos players para Android quer uma conta, uma biblioteca na nuvem ou uma segunda cópia de
cada faixa quando você monta uma playlist. O Kasiel Player segue o caminho oposto:

- **Local de verdade.** Seus arquivos ficam onde estão, nas pastas que você já usa.
- **Pequeno.** APK de 2,6 MB em Kotlin, Compose e Media3 — sem analytics, anúncios ou conta.
- **Honesto.** Playlist guarda referência, não áudio. O app nunca cria, move ou duplica músicas
  no seu armazenamento.

É um player para quem já tem a própria música.

## Recursos

| | |
| --- | --- |
| **Biblioteca do aparelho inteiro** | Varre todos os volumes externos pelo `MediaStore` — memória interna e cartão SD — com título, artista, álbum, duração e pasta. |
| **Regras de pasta** | Você escolhe quais diretórios são de música. Sons de sistema começam desmarcados, nenhuma pasta marcada significa nada, e pastas novas entram automaticamente. |
| **Playlists sem duplicatas** | Playlist é uma lista de chaves lógicas. A mesma faixa em dez playlists continua sendo **um único arquivo** no disco. |
| **Capas automáticas** | Arte embutida primeiro, depois cache privado, depois iTunes Search API e Deezer. O app pontua título/artista e recusa resultados ruins. |
| **Salvar sem parar o som** | O botão **Salvar** no player abre a folha de playlists sobre a música atual. Dá para criar uma playlist e adicionar a faixa sem interromper a reprodução. |
| **Excluir com consentimento** | Remove o arquivo real pelo diálogo do Android (`MediaStore.createDeleteRequest`) e depois limpa as referências nas playlists. |
| **Renomear arquivos errados** | Corrige o nome de um download direto no player. A extensão é preservada, o Android pede consentimento de escrita e a biblioteca mostra o novo nome na hora. |
| **Atualizações no app** | Consulta o GitHub Releases uma vez por dia, mostra um aviso de nova versão e instala o APK só depois de verificar SHA-256, pacote e certificado de assinatura. |
| **Tema escuro meia-noite** | Claro (`#F2F3F5` / cartões brancos) e escuro em cinza meia-noite (`#171A20`, cartões `#1F242C`) — não é preto puro. Segue o sistema ou a sua escolha. |
| **Visualizador FFT sem microfone** | Um `TeeAudioProcessor` copia o áudio que já está tocando e desenha um espectro radial de 32 bandas. Ataque/liberação rápidos, sem `RECORD_AUDIO`. |
| **Três modos de palco fixos** | Capa, visualizador ou capa + visualizador. Escolha uma vez no player ou em **Estilo**; a escolha vale para todas as faixas e sobrevive a reinícios. |
| **Cinco widgets na tela inicial** | Capa 2×2, visualizador 2×2, capa 4×2, visualizador 4×2 e capa + fila 4×4, com controles e cores adaptativas. |
| **Reprodução em segundo plano** | Serviço MediaSession com notificação, tela de bloqueio, Bluetooth, fila, aleatório e repetição. |
| **Pequeno de propósito** | APK de release com 2,6 MB. Sem Hilt, Room, Coil, Navigation, Accompanist ou pacote de ícones — SQLite, `LruCache`, ícones vetoriais desenhados e R8. |

## Capturas

<table>
  <tr>
    <td align="center"><img src="design/screens/08-now-playing-dark.png" width="300" alt="Tocando agora com capa (escuro)"><br><sub><b>Tocando agora</b> · capa</sub></td>
    <td align="center"><img src="design/screens/09-visualizer-dark.png" width="300" alt="Visualizador FFT ao vivo (escuro)"><br><sub><b>Tocando agora</b> · visualizador</sub></td>
    <td align="center"><img src="design/screens/01-library-light.png" width="300" alt="Biblioteca (claro)"><br><sub><b>Biblioteca</b> · claro</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/07-library-dark.png" width="300" alt="Biblioteca (escuro)"><br><sub><b>Biblioteca</b> · meia-noite</sub></td>
    <td align="center"><img src="design/screens/02-folders-light.png" width="300" alt="Pastas de música"><br><sub><b>Pastas de música</b></sub></td>
    <td align="center"><img src="design/screens/11-add-to-playlist-dark.png" width="300" alt="Salvar faixa atual na playlist"><br><sub><b>Salvar na playlist</b> tocando</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/03-playlists-light.png" width="300" alt="Playlists"><br><sub><b>Playlists</b></sub></td>
    <td align="center"><img src="design/screens/10-queue-dark.png" width="300" alt="Fila"><br><sub><b>Fila</b></sub></td>
    <td align="center"><img src="design/screens/06-settings-dark.png" width="300" alt="Ajustes"><br><sub><b>Ajustes</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/16-update-banner.png" width="300" alt="Banner de atualização na biblioteca"><br><sub><b>Atualização</b> · banner</sub></td>
    <td align="center"><img src="design/screens/17-update-sheet.png" width="300" alt="Folha de atualização com notas e download verificado"><br><sub><b>Atualização</b> · download verificado</sub></td>
    <td align="center"><img src="design/screens/18-updates-settings.png" width="300" alt="Seção de atualizações nos Ajustes"><br><sub><b>Atualizações</b> · ajustes</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/19-rename-action.png" width="300" alt="Ação de renomear no menu da faixa"><br><sub><b>Renomear</b> · menu</sub></td>
    <td align="center"><img src="design/screens/20-rename-dialog.png" width="300" alt="Diálogo de renomear preservando a extensão"><br><sub><b>Renomear</b> · nome do arquivo</sub></td>
    <td align="center"><img src="design/screens/21-rename-result.png" width="300" alt="Biblioteca com a faixa renomeada"><br><sub><b>Renomear</b> · biblioteca atualizada</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="design/screens/22-art-cover.png" width="300" alt="Player mostrando só a capa"><br><sub><b>Palco</b> · capa</sub></td>
    <td align="center"><img src="design/screens/23-art-visualizer.png" width="300" alt="Player mostrando só o visualizador FFT"><br><sub><b>Palco</b> · visualizador</sub></td>
    <td align="center"><img src="design/screens/24-art-cover-visualizer.png" width="300" alt="Player com a capa no centro e o visualizador ao redor"><br><sub><b>Palco</b> · capa + visualizador</sub></td>
  </tr>
</table>

## Widgets

Cinco modelos separados, cada um com tamanho, preview e provider próprios no seletor de widgets:

| Modelo | Tamanho | Conteúdo |
| --- | --- | --- |
| **Capa** | 2×2 | capa, título/artista, tocar/pausar |
| **Visualizador** | 2×2 | onda visual, título/artista, tocar/pausar |
| **Capa + controles** | 4×2 | capa, título/artista, progresso, anterior/tocar/próxima |
| **Visualizador + controles** | 4×2 | onda visual, título/artista, progresso, anterior/tocar/próxima |
| **Capa + fila** | 4×4 | capa grande, título/artista, progresso, controles e a próxima faixa |

Todos usam `RemoteViews` nativos — sem Glance/Compose e sem permissão nova. Acompanham o tema
claro/escuro do sistema; os modelos de visualizador mantêm a onda escura do design.

- Com o serviço de reprodução ativo, os botões controlam a fila sem abrir o app.
- Se o processo foi reiniciado e não há fila, os botões abrem o player em vez de falhar em silêncio.
- A capa vem do mesmo cache privado; faixas sem capa ganham um mini-wave determinístico. O modelo
  4×4 mostra “Fim da fila” quando não há próxima faixa.
- Referência de design: [`design/widget.svg`](design/widget.svg).

| Capa 2×2 | Visualizador 2×2 | Capa 4×2 |
| --- | --- | --- |
| ![Capa 2x2](design/screens/27-widget-small-cover.png) | ![Visualizador 2x2](design/screens/28-widget-small-wave.png) | ![Capa 4x2](design/screens/29-widget-medium-cover.png) |
| **Visualizador 4×2** | **Capa + fila 4×4** | |
| ![Visualizador 4x2](design/screens/30-widget-medium-wave.png) | ![Capa + fila 4x4](design/screens/31-widget-large.png) | |

## Instalar

**Android 8.0 (API 26) ou superior.**

1. Baixe o APK assinado mais recente em [**Releases**](https://github.com/andiimdevlp/Kasiel-Player/releases/latest)
   ou o build inicial em [`dist/kasiel-player-1.0.0.apk`](dist/kasiel-player-1.0.0.apk).
2. Permita a instalação pelo navegador ou gerenciador de arquivos quando o Android pedir.
3. Abra o app e conceda acesso a músicas e áudio.

Ou instale via ADB:

```bash
adb install -r Kasiel-Player-<versão>.apk
```

Confira o download:

```bash
cd dist && sha256sum -c SHA256SUMS.txt
```

> APKs publicados a partir da branch `Release` são assinados com a chave de release do projeto e
> atualizam uns aos outros no lugar. Builds de forks sem os secrets de assinatura usam a keystore de
> debug.

## Atualizações automáticas

A cada abertura (no máximo uma vez por dia), o app consulta o release mais recente no GitHub:

1. Compara a versão do release com a instalada.
2. Mostra um banner e uma notificação quando existe uma versão nova.
3. Em **Baixar e instalar**, baixa o APK e verifica:
   - o SHA-256 publicado no `SHA256SUMS.txt` do release;
   - se o APK pertence ao pacote `com.kasiel.player`;
   - se o `versionCode` é maior que o instalado;
   - se foi assinado com o **mesmo certificado** do app instalado.
4. Abre o instalador do Android. Também é possível verificar manualmente em
   **Ajustes → Atualizações**.

Nada é instalado silenciosamente: o Android sempre mostra a tela de confirmação. Downloads ficam
limitados a hosts HTTPS do GitHub e são descartados se qualquer verificação falhar. O Play Protect
pode pedir uma confirmação extra; escolha “Instalar mesmo assim” apenas para APKs baixados dos
Releases deste repositório.

## A promessa de não duplicar

Esta é a decisão central do Kasiel Player:

```
playlist_tracks(playlist_id, track_key, added_at)
                                   └── "external_primary:12345"  (volume:id)
```

- `track_key` é uma **referência lógica** a uma linha do `MediaStore`.
- Não existe caminho, URI, blob nem cópia do áudio no banco.
- `PRIMARY KEY (playlist_id, track_key)` torna duplicata impossível, nem dentro da mesma playlist.
- O áudio é lido pela URI `content://` na hora de tocar.

O schema é verificado por um teste instrumentado que exige exatamente as colunas
`playlist_id`, `track_key`, `added_at` — nenhuma coluna de arquivo. Veja
[`PlaylistDbTest.kt`](app/src/androidTest/java/com/kasiel/player/data/db/PlaylistDbTest.kt).

## Como funciona

```mermaid
flowchart LR
  UI[Compose UI] --> VM[ViewModels]
  VM --> Library[MusicRepository]
  VM --> Cover[CoverRepository]
  VM --> Ctrl[MediaController]
  Library --> Store[(MediaStore)]
  Library --> DB[(SQLite playlists)]
  Cover --> APIs[iTunes · Deezer]
  Ctrl <--> Service[PlaybackService]
  Service --> Player[ExoPlayer]
  Player --> FFT[Visualizador FFT]
  Service --> Note[Notificação / Bluetooth / Lock screen]
```

- **Biblioteca** — o `MediaStoreScanner` lê volumes e caminhos relativos; filtro e ordenação
  acontecem em memória (`TrackQuery`), então marcar/desmarcar pasta é instantâneo.
- **Playlists** — `SQLiteOpenHelper` direto, sem Room.
- **Capas** — `LruCache` → arquivos privados → arte embutida → internet; a arte da notificação é
  atualizada quando a capa chega.
- **Reprodução** — `MediaSessionService` controla o ExoPlayer; a UI conversa por `MediaController`.
- **Visualizador** — `TeeAudioProcessor` copia buffers PCM → FFT radix-2 → 32 bandas log →
  `VisualizerBus` → Canvas do Compose.

Detalhes em [arquitetura](docs/ARQUITETURA.md) e [permissões e privacidade](docs/PERMISSOES.md).

## Compilar

Requisitos:

- JDK 17+ (a CI e o APK publicado usam JDK 21)
- Android SDK com `platforms;android-37.1` e `build-tools;37.0.0`
- Gradle wrapper incluído (Gradle 9.4.1)

```bash
git clone https://github.com/andiimdevlp/Kasiel-Player.git
cd Kasiel-Player

./gradlew :app:assembleDebug              # APK de debug
./gradlew :app:testDebugUnitTest          # 59 testes JVM
./gradlew :app:connectedDebugAndroidTest  # 9 testes instrumentados
./gradlew :app:assembleRelease            # APK de release com R8
```

Saída: `app/build/outputs/apk/release/app-release.apk`.

### Assinatura de release

Material de assinatura nunca vai para o repositório. Crie um `keystore.properties` local
(ignorado pelo git):

```properties
storeFile=app/keystore/minha-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Ou use `KASIEL_STORE_FILE`, `KASIEL_STORE_PASSWORD`, `KASIEL_KEY_ALIAS`,
`KASIEL_KEY_PASSWORD`. Sem nenhum dos dois, o build de release cai na keystore de debug e continua
instalável — útil para forks e CI. Veja
[`keystore.properties.example`](keystore.properties.example).

### Branches e versões automáticas

| Branch | Papel | O que a CI faz |
| --- | --- | --- |
| `main` | Desenvolvimento | Testes + APK de debug como artefato. **Nunca publica release.** |
| `Release` | Linha de release | A cada push: testa, assina, cria a tag `v1.0.<run_number>`, publica o GitHub Release e alimenta o verificador de atualizações do app. |

A versão é injetada no build:

```bash
./gradlew :app:assembleRelease -PkasielVersionName=1.0.123 -PkasielVersionCode=123
```

`versionName` vira `1.0.123`, `versionCode` vira `123` e o workflow marca o commit como
`v1.0.123`. O app compara essa tag com o próprio `BuildConfig.VERSION_NAME` para decidir se há
atualização. Mantenedores: veja [`RELEASING.md`](RELEASING.md).

O workflow exige quatro secrets do repositório (nunca versionados, nunca impressos):

- `KASIEL_KEYSTORE_BASE64`
- `KASIEL_STORE_PASSWORD`
- `KASIEL_KEY_ALIAS`
- `KASIEL_KEY_PASSWORD`

## Testes

| Suíte | Testes | Cobertura |
| --- | ---: | --- |
| `TrackQueryTest` | 10 | filtro por pasta, ordenação pt-BR, agrupamento |
| `FolderSelectionTest` | 4 | pastas de sistema, seleção padrão, pastas novas |
| `CoverMatcherTest` | 5 | pontuação de capa, normalização, resultado ruim |
| `FftRadix2Test` | 3 | pico espectral, silêncio, espectro plano |
| `FormatTest` | 6 | duração, tamanho, plural |
| `TextMatchTest` | 6 | normalização, acentos, similaridade |
| `WaveFingerprintTest` | 4 | assinatura visual determinística |
| `VersionTest` | 6 | comparação de versões para atualização |
| `UpdateParserTest` | 7 | JSON do release, confiança de URL, checksum |
| `FileNameTest` | 8 | validação de nome, preservação da extensão |
| `PlaylistDbTest` *(instrumentado)* | 9 | **sem duplicatas**, schema sem arquivo, cascata, favoritos, overrides, limpeza |

**59 testes unitários + 9 instrumentados.** A suíte instrumentada passa em emulador Android 13 e
em um Galaxy S25 FE com Android 17.

## Privacidade

- Sem conta, telemetria, anúncios ou SDK de analytics.
- A rede é usada **somente** para buscar capas (título, artista e álbum em texto para
  iTunes/Deezer) e para consultar/baixar atualizações do GitHub Releases. O áudio nunca sai do
  aparelho.
- Sem `MANAGE_EXTERNAL_STORAGE` e sem `RECORD_AUDIO`.
- `REQUEST_INSTALL_PACKAGES` serve apenas para abrir o instalador do Android com o APK de
  atualização já verificado.
- Playlists são poucos KB de SQLite no armazenamento privado do app.
- `allowBackup=false`: preferências e playlists não sobem para o backup do Google.

Matriz completa de permissões: [`docs/PERMISSOES.md`](docs/PERMISSOES.md).

## Segurança

- APKs de release são assinados com uma chave RSA-4096 guardada apenas nos secrets criptografados
  do GitHub Actions. Nenhuma keystore, senha ou token existe no repositório ou no histórico.
- Toda atualização é verificada antes de instalar: hosts HTTPS do GitHub, SHA-256 do
  `SHA256SUMS.txt`, nome do pacote, `versionCode` maior e **mesmo certificado** do app.
- A CI usa o menor privilégio (`contents: read`); o release usa `contents: write`; os checkouts não
  persistem credenciais.
- Secrets são mascarados pelo GitHub Actions e nunca ecoados pelo workflow.
- Para reportar uma vulnerabilidade, veja [`SECURITY.md`](SECURITY.md).

## Estrutura

```
Kasiel-Player/
├── app/
│   ├── src/main/java/com/kasiel/player/
│   │   ├── data/       # MediaStore, pastas, SQLite, capas, exclusão, renomeação, updates
│   │   ├── playback/   # serviço, MediaController, FFT
│   │   ├── ui/         # tema, componentes, telas, viewmodels
│   │   ├── widget/     # widget RemoteViews + capa adaptativa
│   │   └── util/       # formatação, similaridade, fingerprint
│   ├── src/test/       # 59 testes unitários
│   └── src/androidTest/# 9 testes instrumentados
├── design/             # mockup, referência do widget + capturas
├── dist/               # APK inicial assinado + SHA256
├── docs/               # banner, arquitetura, permissões
├── tools/              # gerador de assets de marca
└── .github/workflows/  # CI e automação da branch Release
```

## Roadmap

- [ ] Letras (LRC / embutidas)
- [ ] Equalizador e efeitos de áudio
- [ ] Seletor SAF para bibliotecas fora do `MediaStore`
- [ ] Android Auto
- [ ] Strings em recursos e traduções da comunidade
- [ ] Sleep timer
- [ ] Escolher capa manualmente quando o catálogo trouxer uma compilação

Tem uma ideia que caiba na filosofia "local-first, pequeno"?
[Abra uma issue](https://github.com/andiimdevlp/Kasiel-Player/issues).

## Contribuindo

Contribuições são bem-vindas — relatos de bug, traduções, design e código. Leia
[`CONTRIBUTING.md`](CONTRIBUTING.md) antes. Bons pontos de partida:

- Reproduzir um bug no seu aparelho e anexar o `logcat`;
- Melhorar a heurística de capas;
- Traduzir os textos da interface (hoje inline no Compose);
- Testar em Android 8–12 e relatar problemas de layout.

## Licença

[MIT](LICENSE) © 2026 anderson (andiimdevlp).

Você pode usar, modificar, distribuir e construir sobre o projeto. Atribuição é bem-vinda.

## Créditos

- [AndroidX Media3](https://developer.android.com/media/media3) pela reprodução e media session.
- [iTunes Search API](https://performance-partners.apple.com/search-api) e
  [Deezer API](https://developers.deezer.com/api) pelas capas.
- Estilo de ícones inspirado no [Lucide](https://lucide.dev) (ISC).
- Mockup original do player: [`design/kasiel_player.svg`](design/kasiel_player.svg).
- Feito com Kotlin, Jetpack Compose e uma teimosia saudável em não copiar arquivos.

<p align="center"><sub>Se o Kasiel Player te livrou de um MP3 duplicado, deixe uma ⭐.</sub></p>
