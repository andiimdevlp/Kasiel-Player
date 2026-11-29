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
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                VisualizerBus.playing = isPlaying
                if (!isPlaying) VisualizerBus.reset()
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
        VisualizerBus.playing = false
        VisualizerBus.reset()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL_ID = "kasiel_playback"
        const val NOTIFICATION_ID = 1201
    }
}
