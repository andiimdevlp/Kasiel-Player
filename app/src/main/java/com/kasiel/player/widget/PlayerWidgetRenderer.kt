package com.kasiel.player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import com.kasiel.player.MainActivity
import com.kasiel.player.R
import com.kasiel.player.playback.PlaybackService
import com.kasiel.player.util.formatDuration
import java.util.concurrent.Executors

/**
 * Renderiza os cinco widgets. Cada provider tem seu layout e seu conjunto de controles:
 * 2×2 capa, 2×2 visualizador, 4×2 capa, 4×2 visualizador e 4×4 capa + fila.
 */
object PlayerWidgetRenderer {

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "kasiel-widget").apply { isDaemon = true }
    }

    fun update(context: Context, kind: WidgetKind? = null) {
        val app = context.applicationContext
        val kinds = if (kind == null) WidgetKind.entries.toList() else listOf(kind)
        kinds.forEach { target ->
            executor.execute { runCatching { render(app, target) } }
        }
    }

    private fun render(context: Context, kind: WidgetKind) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, kind.provider))
        if (ids.isEmpty()) return

        val snapshot = WidgetStore.load(context)
        val views = RemoteViews(context.packageName, kind.layout)
        val active = snapshot.active && PlaybackService.isRunning
        val openApp = openAppPendingIntent(context)
        val toggle = if (active) {
            servicePendingIntent(context, PlaybackService.ACTION_WIDGET_TOGGLE, 12)
        } else {
            openApp
        }

        when {
            kind.isSmall -> bindSmall(context, views, snapshot, kind, active, openApp, toggle)
            kind.isLarge -> bindLarge(context, views, snapshot, active, openApp, toggle)
            else -> bindMedium(context, views, snapshot, kind, active, openApp, toggle)
        }

        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        manager.updateAppWidget(ids, views)
    }

    private fun bindSmall(
        context: Context,
        views: RemoteViews,
        snapshot: WidgetSnapshot,
        kind: WidgetKind,
        active: Boolean,
        openApp: PendingIntent,
        toggle: PendingIntent,
    ) {
        val hasTrack = snapshot.title.isNotBlank()
        if (kind.waveOnly) {
            bindFrames(
                views = views,
                flipperId = R.id.widget_art_flipper,
                frameIds = intArrayOf(
                    R.id.widget_art_0,
                    R.id.widget_art_1,
                    R.id.widget_art_2,
                    R.id.widget_art_3,
                ),
                bitmaps = WidgetArt.frames(snapshot, waveOnly = true, size = 200),
                animate = snapshot.isPlaying,
            )
        } else {
            views.setImageViewBitmap(R.id.widget_art, WidgetArt.small(snapshot, false, size = 360))
        }
        views.setTextViewText(
            R.id.widget_title,
            if (hasTrack) snapshot.title else context.getString(R.string.widget_empty_title),
        )
        views.setTextViewText(
            R.id.widget_artist,
            when {
                snapshot.artist.isNotBlank() -> artistLine(snapshot)
                hasTrack -> ""
                else -> context.getString(R.string.widget_empty_artist)
            },
        )
        views.setImageViewResource(
            R.id.widget_toggle,
            if (snapshot.isPlaying) R.drawable.widget_pause else R.drawable.widget_play,
        )
        views.setOnClickPendingIntent(R.id.widget_toggle, toggle)
        views.setContentDescription(
            R.id.widget_toggle,
            context.getString(
                if (active && snapshot.isPlaying) R.string.widget_pause
                else if (active) R.string.widget_play
                else R.string.widget_open,
            ),
        )
        views.setContentDescription(R.id.widget_root, context.getString(R.string.widget_open))
        views.setContentDescription(R.id.widget_art, context.getString(R.string.widget_cover_desc))
    }

    private fun bindMedium(
        context: Context,
        views: RemoteViews,
        snapshot: WidgetSnapshot,
        kind: WidgetKind,
        active: Boolean,
        openApp: PendingIntent,
        toggle: PendingIntent,
    ) {
        val hasTrack = snapshot.title.isNotBlank()
        if (kind.waveOnly) {
            bindFrames(
                views = views,
                flipperId = R.id.widget_cover_flipper,
                frameIds = intArrayOf(
                    R.id.widget_cover_0,
                    R.id.widget_cover_1,
                    R.id.widget_cover_2,
                    R.id.widget_cover_3,
                ),
                bitmaps = WidgetArt.frames(snapshot, waveOnly = true, size = 160),
                animate = snapshot.isPlaying,
            )
        } else {
            views.setImageViewBitmap(R.id.widget_cover, WidgetArt.thumb(snapshot, false, size = 160))
        }
        views.setTextViewText(R.id.widget_kicker, context.getString(
            if (kind.waveOnly) R.string.widget_visualizer else R.string.widget_now_playing,
        ))
        views.setTextViewText(
            R.id.widget_title,
            if (hasTrack) snapshot.title else context.getString(R.string.widget_empty_title),
        )
        views.setTextViewText(
            R.id.widget_artist,
            when {
                snapshot.artist.isNotBlank() -> artistLine(snapshot)
                hasTrack -> ""
                else -> context.getString(R.string.widget_empty_artist)
            },
        )
        applyProgress(views, snapshot)
        bindControls(context, views, snapshot, active, openApp, toggle)
        views.setContentDescription(R.id.widget_root, context.getString(R.string.widget_open))
        views.setContentDescription(R.id.widget_cover, context.getString(R.string.widget_cover_desc))
    }

    private fun bindLarge(
        context: Context,
        views: RemoteViews,
        snapshot: WidgetSnapshot,
        active: Boolean,
        openApp: PendingIntent,
        toggle: PendingIntent,
    ) {
        val hasTrack = snapshot.title.isNotBlank()
        val night = isNight(context)
        val wave = night || snapshot.artworkPath.isNullOrBlank()
        if (wave) {
            views.setViewVisibility(R.id.widget_cover, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_cover_flipper, android.view.View.VISIBLE)
            bindFrames(
                views = views,
                flipperId = R.id.widget_cover_flipper,
                frameIds = intArrayOf(
                    R.id.widget_cover_0,
                    R.id.widget_cover_1,
                    R.id.widget_cover_2,
                    R.id.widget_cover_3,
                ),
                bitmaps = WidgetArt.frames(snapshot, waveOnly = true, size = 220),
                animate = snapshot.isPlaying,
            )
        } else {
            views.setViewVisibility(R.id.widget_cover_flipper, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_cover, android.view.View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_cover, WidgetArt.thumb(snapshot, false, size = 220))
        }
        views.setTextViewText(
            R.id.widget_kicker,
            context.getString(if (wave) R.string.widget_visualizer else R.string.widget_now_playing),
        )
        views.setTextViewText(
            R.id.widget_title,
            if (hasTrack) snapshot.title else context.getString(R.string.widget_empty_title),
        )
        views.setTextViewText(
            R.id.widget_artist,
            when {
                snapshot.artist.isNotBlank() -> artistLine(snapshot)
                hasTrack -> ""
                else -> context.getString(R.string.widget_empty_artist)
            },
        )
        applyProgress(views, snapshot)
        views.setTextViewText(R.id.widget_elapsed, formatDuration(snapshot.positionMs))
        views.setTextViewText(R.id.widget_total, formatDuration(snapshot.durationMs))
        bindControls(context, views, snapshot, active, openApp, toggle)

        if (snapshot.nextTitle.isNotBlank()) {
            views.setViewVisibility(R.id.widget_next_label, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_next_row, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_next_art, android.view.View.VISIBLE)
            views.setTextViewText(R.id.widget_next_title, snapshot.nextTitle)
            views.setTextViewText(R.id.widget_next_duration, formatDuration(snapshot.nextDurationMs))
            views.setImageViewBitmap(
                R.id.widget_next_art,
                WidgetArt.queueThumb(snapshot.nextArtworkPath),
            )
        } else if (hasTrack) {
            views.setViewVisibility(R.id.widget_next_label, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_next_row, android.view.View.VISIBLE)
            views.setViewVisibility(R.id.widget_next_art, android.view.View.GONE)
            views.setTextViewText(R.id.widget_next_title, context.getString(R.string.widget_next_empty))
            views.setTextViewText(R.id.widget_next_duration, "")
        } else {
            views.setViewVisibility(R.id.widget_next_label, android.view.View.GONE)
            views.setViewVisibility(R.id.widget_next_row, android.view.View.GONE)
        }
        views.setContentDescription(R.id.widget_root, context.getString(R.string.widget_open))
        views.setContentDescription(R.id.widget_cover, context.getString(R.string.widget_cover_desc))
    }

    private fun bindControls(
        context: Context,
        views: RemoteViews,
        snapshot: WidgetSnapshot,
        active: Boolean,
        openApp: PendingIntent,
        toggle: PendingIntent,
    ) {
        val previous = if (active) {
            servicePendingIntent(context, PlaybackService.ACTION_WIDGET_PREVIOUS, 11)
        } else {
            openApp
        }
        val next = if (active) {
            servicePendingIntent(context, PlaybackService.ACTION_WIDGET_NEXT, 13)
        } else {
            openApp
        }
        views.setImageViewResource(
            R.id.widget_toggle,
            if (snapshot.isPlaying) R.drawable.widget_pause else R.drawable.widget_play,
        )
        views.setOnClickPendingIntent(R.id.widget_previous, previous)
        views.setOnClickPendingIntent(R.id.widget_toggle, toggle)
        views.setOnClickPendingIntent(R.id.widget_next, next)
        views.setContentDescription(
            R.id.widget_toggle,
            context.getString(
                if (active && snapshot.isPlaying) R.string.widget_pause
                else if (active) R.string.widget_play
                else R.string.widget_open,
            ),
        )
        views.setContentDescription(
            R.id.widget_previous,
            context.getString(if (active) R.string.widget_previous else R.string.widget_open),
        )
        views.setContentDescription(
            R.id.widget_next,
            context.getString(if (active) R.string.widget_next else R.string.widget_open),
        )
    }

    private fun bindFrames(
        views: RemoteViews,
        flipperId: Int,
        frameIds: IntArray,
        bitmaps: List<android.graphics.Bitmap>,
        animate: Boolean,
    ) {
        frameIds.forEachIndexed { index, id ->
            val bitmap = bitmaps.getOrNull(index) ?: bitmaps.last()
            views.setImageViewBitmap(id, bitmap)
        }
    }

    private fun artistLine(snapshot: WidgetSnapshot): String = buildString {
        append(snapshot.artist)
        if (snapshot.durationMs > 0) {
            if (isNotEmpty()) append(" · ")
            append(formatDuration(snapshot.durationMs))
        }
    }

    private fun applyProgress(views: RemoteViews, snapshot: WidgetSnapshot) {        val progress = if (snapshot.durationMs > 0) {
            (snapshot.positionMs * 1000 / snapshot.durationMs).coerceIn(0, 1000).toInt()
        } else {
            0
        }
        views.setProgressBar(R.id.widget_progress, 1000, progress, false)
    }

    private fun isNight(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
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
