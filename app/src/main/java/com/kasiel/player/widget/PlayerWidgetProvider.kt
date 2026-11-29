package com.kasiel.player.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * Widget 4x2 do player. O estado vem do PlaybackService; quando o serviço não está
 * ativo, os controles abrem o app em vez de tentar tocar uma fila vazia.
 */
class PlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        PlayerWidgetRenderer.update(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        PlayerWidgetRenderer.update(context)
    }

    override fun onEnabled(context: Context) {
        PlayerWidgetRenderer.update(context)
    }

    companion object {
        fun updateAll(context: Context) = PlayerWidgetRenderer.update(context)
    }
}
