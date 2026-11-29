package com.kasiel.player.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.kasiel.player.data.model.Track

/**
 * Converte a faixa da biblioteca em MediaItem. Nenhuma cópia do áudio é criada:
 * o MediaItem aponta para a mesma URI content:// do MediaStore.
 */
fun Track.toMediaItem(artworkFile: String? = null): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(displayTitle)
        .setArtist(displayArtist)
        .setAlbumTitle(displayAlbum)
        .setTrackNumber(trackNumber.takeIf { it > 0 })
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .setDurationMs(durationMs.takeIf { it > 0 })
        .apply {
            artworkFile?.let { setArtworkUri(Uri.parse(it)) }
        }
        .build()
    return MediaItem.Builder()
        .setMediaId(key)
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}
