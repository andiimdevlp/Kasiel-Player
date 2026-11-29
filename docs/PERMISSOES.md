# Permissões e privacidade

O Kasiel Player pede o mínimo para tocar música local. Nenhum dado sai do aparelho; a única
requisição de rede é a busca de capas.

## Permissões declaradas

| Permissão | Por quê | Quando é pedida |
| --- | --- | --- |
| `READ_MEDIA_AUDIO` (Android 13+) | ler títulos, artistas, álbuns e URIs de áudio do MediaStore | primeira abertura / botão “Permitir acesso” |
| `READ_EXTERNAL_STORAGE` (Android 12 e abaixo) | mesma leitura nas versões antigas | idem |
| `WRITE_EXTERNAL_STORAGE` (somente API ≤ 29) | excluir e renomear arquivos em Android 8–10 | junto da leitura nessas versões |
| `POST_NOTIFICATIONS` (Android 13+) | mostrar a notificação de reprodução | na primeira reprodução / Ajustes |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | manter o áudio tocando em segundo plano | automática |
| `WAKE_LOCK` | não parar a reprodução com a tela apagada | automática |
| `MODIFY_AUDIO_SETTINGS` | foco/roteamento de áudio | automática |
| `INTERNET`, `ACCESS_NETWORK_STATE` | baixar capas e consultar/baixar atualizações | automática |
| `REQUEST_INSTALL_PACKAGES` | abrir o instalador do Android para um APK de atualização já verificado | quando o usuário toca em “Baixar e instalar” |

### O que NÃO é pedido

- **`MANAGE_EXTERNAL_STORAGE` (“acesso a todos os arquivos”)**: não é necessário. O MediaStore
  entrega a biblioteca e o `MediaStore.createDeleteRequest` entrega a exclusão com consentimento.
- **`RECORD_AUDIO`**: o visualizador usa a FFT do próprio áudio reproduzido via
  `TeeAudioProcessor`, não o microfone.
- **Localização, contatos, telephony**: nada disso é declarado.

## Exclusão de músicas

### Android 11 ou superior

1. O usuário escolhe **Excluir do aparelho**.
2. O app mostra um diálogo próprio explicando que o arquivo será apagado.
3. Se confirmado, o app chama `MediaStore.createDeleteRequest(resolver, [uri])`.
4. O Android abre a tela de consentimento do sistema (“Permitir que o Kasiel Player exclua este
   arquivo?”). O app não pode pular essa etapa nem apagar sem o OK.
5. Após o OK, a biblioteca é atualizada e as referências em playlists são limpas.

### Android 8–10

A exclusão é feita via `ContentResolver.delete`, usando `WRITE_EXTERNAL_STORAGE`, que é pedida
junto com a leitura na primeira execução. O comportamento de confirmação depende da versão do
Android.

## Pastas de música

Desmarcar uma pasta **não apaga nada**: apenas tira as faixas da lista. O arquivo continua no
aparelho e pode voltar a aparecer se a pasta for marcada de novo.

## Atualizações
- O app consulta `api.github.com` no máximo uma vez por dia para ver a última release.
- Envia apenas o `User-Agent` do app; nenhum identificador de usuário ou dado de áudio.
- O APK é baixado somente de hosts HTTPS do GitHub (`github.com` e `*.githubusercontent.com`).
- Antes de abrir o instalador, o app confere:
  - SHA-256 publicado no `SHA256SUMS.txt` da release;
  - pacote `com.kasiel.player`;
  - `versionCode` maior que o instalado;
  - mesmo certificado de assinatura do app instalado.
- `REQUEST_INSTALL_PACKAGES` só é usada para abrir a tela de instalação do Android. O sistema
  sempre pede confirmação e, na primeira vez, o usuário precisa permitir “instalar apps
  desconhecidos” para o Kasiel Player.
- Nada é instalado silenciosamente nem em segundo plano.

## Widgets

- Adicionar o widget não pede permissão nova.
- O widget só lê o snapshot local (título, artista e capa em cache) e os controles usam a mesma
  sessão de mídia do player.
- A capa é lida do cache privado do app; nenhum dado sai do aparelho para desenhar o widget.

## Renomear arquivos

- O app não tem acesso livre de escrita à biblioteca: no Android 11+ usa
  `MediaStore.createWriteRequest`, que abre o diálogo do sistema “Permitir que o Kasiel Player
  modifique este arquivo?”.
- Só depois do “Permitir” o `DISPLAY_NAME` do áudio é alterado; a extensão original é preservada.
- Android 8–10 usa `WRITE_EXTERNAL_STORAGE`, já limitada a `maxSdkVersion="29"`, com
  `requestLegacyExternalStorage`.
- O MediaStore mantém o `TITLE` antigo (ele vem das tags internas do arquivo). O app guarda o nome
  escolhido em `track_overrides` para exibir o novo nome na biblioteca; as tags do MP3/FLAC não são
  reescritas e outros players podem continuar mostrando o título antigo.
- Nenhum áudio é copiado: o arquivo é renomeado no lugar e a chave `volume:id` continua a mesma,
  então playlists e favoritos não quebram.

## Capas

- A busca envia somente título, artista e álbum (texto) para iTunes Search API e Deezer.
- Nenhum áudio, identificador de usuário ou lista de reprodução é enviado.
- As imagens ficam em `filesDir/covers` (armazenamento privado do app) e podem ser apagadas em
  **Ajustes → Capas → Limpar capas baixadas**.
- A arte embutida é lida do próprio arquivo pelo `MediaMetadataRetriever`, sem cópia para fora do app.

## Playlists

O banco guarda apenas `track_key` (“volume:id”). Não há upload, não há arquivo de playlist em
XML, não há cópia de áudio. O tamanho do banco é de poucos KB.

## Backup

`android:allowBackup="false"`: o app não envia preferências nem o banco de playlists para o
backup do Google. Quem quiser migrar de aparelho deve usar as ferramentas do sistema.
