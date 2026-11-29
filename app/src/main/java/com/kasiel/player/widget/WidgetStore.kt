package com.kasiel.player.widget

import android.content.Context

/** Estado mínimo que o widget precisa para se desenhar sem depender do processo da UI. */
data class WidgetSnapshot(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val active: Boolean = false,
    val artworkPath: String? = null,
)

object WidgetStore {

    private const val PREFS = "kasiel_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "playing"
    private const val KEY_ACTIVE = "active"
    private const val KEY_ARTWORK = "artwork"

    fun save(context: Context, snapshot: WidgetSnapshot) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_ARTIST, snapshot.artist)
            .putBoolean(KEY_PLAYING, snapshot.isPlaying)
            .putBoolean(KEY_ACTIVE, snapshot.active)
            .putString(KEY_ARTWORK, snapshot.artworkPath)
            .apply()
    }

    fun load(context: Context): WidgetSnapshot {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            title = sp.getString(KEY_TITLE, null).orEmpty(),
            artist = sp.getString(KEY_ARTIST, null).orEmpty(),
            isPlaying = sp.getBoolean(KEY_PLAYING, false),
            active = sp.getBoolean(KEY_ACTIVE, false),
            artworkPath = sp.getString(KEY_ARTWORK, null),
        )
    }
}
