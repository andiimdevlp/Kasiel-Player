package com.kasiel.player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.kasiel.player.MainActivity
import com.kasiel.player.R
import com.kasiel.player.playback.PlaybackService
import java.util.concurrent.Executors

/**
 * Atualiza o widget sem bloquear a thread principal: a capa é decodificada em uma
 * thread própria e o RemoteViews é entregue ao launcher em seguida.
 */
object PlayerWidgetRenderer {

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "kasiel-widget").apply { isDaemon = true }
    }

    fun update(context: Context) {
        val app = context.applicationContext
        executor.execute {
            runCatching { render(app) }
        }
    }

    private fun render(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val snapshot = WidgetStore.load(context)
        val views = RemoteViews(context.packageName, R.layout.widget_player)
        val cover = WidgetArt.cover(snapshot)
        views.setImageViewBitmap(R.id.widget_cover, cover)

        val hasTrack = snapshot.title.isNotBlank()
        views.setTextViewText(
            R.id.widget_title,
            if (hasTrack) snapshot.title else context.getString(R.string.widget_empty_title),
        )
        views.setTextViewText(
            R.id.widget_artist,
            when {
                snapshot.artist.isNotBlank() -> snapshot.artist
                hasTrack -> ""
                else -> context.getString(R.string.widget_empty_artist)
            },
        )
        views.setImageViewResource(
            R.id.widget_toggle,
            if (snapshot.isPlaying) R.drawable.widget_pause else R.drawable.widget_play,
        )

        val openApp = openAppPendingIntent(context)
        val controlsActive = snapshot.active && PlaybackService.isRunning
        val controls = if (controlsActive) {
            Triple(
                servicePendingIntent(context, PlaybackService.ACTION_WIDGET_PREVIOUS, 11),
                servicePendingIntent(context, PlaybackService.ACTION_WIDGET_TOGGLE, 12),
                servicePendingIntent(context, PlaybackService.ACTION_WIDGET_NEXT, 13),
            )
        } else {
            Triple(openApp, openApp, openApp)
        }

        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        views.setOnClickPendingIntent(R.id.widget_previous, controls.first)
        views.setOnClickPendingIntent(R.id.widget_toggle, controls.second)
        views.setOnClickPendingIntent(R.id.widget_next, controls.third)

        views.setContentDescription(R.id.widget_cover, context.getString(R.string.widget_cover_desc))
        if (controlsActive) {
            views.setContentDescription(
                R.id.widget_toggle,
                context.getString(if (snapshot.isPlaying) R.string.widget_pause else R.string.widget_play),
            )
            views.setContentDescription(R.id.widget_previous, context.getString(R.string.widget_previous))
            views.setContentDescription(R.id.widget_next, context.getString(R.string.widget_next))
        } else {
            views.setContentDescription(R.id.widget_toggle, context.getString(R.string.widget_open))
            views.setContentDescription(R.id.widget_previous, context.getString(R.string.widget_open))
            views.setContentDescription(R.id.widget_next, context.getString(R.string.widget_open))
        }
        views.setContentDescription(R.id.widget_root, context.getString(R.string.widget_open))

        manager.updateAppWidget(ids, views)
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            10,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun servicePendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
