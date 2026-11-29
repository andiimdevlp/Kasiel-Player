package com.kasiel.player.data.prefs

import android.content.Context
import com.kasiel.player.data.model.ArtDisplayMode
import com.kasiel.player.data.model.SortMode
import com.kasiel.player.data.model.ThemeMode
import com.kasiel.player.data.model.VisualizerMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferências simples em SharedPreferences — sem DataStore/Room para manter o APK pequeno.
 * Tudo é exposto como StateFlow para a UI reagir.
 */
class AppPrefs(context: Context) {

    private val sp = context.getSharedPreferences("kasiel_player_prefs", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(ThemeMode.fromName(sp.getString(KEY_THEME, null)))
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _sortMode = MutableStateFlow(SortMode.fromName(sp.getString(KEY_SORT, null)))
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    private val _visualizerMode =
        MutableStateFlow(VisualizerMode.fromName(sp.getString(KEY_VISUALIZER, null)))
    val visualizerMode: StateFlow<VisualizerMode> = _visualizerMode.asStateFlow()

    private val _artDisplay =
        MutableStateFlow(ArtDisplayMode.fromName(sp.getString(KEY_ART_DISPLAY, null)))
    val artDisplay: StateFlow<ArtDisplayMode> = _artDisplay.asStateFlow()

    private val _autoCovers = MutableStateFlow(sp.getBoolean(KEY_AUTO_COVERS, true))
    val autoCovers: StateFlow<Boolean> = _autoCovers.asStateFlow()

    private val _foldersInitialized = MutableStateFlow(sp.getBoolean(KEY_FOLDERS_INIT, false))
    val foldersInitialized: StateFlow<Boolean> = _foldersInitialized.asStateFlow()

    /**
     * Pastas selecionadas. `null` significa "ainda não inicializado" — na primeira
     * varredura o app seleciona todas as pastas, menos sons de sistema.
     */
    private val _selectedFolders = MutableStateFlow(
        sp.getStringSet(KEY_FOLDERS, null)?.toSet(),
    )
    val selectedFolders: StateFlow<Set<String>?> = _selectedFolders.asStateFlow()

    fun setTheme(mode: ThemeMode) {
        sp.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
    }

    fun setSortMode(mode: SortMode) {
        sp.edit().putString(KEY_SORT, mode.name).apply()
        _sortMode.value = mode
    }

    fun setVisualizerMode(mode: VisualizerMode) {
        sp.edit().putString(KEY_VISUALIZER, mode.name).apply()
        _visualizerMode.value = mode
    }

    fun setArtDisplay(mode: ArtDisplayMode) {
        sp.edit().putString(KEY_ART_DISPLAY, mode.name).apply()
        _artDisplay.value = mode
    }

    fun setAutoCovers(enabled: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_COVERS, enabled).apply()
        _autoCovers.value = enabled
    }

    fun setSelectedFolders(folders: Set<String>) {
        sp.edit().putStringSet(KEY_FOLDERS, folders).putBoolean(KEY_FOLDERS_INIT, true).apply()
        _selectedFolders.value = folders
        _foldersInitialized.value = true
    }

    /**
     * Mantém a seleção coerente entre varreduras:
     * - primeira execução: marca todas as pastas, exceto sons de sistema;
     * - depois: pastas novas (que ainda não eram conhecidas) entram marcadas,
     *   mas pastas que o usuário desmarcou continuam desmarcadas.
     */
    fun syncFolders(allFolderKeys: Set<String>) {
        val known = sp.getStringSet(KEY_KNOWN_FOLDERS, null).orEmpty()
        val current = _selectedFolders.value
        val updated = if (current == null || !_foldersInitialized.value) {
            FolderSelection.defaultSelected(allFolderKeys)
        } else {
            FolderSelection.mergeNew(allFolderKeys, known, current)
        }
        sp.edit()
            .putStringSet(KEY_FOLDERS, updated)
            .putStringSet(KEY_KNOWN_FOLDERS, allFolderKeys)
            .putBoolean(KEY_FOLDERS_INIT, true)
            .apply()
        _selectedFolders.value = updated
        _foldersInitialized.value = true
    }

    fun setLastPlayed(trackKey: String?, positionMs: Long) {
        sp.edit()
            .putString(KEY_LAST_TRACK, trackKey)
            .putLong(KEY_LAST_POSITION, positionMs.coerceAtLeast(0))
            .apply()
    }

    fun lastPlayedTrackKey(): String? = sp.getString(KEY_LAST_TRACK, null)
    fun lastPlayedPositionMs(): Long = sp.getLong(KEY_LAST_POSITION, 0)

    fun setCoversClearedAt(timestamp: Long) {
        sp.edit().putLong(KEY_COVERS_CLEARED, timestamp).apply()
    }

    fun coversClearedAt(): Long = sp.getLong(KEY_COVERS_CLEARED, 0)

    fun setLastUpdateCheckAt(timestamp: Long) {
        sp.edit().putLong(KEY_UPDATE_CHECK, timestamp).apply()
    }

    fun lastUpdateCheckAt(): Long = sp.getLong(KEY_UPDATE_CHECK, 0)

    fun setLastNotifiedUpdate(version: String) {
        sp.edit().putString(KEY_UPDATE_NOTIFIED, version).apply()
    }

    fun lastNotifiedUpdate(): String? = sp.getString(KEY_UPDATE_NOTIFIED, null)

    fun setDismissedUpdate(version: String) {
        sp.edit().putString(KEY_UPDATE_DISMISSED, version).apply()
    }

    fun dismissedUpdate(): String? = sp.getString(KEY_UPDATE_DISMISSED, null)

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_SORT = "sort"
        const val KEY_VISUALIZER = "visualizer"
        const val KEY_ART_DISPLAY = "art_display"
        const val KEY_AUTO_COVERS = "auto_covers"
        const val KEY_FOLDERS = "folders"
        const val KEY_FOLDERS_INIT = "folders_initialized"
        const val KEY_KNOWN_FOLDERS = "known_folders"
        const val KEY_LAST_TRACK = "last_track"
        const val KEY_LAST_POSITION = "last_position"
        const val KEY_COVERS_CLEARED = "covers_cleared_at"
        const val KEY_UPDATE_CHECK = "update_check_at"
        const val KEY_UPDATE_NOTIFIED = "update_notified"
        const val KEY_UPDATE_DISMISSED = "update_dismissed"
    }
}
