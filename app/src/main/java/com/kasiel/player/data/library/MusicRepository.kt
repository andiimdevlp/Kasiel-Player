package com.kasiel.player.data.library

import android.content.Context
import com.kasiel.player.data.db.PlaylistDb
import com.kasiel.player.data.model.MusicFolder
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.prefs.AppPrefs
import com.kasiel.player.data.rename.FileName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mantém a biblioteca em memória, aplica o filtro de pastas e a ordenação.
 *
 * O filtro é aplicado em memória (não no SQL do MediaStore) porque o usuário muda as
 * pastas com frequência e a lista costuma ter poucos milhares de faixas.
 */
class MusicRepository(
    private val context: Context,
    private val prefs: AppPrefs,
    private val playlistDb: PlaylistDb,
) {

    private val scanner = MediaStoreScanner(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _allTracks = MutableStateFlow<List<Track>>(emptyList())
    val allTracks: StateFlow<List<Track>> = _allTracks.asStateFlow()

    private val _visibleTracks = MutableStateFlow<List<Track>>(emptyList())
    val visibleTracks: StateFlow<List<Track>> = _visibleTracks.asStateFlow()

    private val _folders = MutableStateFlow<List<MusicFolder>>(emptyList())
    val folders: StateFlow<List<MusicFolder>> = _folders.asStateFlow()

    private val _tracksByKey = MutableStateFlow<Map<String, Track>>(emptyMap())
    val tracksByKey: StateFlow<Map<String, Track>> = _tracksByKey.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _lastScanCount = MutableStateFlow(0)
    val lastScanCount: StateFlow<Int> = _lastScanCount.asStateFlow()

    init {
        scope.launch {
            combine(
                _allTracks,
                prefs.selectedFolders,
                prefs.sortMode,
            ) { tracks, selected, sort -> Triple(tracks, selected, sort) }
                .collect { (tracks, selected, sort) ->
                    val filtered = TrackQuery.filter(tracks, selected)
                    _visibleTracks.value = TrackQuery.sort(filtered, sort)
                }
        }
        scope.launch {
            _allTracks.collect { tracks ->
                _tracksByKey.value = tracks.associateBy { it.key }
                _folders.value = TrackQuery.folders(tracks)
            }
        }
    }

    /**
     * Relê o MediaStore. Também sincroniza a seleção de pastas: na primeira execução
     * todas entram (menos sons de sistema) e pastas novas passam a entrar marcadas.
     */
    suspend fun refresh(): Int = withContext(Dispatchers.IO) {
        _scanning.value = true
        try {
            val scanned = scanner.scan()
            // O MediaStore mantém o TITLE antigo mesmo depois de renomear o arquivo
            // (ele deriva das tags). O nome escolhido no app fica guardado localmente.
            val overrides = playlistDb.trackOverrides()
            val tracks = if (overrides.isEmpty()) {
                scanned
            } else {
                scanned.map { track ->
                    val chosenName = overrides[track.key]
                    if (chosenName != null) {
                        track.copy(
                            displayName = chosenName,
                            title = FileName.baseName(chosenName),
                        )
                    } else {
                        track
                    }
                }
            }
            if (tracks.isNotEmpty()) {
                prefs.syncFolders(tracks.mapTo(HashSet()) { it.folderKey })
            }
            _allTracks.value = tracks
            _lastScanCount.value = tracks.size
            _error.value = null
            tracks.size
        } catch (e: SecurityException) {
            _error.value = "Sem permissão para ler o áudio do aparelho."
            0
        } catch (e: Exception) {
            _error.value = "Não foi possível ler a biblioteca: ${e.message ?: "erro desconhecido"}"
            0
        } finally {
            _scanning.value = false
        }
    }

    fun track(key: String): Track? = _tracksByKey.value[key]

    fun visibleForKeys(keys: List<String>): List<Track> {
        val map = _tracksByKey.value
        return keys.mapNotNull { map[it] }
    }

    fun folderLabel(key: String): String =
        _folders.value.firstOrNull { it.key == key }?.label ?: key.substringAfterLast('|')
}
