package com.kasiel.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.Playlist
import com.kasiel.player.data.model.SortMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.playback.PlaybackState
import com.kasiel.player.ui.LibraryUiState
import com.kasiel.player.ui.LibraryViewModel
import com.kasiel.player.ui.components.EmptyState
import com.kasiel.player.ui.components.FilterPill
import com.kasiel.player.ui.components.KasielIconButton
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.TrackRow
import com.kasiel.player.ui.components.UpdateBanner
import com.kasiel.player.ui.components.rememberCoverBitmap
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    playback: PlaybackState,
    coverRepo: CoverRepository,
    contentPadding: PaddingValues,
    onOpenTrack: (Track) -> Unit,
    onTrackMore: (Track) -> Unit,
    onQueryChange: (String) -> Unit,
    onSort: (SortMode) -> Unit,
    onFilterPlaylist: (Long?) -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenFolders: () -> Unit,
    updateVersion: String?,
    onUpdateClick: () -> Unit,
    onDismissUpdate: () -> Unit,
) {
    val colors = KasielTheme.colors
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }

    val favorites = Playlist(
        id = LibraryViewModel.FAVORITES_ID,
        name = LibraryViewModel.FAVORITES_NAME,
        trackCount = state.favoriteKeys.size,
        createdAt = 0,
        isFavorites = true,
    )
    val chips = buildList {
        add(favorites)
        addAll(state.playlists)
    }
    val albumCount = remember(state.tracks) {
        state.tracks.distinctBy { "${it.volume}:${it.albumId}" }.size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = KasielDimens.screenPadding, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.activePlaylistName ?: "Música",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (state.activePlaylistId != null) {
                        "$albumCount álbuns · ${state.tracks.size} faixas na playlist"
                    } else {
                        "${state.tracks.size} faixas · $albumCount álbuns"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            KasielIconButton(
                KasielIcons.Refresh,
                "Atualizar biblioteca",
                onRefresh,
                size = 36.dp,
                background = colors.surfaceMuted,
                tint = colors.textSecondary,
            )
            Spacer(Modifier.width(4.dp))
            KasielIconButton(
                KasielIcons.Search,
                "Buscar",
                { searchOpen = !searchOpen },
                size = 36.dp,
                background = if (searchOpen) colors.accent else colors.surfaceMuted,
                tint = if (searchOpen) colors.onAccent else colors.textSecondary,
            )
            Spacer(Modifier.width(4.dp))
            Box {
                KasielIconButton(
                    KasielIcons.Sort,
                    "Ordenar",
                    { sortMenu = true },
                    size = 36.dp,
                    background = colors.surfaceMuted,
                    tint = colors.textSecondary,
                )
                DropdownMenu(
                    expanded = sortMenu,
                    onDismissRequest = { sortMenu = false },
                    containerColor = colors.surface,
                ) {
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    mode.label,
                                    color = if (mode == state.sortMode) colors.accent else colors.textPrimary,
                                )
                            },
                            trailingIcon = {
                                if (mode == state.sortMode) {
                                    Icon(KasielIcons.Check, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                }
                            },
                            onClick = {
                                onSort(mode)
                                sortMenu = false
                            },
                        )
                    }
                }
            }
        }

        if (searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KasielDimens.screenPadding, vertical = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceMuted)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KasielIcons.Search, null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (state.query.isEmpty()) {
                                Text(
                                    "Buscar músicas, artistas, álbuns...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textTertiary,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (state.query.isNotEmpty()) {
                    KasielIconButton(
                        KasielIcons.Close,
                        "Limpar busca",
                        { onQueryChange("") },
                        size = 26.dp,
                        tint = colors.textSecondary,
                    )
                }
            }
        }

        val hasChips = chips.isNotEmpty()
        if (hasChips) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = KasielDimens.screenPadding),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            ) {
                item {
                    FilterPill(
                        text = "Todos",
                        selected = state.activePlaylistId == null,
                        onClick = { onFilterPlaylist(null) },
                    )
                }
                items(chips, key = { it.id }) { playlist ->
                    FilterPill(
                        text = playlist.name,
                        selected = state.activePlaylistId == playlist.id,
                        leading = if (playlist.isFavorites) KasielIcons.Heart else null,
                        onClick = {
                            onFilterPlaylist(if (state.activePlaylistId == playlist.id) null else playlist.id)
                        },
                    )
                }
            }
        }

        if (updateVersion != null) {
            UpdateBanner(
                version = updateVersion,
                onOpen = onUpdateClick,
                onDismiss = onDismissUpdate,
                modifier = Modifier.padding(horizontal = KasielDimens.screenPadding, vertical = 6.dp),
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !state.permissionGranted -> EmptyState(
                    icon = KasielIcons.MusicNote,
                    title = "Acesso às músicas",
                    body = "O Kasiel Player lê o áudio de todo o aparelho para montar sua biblioteca. " +
                        "Nada sai do celular.",
                    actionLabel = "Permitir acesso",
                    onAction = onRequestPermission,
                )
                state.loading && state.tracks.isEmpty() -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 3.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Lendo o armazenamento...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                state.tracks.isEmpty() && state.isFiltering -> EmptyState(
                    icon = KasielIcons.Search,
                    title = "Nada encontrado",
                    body = "Não há faixas com “${state.query}” nesta seleção.",
                    actionLabel = "Limpar filtros",
                    onAction = {
                        onQueryChange("")
                        onFilterPlaylist(null)
                    },
                )
                state.tracks.isEmpty() -> EmptyState(
                    icon = KasielIcons.MusicNote,
                    title = "Nenhuma música ainda",
                    body = "Se você acabou de copiar arquivos, o Android pode levar alguns segundos " +
                        "para indexá-los. Verifique também as pastas de música.",
                    actionLabel = "Atualizar biblioteca",
                    onAction = onRefresh,
                    secondaryLabel = "Escolher pastas",
                    onSecondary = onOpenFolders,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(
                        start = KasielDimens.screenPadding,
                        end = KasielDimens.screenPadding,
                        top = 6.dp,
                        bottom = 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    itemsIndexed(state.tracks, key = { _, track -> track.key }) { _, track ->
                        val cover = rememberCoverBitmap(coverRepo, track, state.coverUpdates)
                        TrackRow(
                            track = track,
                            cover = cover,
                            isCurrent = playback.currentKey == track.key,
                            isPlaying = playback.isPlaying && playback.currentKey == track.key,
                            onClick = { onOpenTrack(track) },
                            onMore = { onTrackMore(track) },
                        )
                    }
                    item { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
    }
}
