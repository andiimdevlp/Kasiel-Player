package com.kasiel.player.data.model

/**
 * Uma faixa encontrada no MediaStore.
 *
 * Importante: [key] é apenas um identificador lógico (volume + id do MediaStore).
 * Playlists e favoritos guardam essa chave — nunca uma cópia do arquivo. O áudio
 * continua existindo uma única vez no armazenamento do aparelho.
 */
data class Track(
    val id: Long,
    val volume: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val folderKey: String,
    val folderLabel: String,
    val folderPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAdded: Long,
    val trackNumber: Int,
    val year: Int,
    /** Nome real do arquivo no armazenamento, incluindo a extensão. */
    val displayName: String = "",
) {
    /** Chave estável usada pelo banco de playlists/favoritos. */
    val key: String get() = "$volume:$id"

    val displayTitle: String get() = title.ifBlank { "Faixa $id" }
    val displayArtist: String get() = artist.ifBlank { "Artista desconhecido" }
    val displayAlbum: String get() = album.ifBlank { "Álbum desconhecido" }
    val isShort: Boolean get() = durationMs in 1..14_999
}

/** Uma pasta que contém áudio, usada na tela "Pastas de música". */
data class MusicFolder(
    val key: String,
    val label: String,
    val path: String,
    val volume: String,
    val trackCount: Int,
    val totalBytes: Long,
)

/** Uma playlist do usuário (ou a playlist virtual de favoritas). */
data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val createdAt: Long,
    val isFavorites: Boolean = false,
)

enum class SortMode(val label: String) {
    TitleAsc("Título (A–Z)"),
    ArtistAsc("Artista (A–Z)"),
    AlbumAsc("Álbum (A–Z)"),
    Newest("Adicionadas recentemente"),
    Longest("Duração (maior)"),
    FolderAsc("Pasta (A–Z)"),
    ;

    companion object {
        fun fromName(name: String?): SortMode = entries.firstOrNull { it.name == name } ?: TitleAsc
    }
}

enum class ThemeMode(val label: String) {
    System("Sistema"),
    Light("Claro"),
    Dark("Escuro"),
    ;

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: System
    }
}

enum class VisualizerMode(val label: String) {
    Auto("Auto"),
    Bass("Graves"),
    Treble("Agudos"),
    Mix("Equilibrado"),
    Off("Desligado"),
    ;

    companion object {
        fun fromName(name: String?): VisualizerMode = entries.firstOrNull { it.name == name } ?: Auto
    }
}

/** O que ocupa o palco do "Tocando agora". Fica salvo e vale para todas as faixas. */
enum class ArtDisplayMode(val label: String, val shortLabel: String) {
    Cover("Capa", "Capa"),
    Visualizer("Visualizador", "Visual."),
    CoverWithVisualizer("Capa + visualizador", "Capa + visual."),
    ;

    companion object {
        fun fromName(name: String?): ArtDisplayMode =
            entries.firstOrNull { it.name == name } ?: Cover
    }
}
