package com.kasiel.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.Playlist
import com.kasiel.player.data.model.Track
import com.kasiel.player.playback.PlaybackState
import com.kasiel.player.ui.LibraryUiState
import com.kasiel.player.ui.LibraryViewModel
import com.kasiel.player.ui.components.EmptyState
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.PlaylistMosaic
import com.kasiel.player.ui.components.PrimaryButton
import com.kasiel.player.ui.components.SecondaryButton
import com.kasiel.player.ui.components.TrackRow
import com.kasiel.player.ui.components.rememberCoverBitmap
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.formatCount
import com.kasiel.player.util.formatTotalDuration

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    state: LibraryUiState,
    playback: PlaybackState,
    coverRepo: CoverRepository,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onOpenTrack: (Track, List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = KasielTheme.colors
    val isFavorites = playlistId == LibraryViewModel.FAVORITES_ID
    val playlist: Playlist = if (isFavorites) {
        Playlist(
            id = LibraryViewModel.FAVORITES_ID,
            name = LibraryViewModel.FAVORITES_NAME,
            trackCount = state.favoriteKeys.size,
            createdAt = 0,
            isFavorites = true,
        )
    } else {
        state.playlists.firstOrNull { it.id == playlistId }
            ?: Playlist(playlistId, state.activePlaylistName ?: "Playlist", 0, 0)
    }
    val tracks = if (state.activePlaylistId == playlistId) state.tracks else emptyList()
    val duration = state.playlistDurations[playlistId] ?: tracks.sumOf { it.durationMs }
    val previews = state.playlistPreviews[playlistId] ?: tracks.take(4)

    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(playlist.name) }

    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.kasiel.player.ui.components.KasielIconButton(
                KasielIcons.ChevronLeft,
                "Voltar",
                onBack,
                tint = colors.textPrimary,
            )
            Text(
                playlist.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!isFavorites) {
                Box {
                    com.kasiel.player.ui.components.KasielIconButton(
                        KasielIcons.MoreVertical,
                        "Opções da playlist",
                        { menu = true },
                        tint = colors.textSecondary,
                    )
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        containerColor = colors.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Renomear", color = colors.textPrimary) },
                            onClick = {
                                renameText = playlist.name
                                renaming = true
                                menu = false
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Excluir playlist", color = colors.danger) },
                            onClick = {
                                deleting = true
                                menu = false
                            },
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = KasielDimens.screenPadding,
                end = KasielDimens.screenPadding,
                top = 12.dp,
                bottom = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlaylistMosaic(
                        tracks = previews,
                        coverRepo = coverRepo,
                        coverVersion = state.coverUpdates,
                        size = 92.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            buildString {
                                append(formatCount(playlist.trackCount, "faixa", "faixas"))
                                if (duration > 0) {
                                    append(" · ")
                                    append(formatTotalDuration(duration))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton(
                            label = "Tocar",
                            onClick = { onPlayAll(tracks) },
                            enabled = tracks.isNotEmpty(),
                            icon = KasielIcons.Play,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            if (tracks.isEmpty()) {
                item {
                    EmptyState(
                        icon = KasielIcons.Playlist,
                        title = "Playlist vazia",
                        body = if (isFavorites) {
                            "Toque no coração de uma faixa, no player ou na lista, para favoritá-la."
                        } else {
                            "Com uma música tocando, use Salvar no player e escolha esta playlist. " +
                                "Só a referência é guardada — o arquivo continua único."
                        },
                        actionLabel = "Voltar",
                        onAction = onBack,
                    )
                }
            } else {
                itemsIndexed(tracks, key = { _, track -> track.key }) { _, track ->
                    val cover = rememberCoverBitmap(coverRepo, track, state.coverUpdates)
                    TrackRow(
                        track = track,
                        cover = cover,
                        isCurrent = playback.currentKey == track.key,
                        isPlaying = playback.isPlaying && playback.currentKey == track.key,
                        onClick = { onOpenTrack(track, tracks) },
                        onMore = { onTrackMore(track) },
                    )
                }
            }
        }
    }

    if (renaming) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Renomear playlist") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) onRename(renameText.trim())
                        renaming = false
                    },
                ) { Text("Salvar", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            },
        )
    }

    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Excluir playlist?") },
            text = {
                Text(
                    "A playlist “${playlist.name}” será removida. As músicas continuam no aparelho.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        onDelete()
                    },
                ) { Text("Excluir", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            },
        )
    }
}
