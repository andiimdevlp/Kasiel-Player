package com.kasiel.player.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.Playlist
import com.kasiel.player.ui.LibraryUiState
import com.kasiel.player.ui.LibraryViewModel
import com.kasiel.player.ui.components.EmptyState
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.PlaylistMosaic
import com.kasiel.player.ui.components.PrimaryButton
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.formatCount
import com.kasiel.player.util.formatTotalDuration

@Composable
fun PlaylistsScreen(
    state: LibraryUiState,
    coverRepo: CoverRepository,
    contentPadding: PaddingValues,
    onOpenPlaylist: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
) {
    val colors = KasielTheme.colors
    val favorites = Playlist(
        id = LibraryViewModel.FAVORITES_ID,
        name = LibraryViewModel.FAVORITES_NAME,
        trackCount = state.favoriteKeys.size,
        createdAt = 0,
        isFavorites = true,
    )
    val all = listOf(favorites) + state.playlists

    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = KasielDimens.screenPadding, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Playlists", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    if (state.playlists.isEmpty()) {
                        "Adicione a faixa atual sem sair da reprodução"
                    } else {
                        "${state.playlists.size} playlists · ${state.favoriteKeys.size} favoritas"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            PrimaryButton("Nova", onCreatePlaylist, icon = KasielIcons.Plus)
        }

        if (state.playlists.isEmpty() && state.favoriteKeys.isEmpty()) {
            EmptyState(
                icon = KasielIcons.Playlist,
                title = "Crie sua primeira playlist",
                body = "Toque em Salvar, no player, para criar uma playlist com a música que está tocando — " +
                    "sem parar o som e sem duplicar arquivo.",
                actionLabel = "Criar playlist",
                onAction = onCreatePlaylist,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = KasielDimens.screenPadding,
                    end = KasielDimens.screenPadding,
                    top = 12.dp,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(all, key = { it.id }) { playlist ->
                    PlaylistRow(
                        playlist = playlist,
                        durationMs = state.playlistDurations[playlist.id] ?: 0,
                        previews = state.playlistPreviews[playlist.id].orEmpty(),
                        coverRepo = coverRepo,
                        coverVersion = state.coverUpdates,
                        onClick = { onOpenPlaylist(playlist.id) },
                    )
                }
                item {
                    Text(
                        "As playlists guardam referências às faixas. Nenhum arquivo de áudio é copiado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    durationMs: Long,
    previews: List<com.kasiel.player.data.model.Track>,
    coverRepo: CoverRepository,
    coverVersion: Long,
    onClick: () -> Unit,
) {
    val colors = KasielTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f)),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                PlaylistMosaic(
                    tracks = previews,
                    coverRepo = coverRepo,
                    coverVersion = coverVersion,
                    size = 64.dp,
                )
                if (playlist.isFavorites) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KasielIcons.Heart,
                            null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    buildString {
                        append(formatCount(playlist.trackCount, "faixa", "faixas"))
                        if (durationMs > 0) {
                            append(" · ")
                            append(formatTotalDuration(durationMs))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(
                KasielIcons.ChevronRight,
                null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
