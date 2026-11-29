package com.kasiel.player.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

enum class WidgetKind(
    val provider: Class<out AppWidgetProvider>,
    val layout: Int,
    val waveOnly: Boolean,
) {
    SmallCover(SmallCoverWidgetProvider::class.java, com.kasiel.player.R.layout.widget_small_cover, false),
    SmallWave(SmallWaveWidgetProvider::class.java, com.kasiel.player.R.layout.widget_small_wave, true),
    MediumCover(MediumCoverWidgetProvider::class.java, com.kasiel.player.R.layout.widget_medium_cover, false),
    MediumWave(MediumWaveWidgetProvider::class.java, com.kasiel.player.R.layout.widget_medium_wave, true),
    Large(LargeWidgetProvider::class.java, com.kasiel.player.R.layout.widget_large, false),
    ;

    val isSmall: Boolean get() = this == SmallCover || this == SmallWave
    val isLarge: Boolean get() = this == Large
}

abstract class BaseWidgetProvider : AppWidgetProvider() {

    abstract val kind: WidgetKind

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        PlayerWidgetRenderer.update(context, kind)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        PlayerWidgetRenderer.update(context, kind)
    }

    override fun onEnabled(context: Context) {
        PlayerWidgetRenderer.update(context, kind)
    }

    override fun onReceive(context: Context, intent: android.content.Intent) {
        super.onReceive(context, intent)
        if (intent.action == android.content.Intent.ACTION_MY_PACKAGE_REPLACED) {
            PlayerWidgetRenderer.update(context, kind)
        }
    }
}

class SmallCoverWidgetProvider : BaseWidgetProvider() {
    override val kind = WidgetKind.SmallCover
}

class SmallWaveWidgetProvider : BaseWidgetProvider() {
    override val kind = WidgetKind.SmallWave
}

class MediumCoverWidgetProvider : BaseWidgetProvider() {
    override val kind = WidgetKind.MediumCover
}

class MediumWaveWidgetProvider : BaseWidgetProvider() {
    override val kind = WidgetKind.MediumWave
}

class LargeWidgetProvider : BaseWidgetProvider() {
    override val kind = WidgetKind.Large
}

object PlayerWidgetUpdater {
    fun updateAll(context: Context) {
        WidgetKind.entries.forEach { kind ->
            PlayerWidgetRenderer.update(context, kind)
        }
    }
}
