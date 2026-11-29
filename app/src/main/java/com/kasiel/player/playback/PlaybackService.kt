package com.kasiel.player.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kasiel.player.KasielApp
import com.kasiel.player.MainActivity
import com.kasiel.player.R
import com.kasiel.player.widget.PlayerWidgetUpdater
import com.kasiel.player.widget.WidgetSnapshot
import com.kasiel.player.widget.WidgetStore

/**
 * Serviço de reprodução em segundo plano.
 *
 * Usa MediaSessionService + MediaSession do Media3: a notificação, os botões do fone
 * Bluetooth, o lock screen e o "tocar/pausar" de outros apps funcionam sem código extra.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var fftTap: FftTap

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        val prefs = (application as KasielApp).container.prefs

        fftTap = FftTap()
        player = ExoPlayer.Builder(this, TapRenderersFactory(this, fftTap))
            .setAudioAttributes(KasielAudioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()

        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                VisualizerBus.reset()
                if (mediaItem != null) prefs.setLastPlayed(mediaItem.mediaId, 0)
                publishWidget()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                VisualizerBus.playing = isPlaying
                if (!isPlaying) VisualizerBus.reset()
                publishWidget()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                publishWidget()
            }

            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
                publishWidget()
            }
        })

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.notification_channel_name)
                .setNotificationId(NOTIFICATION_ID)
                .build(),
        )

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .build()

        publishWidget()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val widgetAction = intent?.action in setOf(
            ACTION_WIDGET_TOGGLE,
            ACTION_WIDGET_NEXT,
            ACTION_WIDGET_PREVIOUS,
        )
        if (widgetAction && player.mediaItemCount == 0) {
            // Processo morto/reiniciado: não há fila para controlar; abre o app.
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    )
                },
            )
        } else {
            when (intent?.action) {
                ACTION_WIDGET_TOGGLE -> {
                    if (player.mediaItemCount > 0) {
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                            if (player.playbackState == Player.STATE_IDLE) player.prepare()
                            player.play()
                        }
                    }
                }
                ACTION_WIDGET_NEXT -> if (player.mediaItemCount > 0) player.seekToNext()
                ACTION_WIDGET_PREVIOUS -> if (player.mediaItemCount > 0) {
                    if (player.currentPosition > 3_000) player.seekTo(0) else player.seekToPrevious()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun publishWidget() {
        if (!::player.isInitialized) return
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val current = WidgetStore.load(this)
        val artwork = metadata?.artworkUri?.takeIf { it.scheme == "file" }?.path
        val duration = player.duration
            .takeIf { it != C.TIME_UNSET && it > 0 }
            ?: metadata?.durationMs
            ?: 0
        val nextIndex = player.currentMediaItemIndex + 1
        val next = if (nextIndex in 0 until player.mediaItemCount) {
            player.getMediaItemAt(nextIndex)
        } else {
            null
        }
        val nextMetadata = next?.mediaMetadata
        val nextArtwork = nextMetadata?.artworkUri?.takeIf { it.scheme == "file" }?.path
        val snapshot = if (metadata != null) {
            WidgetSnapshot(
                title = metadata.title?.toString().orEmpty(),
                artist = metadata.artist?.toString().orEmpty(),
                isPlaying = player.isPlaying,
                active = player.mediaItemCount > 0,
                artworkPath = artwork ?: current.artworkPath,
                positionMs = player.currentPosition.coerceAtLeast(0),
                durationMs = duration,
                nextTitle = nextMetadata?.title?.toString().orEmpty(),
                nextArtist = nextMetadata?.artist?.toString().orEmpty(),
                nextArtworkPath = nextArtwork,
                nextDurationMs = nextMetadata?.durationMs ?: 0,
            )
        } else {
            current.copy(isPlaying = false, active = false)
        }
        WidgetStore.save(this, snapshot)
        PlayerWidgetUpdater.updateAll(this)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Se o usuário fechar o app com a música tocando, a reprodução continua; se estiver
        // pausada, o serviço pode morrer sem deixar notificação órfã.
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        isRunning = false
        VisualizerBus.playing = false
        VisualizerBus.reset()
        if (::player.isInitialized) {
            val current = WidgetStore.load(this)
            WidgetStore.save(this, current.copy(isPlaying = false, active = false))
            PlayerWidgetUpdater.updateAll(this)
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "com.kasiel.player.action.WIDGET_TOGGLE"
        const val ACTION_WIDGET_NEXT = "com.kasiel.player.action.WIDGET_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.kasiel.player.action.WIDGET_PREVIOUS"

        @Volatile
        var isRunning: Boolean = false
            private set

        private const val CHANNEL_ID = "kasiel_playback"
        private const val NOTIFICATION_ID = 1201
    }
}
