package com.kasiel.player.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kasiel.player.KasielApp
import com.kasiel.player.data.covers.CoverOutcome
import com.kasiel.player.data.covers.CoverSource
import com.kasiel.player.data.model.MusicFolder
import com.kasiel.player.data.model.Playlist
import com.kasiel.player.data.model.SortMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.prefs.AppPrefs
import com.kasiel.player.data.rename.RenameResult
import com.kasiel.player.util.hasAudioPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CoverTaskState(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val found: Int = 0,
)

data class LibraryUiState(
    val permissionGranted: Boolean = false,
    val loading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val baseCount: Int = 0,
    val allCount: Int = 0,
    val folders: List<MusicFolder> = emptyList(),
    val selectedFolders: Set<String> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val favoriteKeys: Set<String> = emptySet(),
    val sortMode: SortMode = SortMode.TitleAsc,
    val query: String = "",
    val activePlaylistId: Long? = null,
    val activePlaylistName: String? = null,
    val playlistPreviews: Map<Long, List<Track>> = emptyMap(),
    val playlistDurations: Map<Long, Long> = emptyMap(),
    val coverUpdates: Long = 0L,
    val coverBytes: Long = 0,
    val coverTask: CoverTaskState = CoverTaskState(),
    val message: String? = null,
    val error: String? = null,
) {
    val isFiltering: Boolean get() = query.isNotBlank() || activePlaylistId != null
    val favoritesCount: Int get() = favoriteKeys.size
}

/**
 * Cérebro da biblioteca: permissão, varredura, pastas, playlists, capas e exclusão.
 * A UI só chama métodos e lê [uiState].
 */
class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KasielApp).container
    private val prefs: AppPrefs = container.prefs
    private val repo = container.musicRepository
    private val db = container.playlistDb
    private val covers = container.coverRepository
    private val mediaDeleter = container.mediaDeleter
    private val mediaRenamer = container.mediaRenamer
    private val app = getApplication<Application>()

    private val _ui = MutableStateFlow(
        LibraryUiState(
            permissionGranted = hasAudioPermission(app),
            selectedFolders = prefs.selectedFolders.value ?: emptySet(),
            sortMode = prefs.sortMode.value,
        ),
    )
    val uiState: StateFlow<LibraryUiState> = _ui.asStateFlow()

    private val activePlaylistTracks = MutableStateFlow<List<Track>?>(null)
    private val queryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            combine(repo.visibleTracks, queryFlow, activePlaylistTracks) { visible, query, playlistTracks ->
                val base = playlistTracks ?: visible
                Triple(base, filterByQuery(base, query), query)
            }.collect { (base, filtered, query) ->
                _ui.update {
                    it.copy(tracks = filtered, baseCount = base.size, query = query)
                }
            }
        }
        viewModelScope.launch {
            repo.folders.collect { folders -> _ui.update { it.copy(folders = folders) } }
        }
        viewModelScope.launch {
            repo.allTracks.collect { tracks -> _ui.update { it.copy(allCount = tracks.size) } }
        }
        viewModelScope.launch {
            prefs.selectedFolders.collect { selected ->
                _ui.update { it.copy(selectedFolders = selected ?: emptySet()) }
            }
        }
        viewModelScope.launch {
            prefs.sortMode.collect { sort -> _ui.update { it.copy(sortMode = sort) } }
        }
        viewModelScope.launch {
            repo.scanning.collect { scanning -> _ui.update { it.copy(loading = scanning) } }
        }
        viewModelScope.launch {
            repo.error.collect { error -> if (error != null) _ui.update { it.copy(error = error) } }
        }
        viewModelScope.launch {
            covers.updates.collect { value ->
                _ui.update { it.copy(coverUpdates = value) }
            }
        }
        viewModelScope.launch {
            reloadPlaylists()
            updateCoverBytes()
            if (hasAudioPermission(app)) refresh() else _ui.update { it.copy(permissionGranted = false) }
        }
    }

    // -------------------------------------------------------------- biblioteca

    fun refresh() {
        if (_ui.value.loading) return
        viewModelScope.launch {
            val granted = hasAudioPermission(app)
            _ui.update { it.copy(permissionGranted = granted, loading = granted) }
            if (!granted) {
                _ui.update {
                    it.copy(
                        error = "Permita o acesso às músicas para montar a biblioteca.",
                    )
                }
                return@launch
            }
            repo.refresh()
            val validKeys = repo.allTracks.value.mapTo(HashSet()) { it.key }
            withContext(Dispatchers.IO) { db.cleanupMissing(validKeys) }
            _ui.update { it.copy(permissionGranted = true, loading = false) }
            reloadPlaylists()
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _ui.update { it.copy(permissionGranted = granted) }
        if (granted) refresh()
    }

    fun setQuery(value: String) {
        queryFlow.value = value
    }

    fun setSortMode(mode: SortMode) {
        prefs.setSortMode(mode)
    }

    fun setFolderEnabled(folderKey: String, enabled: Boolean) {
        val current = _ui.value.selectedFolders
        prefs.setSelectedFolders(if (enabled) current + folderKey else current - folderKey)
    }

    fun selectAllFolders() {
        prefs.setSelectedFolders(_ui.value.folders.mapTo(HashSet()) { it.key })
    }

    fun selectNoFolders() {
        prefs.setSelectedFolders(emptySet())
    }

    fun selectPlaylist(id: Long?) {
        val name = when {
            id == null -> null
            id == FAVORITES_ID -> FAVORITES_NAME
            else -> _ui.value.playlists.firstOrNull { it.id == id }?.name
        }
        _ui.update { it.copy(activePlaylistId = id, activePlaylistName = name) }
        viewModelScope.launch {
            activePlaylistTracks.value = if (id == null) {
                null
            } else {
                withContext(Dispatchers.IO) { loadPlaylistTracks(id) }
            }
        }
    }

    // --------------------------------------------------------------- playlists

    fun createPlaylist(name: String, track: Track? = null) {
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) { db.createPlaylist(name) }
            if (id == null) {
                showMessage("Já existe uma playlist com esse nome.")
                return@launch
            }
            var added = false
            if (track != null) {
                added = withContext(Dispatchers.IO) { db.addTrack(id, track.key) }
            }
            reloadPlaylists()
            showMessage(
                if (added) "Playlist “${name.trim()}” criada com a faixa atual."
                else "Playlist “${name.trim()}” criada.",
            )
        }
    }

    fun addToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) { db.addTrack(playlistId, track.key) }
            val name = _ui.value.playlists.firstOrNull { it.id == playlistId }?.name ?: "playlist"
            if (added) {
                reloadPlaylists()
                showMessage("“${track.displayTitle}” adicionada a $name.")
            } else {
                showMessage("“${track.displayTitle}” já está em $name.")
            }
        }
    }

    fun removeFromPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.removeTrack(playlistId, track.key) }
            reloadPlaylists()
            showMessage("“${track.displayTitle}” removida da playlist.")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val name = _ui.value.playlists.firstOrNull { it.id == playlistId }?.name.orEmpty()
            withContext(Dispatchers.IO) { db.deletePlaylist(playlistId) }
            if (_ui.value.activePlaylistId == playlistId) selectPlaylist(null)
            reloadPlaylists()
            showMessage("Playlist “$name” excluída.")
        }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { db.renamePlaylist(playlistId, name) }
            if (!ok) showMessage("Não foi possível renomear (nome vazio ou repetido).")
            reloadPlaylists()
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val nowFavorite = withContext(Dispatchers.IO) { db.toggleFavorite(track.key) }
            reloadPlaylists()
            showMessage(
                if (nowFavorite) "“${track.displayTitle}” adicionada às Favoritas."
                else "“${track.displayTitle}” removida das Favoritas.",
            )
        }
    }

    fun playlistsContaining(track: Track): Set<Long> = db.playlistsContaining(track.key)

    /** Versão segura para chamar de corrotinas da UI (consulta em IO). */
    suspend fun playlistsContainingAsync(track: Track): Set<Long> =
        withContext(Dispatchers.IO) { db.playlistsContaining(track.key) }

    fun trackByKey(key: String?): Track? = key?.let { repo.track(it) }

    fun toggleTrackInPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            val contained = withContext(Dispatchers.IO) {
                db.playlistTrackKeys(playlistId).contains(track.key)
            }
            if (contained) {
                withContext(Dispatchers.IO) { db.removeTrack(playlistId, track.key) }
                reloadPlaylists()
                showMessage("Removida da playlist.")
            } else {
                val added = withContext(Dispatchers.IO) { db.addTrack(playlistId, track.key) }
                reloadPlaylists()
                if (added) showMessage("Adicionada à playlist.") else showMessage("Já estava na playlist.")
            }
        }
    }

    // ------------------------------------------------------------------- capas

    fun autoFetchCover(track: Track) {
        if (!prefs.autoCovers.value) return
        if (covers.hasCachedCover(track)) return
        viewModelScope.launch {
            val outcome = covers.ensureCover(track, allowNetwork = true)
            if (outcome is CoverOutcome.Ready && outcome.source != CoverSource.Cache) {
                updateCoverBytes()
            }
        }
    }

    fun downloadCover(track: Track) {
        viewModelScope.launch {
            when (val outcome = covers.refreshFromInternet(track)) {
                is CoverOutcome.Ready -> {
                    updateCoverBytes()
                    showMessage("Capa baixada (${outcome.source.label}).")
                }
                CoverOutcome.NotFound -> showMessage("Nenhuma capa encontrada para esta faixa.")
                CoverOutcome.NoNetwork -> showMessage("Sem internet para baixar a capa.")
                is CoverOutcome.Failed -> showMessage(outcome.message)
            }
        }
    }

    fun fetchMissingCovers(limit: Int = 30) {
        if (_ui.value.coverTask.running) return
        viewModelScope.launch {
            val missing = _ui.value.tracks.filter { !covers.hasCachedCover(it) }.take(limit)
            if (missing.isEmpty()) {
                showMessage("Todas as músicas visíveis já têm capa.")
                return@launch
            }
            _ui.update {
                it.copy(coverTask = CoverTaskState(running = true, total = missing.size))
            }
            var found = 0
            missing.forEach { track ->
                val outcome = covers.ensureCover(track, allowNetwork = true, force = true)
                if (outcome is CoverOutcome.Ready && outcome.source != CoverSource.Cache) found++
                _ui.update { state ->
                    state.copy(
                        coverTask = state.coverTask.copy(
                            done = state.coverTask.done + 1,
                            found = found,
                        ),
                    )
                }
            }
            _ui.update { it.copy(coverTask = CoverTaskState()) }
            updateCoverBytes()
            showMessage("Busca concluída: $found capa(s) nova(s).")
        }
    }

    fun clearCovers() {
        viewModelScope.launch {
            val removed = covers.clearCache()
            updateCoverBytes()
            showMessage(if (removed > 0) "Cache de capas limpo ($removed imagens)." else "Não havia capas no cache.")
        }
    }

    // ---------------------------------------------------------------- exclusão

    fun onDeleted(count: Int) {
        if (count <= 0) return
        showMessage(if (count == 1) "Música excluída do aparelho." else "$count músicas excluídas do aparelho.")
        refresh()
    }

    /** Android 8–10: exclusão direta (o sistema não tem diálogo de consentimento). */
    fun deleteLegacy(tracks: List<Track>) {
        viewModelScope.launch {
            val removed = mediaDeleter.deleteLegacy(tracks)
            onDeleted(removed)
        }
    }

    /** Renomeia o arquivo real no MediaStore depois do consentimento do sistema. */
    fun renameTrack(trackKey: String, newDisplayName: String) {
        viewModelScope.launch {
            val track = repo.track(trackKey) ?: return@launch
            when (val result = withContext(Dispatchers.IO) {
                mediaRenamer.rename(track, newDisplayName)
            }) {
                is RenameResult.Success -> {
                    withContext(Dispatchers.IO) {
                        db.setTrackOverride(track.key, result.displayName)
                    }
                    showMessage("Arquivo renomeado para “${result.displayName}”.")
                    refresh()
                }
                is RenameResult.Failure -> showMessage(result.message)
                RenameResult.NeedsConsent -> showMessage(
                    "O Android precisa pedir confirmação para modificar o arquivo. Tente novamente.",
                )
            }
        }
    }

    fun showMessage(text: String) {
        _ui.update { it.copy(message = text) }
    }

    fun consumeMessage() {
        _ui.update { it.copy(message = null) }
    }

    fun consumeError() {
        _ui.update { it.copy(error = null) }
    }

    // ----------------------------------------------------------------- interno

    private suspend fun reloadPlaylists() {
        val lists = withContext(Dispatchers.IO) { db.playlists() }
        val favorites = withContext(Dispatchers.IO) { db.favoriteKeys() }
        val previews = withContext(Dispatchers.IO) {
            val map = HashMap<Long, List<Track>>()
            lists.forEach { playlist ->
                map[playlist.id] = repo.visibleForKeys(
                    db.playlistTrackKeys(playlist.id).take(4),
                )
            }
            map[FAVORITES_ID] = repo.visibleForKeys(favorites.take(4))
            map
        }
        val durations = withContext(Dispatchers.IO) {
            val map = HashMap<Long, Long>()
            lists.forEach { playlist ->
                map[playlist.id] = repo.visibleForKeys(db.playlistTrackKeys(playlist.id))
                    .sumOf { it.durationMs }
            }
            map[FAVORITES_ID] = repo.visibleForKeys(favorites).sumOf { it.durationMs }
            map
        }
        _ui.update {
            val activeId = it.activePlaylistId
            val activeName = when {
                activeId == null -> null
                activeId == FAVORITES_ID -> FAVORITES_NAME
                else -> lists.firstOrNull { p -> p.id == activeId }?.name ?: it.activePlaylistName
            }
            it.copy(
                playlists = lists,
                favoriteKeys = favorites.toSet(),
                playlistPreviews = previews,
                playlistDurations = durations,
                activePlaylistName = activeName,
            )
        }
        if (_ui.value.activePlaylistId != null) {
            val id = _ui.value.activePlaylistId ?: return
            activePlaylistTracks.value = withContext(Dispatchers.IO) { loadPlaylistTracks(id) }
        }
    }

    private fun loadPlaylistTracks(playlistId: Long): List<Track> {
        val keys = if (playlistId == FAVORITES_ID) {
            db.favoriteKeys()
        } else {
            db.playlistTrackKeys(playlistId)
        }
        return repo.visibleForKeys(keys)
    }

    private suspend fun updateCoverBytes() {
        val bytes = withContext(Dispatchers.IO) { covers.cacheSizeBytes() }
        _ui.update { it.copy(coverBytes = bytes) }
    }

    private fun filterByQuery(tracks: List<Track>, query: String): List<Track> {
        val term = query.trim()
        if (term.isEmpty()) return tracks
        val lower = term.lowercase()
        return tracks.filter { track ->
            track.displayTitle.lowercase().contains(lower) ||
                track.displayArtist.lowercase().contains(lower) ||
                track.displayAlbum.lowercase().contains(lower) ||
                track.folderPath.lowercase().contains(lower)
        }
    }

    companion object {
        const val FAVORITES_ID = -1L
        const val FAVORITES_NAME = "Favoritas"

        fun factory(application: Application) = viewModelFactory {
            initializer { LibraryViewModel(application) }
        }
    }
}

private val CoverSource.label: String
    get() = when (this) {
        CoverSource.Cache -> "cache"
        CoverSource.Embedded -> "arquivo"
        CoverSource.Internet -> "internet"
    }
