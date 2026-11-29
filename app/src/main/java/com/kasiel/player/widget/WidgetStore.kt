package com.kasiel.player.widget

import android.content.Context

/** Estado mínimo que o widget precisa para se desenhar sem depender do processo da UI. */
data class WidgetSnapshot(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val active: Boolean = false,
    val artworkPath: String? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val nextTitle: String = "",
    val nextArtist: String = "",
    val nextArtworkPath: String? = null,
    val nextDurationMs: Long = 0,
)

object WidgetStore {

    private const val PREFS = "kasiel_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "playing"
    private const val KEY_ACTIVE = "active"
    private const val KEY_ARTWORK = "artwork"
    private const val KEY_POSITION = "position"
    private const val KEY_DURATION = "duration"
    private const val KEY_NEXT_TITLE = "next_title"
    private const val KEY_NEXT_ARTIST = "next_artist"
    private const val KEY_NEXT_ARTWORK = "next_artwork"
    private const val KEY_NEXT_DURATION = "next_duration"

    fun save(context: Context, snapshot: WidgetSnapshot) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_ARTIST, snapshot.artist)
            .putBoolean(KEY_PLAYING, snapshot.isPlaying)
            .putBoolean(KEY_ACTIVE, snapshot.active)
            .putString(KEY_ARTWORK, snapshot.artworkPath)
            .putLong(KEY_POSITION, snapshot.positionMs)
            .putLong(KEY_DURATION, snapshot.durationMs)
            .putString(KEY_NEXT_TITLE, snapshot.nextTitle)
            .putString(KEY_NEXT_ARTIST, snapshot.nextArtist)
            .putString(KEY_NEXT_ARTWORK, snapshot.nextArtworkPath)
            .putLong(KEY_NEXT_DURATION, snapshot.nextDurationMs)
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
            positionMs = sp.getLong(KEY_POSITION, 0),
            durationMs = sp.getLong(KEY_DURATION, 0),
            nextTitle = sp.getString(KEY_NEXT_TITLE, null).orEmpty(),
            nextArtist = sp.getString(KEY_NEXT_ARTIST, null).orEmpty(),
            nextArtworkPath = sp.getString(KEY_NEXT_ARTWORK, null),
            nextDurationMs = sp.getLong(KEY_NEXT_DURATION, 0),
        )
    }
}
