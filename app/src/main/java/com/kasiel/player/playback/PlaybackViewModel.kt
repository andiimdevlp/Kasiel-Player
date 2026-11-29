package com.kasiel.player.playback

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.kasiel.player.KasielApp
import com.kasiel.player.data.model.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueItem(
    val key: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
)

data class PlaybackState(
    val connected: Boolean = false,
    val currentKey: String? = null,
    val isPlaying: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val queue: List<QueueItem> = emptyList(),
    val queueIndex: Int = 0,
    val error: String? = null,
) {
    val repeatOne: Boolean get() = repeatMode == Player.REPEAT_MODE_ONE
    val repeatAll: Boolean get() = repeatMode == Player.REPEAT_MODE_ALL
}

/**
 * Ponte entre a UI e o PlaybackService via MediaController.
 * O estado é publicado em um único StateFlow para evitar múltiplas recomposições.
 */
class PlaybackViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KasielApp).container
    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var ticker: Job? = null

    init {
        connect()
    }

    private fun connect() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(listener)
                    updateState(forceQueue = true)
                    startTicker()
                }.onFailure {
                    _state.update { state -> state.copy(error = "Não foi possível iniciar o player.") }
                }
            },
            ContextCompat.getMainExecutor(app),
        )
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateState(forceQueue = events.contains(Player.EVENT_TIMELINE_CHANGED))
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(error = "Não foi possível tocar esta faixa (${error.errorCodeName}).")
            }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                if (_state.value.isPlaying) refreshPosition()
                delay(400)
            }
        }
    }

    private fun refreshPosition() {
        val c = controller ?: return
        val position = c.currentPosition.coerceAtLeast(0)
        val duration = effectiveDuration(c)
        _state.update { it.copy(positionMs = position, durationMs = duration) }
    }

    private fun updateState(forceQueue: Boolean) {
        val c = controller ?: return
        val queue = if (forceQueue || c.mediaItemCount != _state.value.queue.size) {
            buildQueue(c)
        } else {
            _state.value.queue
        }
        _state.update {
            it.copy(
                connected = true,
                currentKey = c.currentMediaItem?.mediaId,
                isPlaying = c.isPlaying,
                buffering = c.playbackState == Player.STATE_BUFFERING,
                positionMs = c.currentPosition.coerceAtLeast(0),
                durationMs = effectiveDuration(c),
                repeatMode = c.repeatMode,
                shuffleEnabled = c.shuffleModeEnabled,
                queue = queue,
                queueIndex = c.currentMediaItemIndex.coerceAtLeast(0),
            )
        }
    }

    private fun effectiveDuration(c: Player): Long {
        val reported = c.duration
        if (reported != C.TIME_UNSET && reported > 0) return reported
        return c.currentMediaItem?.mediaMetadata?.durationMs?.takeIf { it > 0 } ?: 0
    }

    private fun buildQueue(c: Player): List<QueueItem> = buildList(c.mediaItemCount) {
        for (index in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(index)
            add(
                QueueItem(
                    key = item.mediaId,
                    title = item.mediaMetadata.title?.toString().orEmpty(),
                    artist = item.mediaMetadata.artist?.toString().orEmpty(),
                    durationMs = item.mediaMetadata.durationMs ?: 0,
                ),
            )
        }
    }

    // --------------------------------------------------------------- comandos

    /** Toca a lista a partir de [startIndex]. A fila é substituída pela lista tocada. */
    fun play(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        val items = tracks.map { it.toMediaItem(artworkFor(it)) }
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        c.setMediaItems(items, safeIndex, 0)
        c.prepare()
        c.play()
    }

    fun playTrack(track: Track, queue: List<Track>) {
        val index = queue.indexOfFirst { it.key == track.key }.let { if (it < 0) 0 else it }
        val actualQueue = if (queue.any { it.key == track.key }) queue else listOf(track)
        play(actualQueue, index)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.mediaItemCount == 0) return
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun next() {
        controller?.seekToNext()
    }

    /** Volta: se já passou de 3s, reinicia a faixa (comportamento de player de música). */
    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3_000) c.seekTo(0) else c.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0))
    }

    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        val duration = effectiveDuration(c)
        if (duration > 0) c.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun toggleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun jumpTo(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0)
            c.play()
        }
    }

    fun enqueueNext(track: Track) {
        val c = controller ?: return
        val index = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItem(index, track.toMediaItem(artworkFor(track)))
    }

    fun addToQueue(track: Track) {
        controller?.addMediaItem(track.toMediaItem(artworkFor(track)))
    }

    fun removeQueueItem(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        if (c.mediaItemCount == 1) {
            c.clearMediaItems()
            c.stop()
        } else {
            c.removeMediaItem(index)
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            c.moveMediaItem(from, to)
        }
    }

    fun clearQueue() {
        val c = controller ?: return
        c.clearMediaItems()
        c.stop()
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    /**
     * Atualiza a arte da faixa no item da fila (para a notificação e o lock screen).
     * Usa `replaceMediaItem` no mesmo item; o áudio não é copiado nem recarregado.
     */
    fun updateArtwork(track: Track) {
        val c = controller ?: return
        val artwork = artworkFor(track) ?: return
        val index = (0 until c.mediaItemCount).firstOrNull {
            c.getMediaItemAt(it).mediaId == track.key
        } ?: return
        val item = c.getMediaItemAt(index)
        if (item.mediaMetadata.artworkUri?.toString() == artwork) return
        val updated = item.buildUpon()
            .setMediaMetadata(
                item.mediaMetadata.buildUpon()
                    .setArtworkUri(Uri.parse(artwork))
                    .build(),
            )
            .build()
        runCatching { c.replaceMediaItem(index, updated) }
    }

    private fun artworkFor(track: Track): String? {
        val repo = container.coverRepository
        val file = repo.trackFile(track).takeIf { it.exists() }
            ?: repo.albumFile(track)?.takeIf { it.exists() }
            ?: return null
        return Uri.fromFile(file).toString()
    }

    override fun onCleared() {
        ticker?.cancel()
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        super.onCleared()
    }

    companion object {
        fun factory(application: Application) = viewModelFactory {
            initializer { PlaybackViewModel(application) }
        }
    }
}
