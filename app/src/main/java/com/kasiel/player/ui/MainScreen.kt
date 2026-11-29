package com.kasiel.player.ui

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kasiel.player.KasielApp
import com.kasiel.player.data.model.ArtDisplayMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.model.VisualizerMode
import com.kasiel.player.data.update.UpdateUiBus
import com.kasiel.player.playback.PlaybackViewModel
import com.kasiel.player.ui.components.AddToPlaylistSheet
import com.kasiel.player.ui.components.AppTab
import com.kasiel.player.ui.components.ConfirmDeleteDialog
import com.kasiel.player.ui.components.CreatePlaylistSheet
import com.kasiel.player.ui.components.KasielBottomBar
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.KasielSnackbar
import com.kasiel.player.ui.components.MiniPlayer
import com.kasiel.player.ui.components.QueueSheet
import com.kasiel.player.ui.components.RenameTrackSheet
import com.kasiel.player.ui.components.StyleSheet
import com.kasiel.player.ui.components.TrackActionsSheet
import com.kasiel.player.ui.components.UpdateSheet
import com.kasiel.player.ui.components.rememberCoverBitmap
import com.kasiel.player.ui.screens.FoldersScreen
import com.kasiel.player.ui.screens.LibraryScreen
import com.kasiel.player.ui.screens.NowPlayingScreen
import com.kasiel.player.ui.screens.PlaylistDetailScreen
import com.kasiel.player.ui.screens.PlaylistsScreen
import com.kasiel.player.ui.screens.SettingsScreen
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.ui.update.UpdateViewModel
import com.kasiel.player.util.canRequestNotifications
import com.kasiel.player.util.hasAudioPermission

@Composable
fun KasielAppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as KasielApp
    val prefs = app.container.prefs

    val themeMode by prefs.theme.collectAsStateWithLifecycle()
    val dark = when (themeMode) {
        com.kasiel.player.data.model.ThemeMode.Light -> false
        com.kasiel.player.data.model.ThemeMode.Dark -> true
        com.kasiel.player.data.model.ThemeMode.System -> isSystemInDarkTheme()
    }

    KasielTheme(darkTheme = dark) {
        MainScreen()
    }
}

@Composable
private fun MainScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as KasielApp
    val container = app.container
    val prefs = container.prefs

    val libraryVm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(app))
    val playbackVm: PlaybackViewModel = viewModel(factory = PlaybackViewModel.factory(app))
    val updateVm: UpdateViewModel = viewModel(factory = UpdateViewModel.factory(app))

    val library by libraryVm.uiState.collectAsStateWithLifecycle()
    val playback by playbackVm.state.collectAsStateWithLifecycle()
    val update by updateVm.state.collectAsStateWithLifecycle()
    val openUpdateFromNotification by UpdateUiBus.show.collectAsStateWithLifecycle()
    val visualizerMode by prefs.visualizerMode.collectAsStateWithLifecycle()
    val artDisplayMode by prefs.artDisplay.collectAsStateWithLifecycle()
    val autoCovers by prefs.autoCovers.collectAsStateWithLifecycle()
    val themeMode by prefs.theme.collectAsStateWithLifecycle()

    val colors = KasielTheme.colors
    var tab by rememberSaveable { mutableStateOf(AppTab.Library.name) }
    var detailPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var actionsKey by rememberSaveable { mutableStateOf<String?>(null) }
    var addToPlaylistKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showStyle by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var deleteKey by rememberSaveable { mutableStateOf<String?>(null) }
    var renameKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRename by remember { mutableStateOf<PendingRename?>(null) }
    var pendingDeleteCount by remember { mutableStateOf(0) }

    val currentTab = AppTab.entries.firstOrNull { it.name == tab } ?: AppTab.Library
    val currentTrack = libraryVm.trackByKey(playback.currentKey)
    val currentCover = currentTrack?.let {
        rememberCoverBitmap(container.coverRepository, it, library.coverUpdates)
    }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        libraryVm.onPermissionResult(hasAudioPermission(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsGranted = granted }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            libraryVm.onDeleted(pendingDeleteCount)
        }
        pendingDeleteCount = 0
    }

    val renameLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = pendingRename
        if (result.resultCode == Activity.RESULT_OK && pending != null) {
            libraryVm.renameTrack(pending.trackKey, pending.displayName)
        } else if (pending != null) {
            libraryVm.showMessage("Renomeação cancelada.")
        }
        pendingRename = null
    }

    fun requestRename(track: Track, newDisplayName: String) {
        if (container.mediaRenamer.usesSystemConsent) {
            val sender = container.mediaRenamer.createWriteRequest(track)
            if (sender != null) {
                pendingRename = PendingRename(track.key, newDisplayName)
                renameLauncher.launch(IntentSenderRequest.Builder(sender).build())
                return
            }
        }
        libraryVm.renameTrack(track.key, newDisplayName)
    }

    fun selectArtMode(mode: ArtDisplayMode) {
        prefs.setArtDisplay(mode)
        // Escolher uma visualização com FFT liga o visualizador se ele estava desligado.
        if (mode != ArtDisplayMode.Cover && visualizerMode == VisualizerMode.Off) {
            prefs.setVisualizerMode(VisualizerMode.Auto)
        }
    }

    fun playTracks(track: Track, queue: List<Track>) {
        if (canRequestNotifications(context)) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        playbackVm.playTrack(track, queue)
    }

    fun openPlaylist(id: Long) {
        libraryVm.selectPlaylist(id)
        detailPlaylistId = id
    }

    fun closePlaylist() {
        detailPlaylistId = null
        libraryVm.selectPlaylist(null)
    }

    fun requestDeletion(track: Track) {
        if (track.key == playback.currentKey) {
            playbackVm.clearQueue()
            showPlayer = false
        }
        if (container.mediaDeleter.usesSystemConsent) {
            val sender: IntentSender? = container.mediaDeleter.createDeleteRequest(listOf(track))
            if (sender != null) {
                pendingDeleteCount = 1
                deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
            } else {
                libraryVm.showMessage("O Android não abriu o pedido de exclusão.")
            }
        } else {
            libraryVm.deleteLegacy(listOf(track))
        }
    }

    LaunchedEffect(currentTrack?.key) {
        if (currentTrack != null) libraryVm.autoFetchCover(currentTrack)
    }

    LaunchedEffect(library.coverUpdates) {
        currentTrack?.let { playbackVm.updateArtwork(it) }
    }

    LaunchedEffect(openUpdateFromNotification) {
        if (openUpdateFromNotification) {
            updateVm.check(manual = true)
            updateVm.showSheet()
            UpdateUiBus.consume()
        }
    }

    LaunchedEffect(showPlayer, currentTrack) {
        if (showPlayer && currentTrack == null) showPlayer = false
    }

    BackHandler(enabled = showPlayer || detailPlaylistId != null || currentTab != AppTab.Library) {
        when {
            showPlayer -> showPlayer = false
            detailPlaylistId != null -> closePlaylist()
            else -> tab = AppTab.Library.name
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    AnimatedVisibility(
                        visible = currentTrack != null && !showPlayer,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        if (currentTrack != null) {
                            Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                MiniPlayer(
                                    track = currentTrack,
                                    cover = currentCover,
                                    isPlaying = playback.isPlaying,
                                    progress = if (playback.durationMs > 0) {
                                        playback.positionMs.toFloat() / playback.durationMs
                                    } else {
                                        0f
                                    },
                                    onOpen = { showPlayer = true },
                                    onTogglePlay = playbackVm::togglePlayPause,
                                    onNext = playbackVm::next,
                                )
                            }
                        }
                    }
                    KasielBottomBar(
                        selected = currentTab,
                        onSelect = {
                            if (detailPlaylistId != null) closePlaylist()
                            tab = it.name
                        },
                    )
                }
            },
        ) { padding ->
            when {
                detailPlaylistId != null -> PlaylistDetailScreen(
                    playlistId = detailPlaylistId!!,
                    state = library,
                    playback = playback,
                    coverRepo = container.coverRepository,
                    contentPadding = padding,
                    onBack = { closePlaylist() },
                    onPlayAll = { tracks ->
                        tracks.firstOrNull()?.let { first -> playTracks(first, tracks) }
                    },
                    onOpenTrack = { track, queue -> playTracks(track, queue) },
                    onTrackMore = { actionsKey = it.key },
                    onRename = { name -> libraryVm.renamePlaylist(detailPlaylistId!!, name) },
                    onDelete = {
                        val id = detailPlaylistId
                        closePlaylist()
                        if (id != null) libraryVm.deletePlaylist(id)
                    },
                )
                currentTab == AppTab.Library -> LibraryScreen(
                    state = library,
                    playback = playback,
                    coverRepo = container.coverRepository,
                    contentPadding = padding,
                    onOpenTrack = { track -> playTracks(track, library.tracks) },
                    onTrackMore = { actionsKey = it.key },
                    onQueryChange = libraryVm::setQuery,
                    onSort = libraryVm::setSortMode,
                    onFilterPlaylist = { libraryVm.selectPlaylist(it) },
                    onRefresh = libraryVm::refresh,
                    onRequestPermission = { permissionLauncher.launch(com.kasiel.player.util.audioPermissions) },
                    onOpenFolders = { tab = AppTab.Folders.name },
                    updateVersion = update.available?.version?.takeIf { !update.dismissed },
                    onUpdateClick = updateVm::showSheet,
                    onDismissUpdate = updateVm::dismiss,
                )
                currentTab == AppTab.Folders -> FoldersScreen(
                    state = library,
                    contentPadding = padding,
                    onToggleFolder = libraryVm::setFolderEnabled,
                    onSelectAll = libraryVm::selectAllFolders,
                    onSelectNone = libraryVm::selectNoFolders,
                    onRefresh = libraryVm::refresh,
                    onRequestPermission = { permissionLauncher.launch(com.kasiel.player.util.audioPermissions) },
                )
                currentTab == AppTab.Playlists -> PlaylistsScreen(
                    state = library,
                    coverRepo = container.coverRepository,
                    contentPadding = padding,
                    onOpenPlaylist = ::openPlaylist,
                    onCreatePlaylist = { showCreatePlaylist = true },
                )
                else -> SettingsScreen(
                    state = library,
                    themeMode = themeMode,
                    visualizerMode = visualizerMode,
                    autoCovers = autoCovers,
                    coverBytes = library.coverBytes,
                    coverTask = library.coverTask,
                    notificationsGranted = notificationsGranted,
                    updateState = update,
                    contentPadding = padding,
                    onThemeChange = prefs::setTheme,
                    onVisualizerClick = { showStyle = true },
                    onAutoCoversChange = prefs::setAutoCovers,
                    onRefresh = libraryVm::refresh,
                    onOpenFolders = { tab = AppTab.Folders.name },
                    onFetchMissingCovers = { libraryVm.fetchMissingCovers() },
                    onClearCovers = libraryVm::clearCovers,
                    onRequestPermission = { permissionLauncher.launch(com.kasiel.player.util.audioPermissions) },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onCheckUpdates = { updateVm.check(manual = true) },
                    onDownloadUpdate = updateVm::downloadAndInstall,
                    onOpenUpdateSheet = updateVm::showSheet,
                )
            }
        }

        AnimatedVisibility(
            visible = showPlayer && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            val track = currentTrack
            if (track != null) {
                NowPlayingScreen(
                    track = track,
                    playback = playback,
                    coverRepo = container.coverRepository,
                    coverUpdates = library.coverUpdates,
                    visualizerMode = visualizerMode,
                    artDisplayMode = artDisplayMode,
                    isFavorite = track.key in library.favoriteKeys,
                    onClose = { showPlayer = false },
                    onMore = { actionsKey = track.key },
                    onTogglePlay = playbackVm::togglePlayPause,
                    onNext = playbackVm::next,
                    onPrevious = playbackVm::previous,
                    onToggleRepeat = playbackVm::toggleRepeat,
                    onSeekFraction = playbackVm::seekToFraction,
                    onToggleFavorite = { libraryVm.toggleFavorite(track) },
                    onOpenQueue = { showQueue = true },
                    onOpenStyle = { showStyle = true },
                    onSaveToPlaylist = { addToPlaylistKey = track.key },
                    onArtModeChange = ::selectArtMode,
                )
            }
        }

        val message = library.message ?: library.error
        if (message != null) {
            KasielSnackbar(
                message = message,
                onDismiss = {
                    libraryVm.consumeMessage()
                    libraryVm.consumeError()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showPlayer) 104.dp else 152.dp)
                    .clickable {
                        libraryVm.consumeMessage()
                        libraryVm.consumeError()
                    },
            )
        }
    }

    // ------------------------------------------------------------- folhas modais

    val actionsTrack = libraryVm.trackByKey(actionsKey)
    if (actionsTrack != null) {
        TrackActionsSheet(
            track = actionsTrack,
            isFavorite = actionsTrack.key in library.favoriteKeys,
            onDismiss = { actionsKey = null },
            onPlayNext = {
                playbackVm.enqueueNext(actionsTrack)
                actionsKey = null
                libraryVm.showMessage("“${actionsTrack.displayTitle}” toca em seguida.")
            },
            onAddToQueue = {
                playbackVm.addToQueue(actionsTrack)
                actionsKey = null
                libraryVm.showMessage("Adicionada ao fim da fila.")
            },
            onAddToPlaylist = {
                actionsKey = null
                addToPlaylistKey = actionsTrack.key
            },
            onRename = {
                actionsKey = null
                renameKey = actionsTrack.key
            },
            onDownloadCover = {
                libraryVm.downloadCover(actionsTrack)
                actionsKey = null
            },
            onToggleFavorite = {
                libraryVm.toggleFavorite(actionsTrack)
                actionsKey = null
            },
            onDelete = {
                actionsKey = null
                deleteKey = actionsTrack.key
            },
            onRemoveFromPlaylist = detailPlaylistId?.let { id ->
                {
                    libraryVm.removeFromPlaylist(id, actionsTrack)
                    actionsKey = null
                }
            },
        )
    }

    val deleteTrack = libraryVm.trackByKey(deleteKey)
    if (deleteTrack != null) {
        ConfirmDeleteDialog(
            track = deleteTrack,
            onDismiss = { deleteKey = null },
            onConfirm = {
                deleteKey = null
                requestDeletion(deleteTrack)
            },
        )
    }

    val renameTrack = libraryVm.trackByKey(renameKey)
    if (renameTrack != null) {
        RenameTrackSheet(
            track = renameTrack,
            onDismiss = { renameKey = null },
            onRename = { newDisplayName ->
                renameKey = null
                requestRename(renameTrack, newDisplayName)
            },
        )
    }

    if (showQueue) {
        QueueSheet(
            playback = playback,
            trackLookup = { libraryVm.trackByKey(it) },
            coverRepo = container.coverRepository,
            coverVersion = library.coverUpdates,
            onDismiss = { showQueue = false },
            onJump = { index ->
                playbackVm.jumpTo(index)
                showQueue = false
            },
            onRemove = playbackVm::removeQueueItem,
            onClear = { playbackVm.clearQueue() },
            onToggleShuffle = playbackVm::toggleShuffle,
        )
    }

    if (showStyle) {
        StyleSheet(
            current = visualizerMode,
            artMode = artDisplayMode,
            onArtModeSelect = {
                selectArtMode(it)
                showStyle = false
            },
            onSelect = {
                prefs.setVisualizerMode(it)
                showStyle = false
            },
            onDismiss = { showStyle = false },
        )
    }

    if (update.showSheet) {
        UpdateSheet(
            state = update,
            onDismiss = updateVm::hideSheet,
            onDownload = updateVm::downloadAndInstall,
            onRetryInstall = updateVm::retryInstall,
            onOpenRelease = updateVm::openReleasePage,
            onDismissVersion = updateVm::dismiss,
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistSheet(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name ->
                val track = currentTrack
                libraryVm.createPlaylist(name, track)
            },
        )
    }

    val addTrack = libraryVm.trackByKey(addToPlaylistKey)
    if (addTrack != null) {
        var containing by remember(addTrack.key) { mutableStateOf<Set<Long>>(emptySet()) }
        LaunchedEffect(addTrack.key) {
            containing = libraryVm.playlistsContainingAsync(addTrack)
        }
        AddToPlaylistSheet(
            track = addTrack,
            playlists = library.playlists,
            containing = containing,
            onDismiss = { addToPlaylistKey = null },
            onToggle = { playlistId ->
                containing = if (playlistId in containing) {
                    containing - playlistId
                } else {
                    containing + playlistId
                }
                libraryVm.toggleTrackInPlaylist(playlistId, addTrack)
            },
            onCreatePlaylist = { name ->
                libraryVm.createPlaylist(name, addTrack)
                addToPlaylistKey = null
            },
        )
    }
}

private data class PendingRename(val trackKey: String, val displayName: String)

