package com.kasiel.player

import android.app.Application
import android.content.Context
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.db.PlaylistDb
import com.kasiel.player.data.delete.MediaDeleter
import com.kasiel.player.data.library.MusicRepository
import com.kasiel.player.data.prefs.AppPrefs
import com.kasiel.player.data.rename.MediaRenamer

/**
 * Grafo de dependências manual — sem Hilt/Koin para manter o APK pequeno e o build rápido.
 */
class AppContainer(context: Context) {
    val prefs = AppPrefs(context)
    val playlistDb = PlaylistDb(context)
    val musicRepository = MusicRepository(context, prefs, playlistDb)
    val coverRepository = CoverRepository(context, prefs)
    val mediaDeleter = MediaDeleter(context)
    val mediaRenamer = MediaRenamer(context)
}
