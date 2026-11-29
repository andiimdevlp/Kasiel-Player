package com.kasiel.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.ArtDisplayMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.model.VisualizerMode
import com.kasiel.player.playback.PlaybackState
import com.kasiel.player.ui.components.KasielIconButton
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.KasielSlider
import com.kasiel.player.ui.components.VisualizerStage
import com.kasiel.player.ui.components.rememberCoverBitmap
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.formatDuration
import kotlin.math.min

@Composable
fun NowPlayingScreen(
    track: Track,
    playback: PlaybackState,
    coverRepo: CoverRepository,
    coverUpdates: Long,
    visualizerMode: VisualizerMode,
    artDisplayMode: ArtDisplayMode,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onMore: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenStyle: () -> Unit,
    onSaveToPlaylist: () -> Unit,
    onArtModeChange: (ArtDisplayMode) -> Unit,
) {
    val colors = KasielTheme.colors
    val cover = rememberCoverBitmap(coverRepo, track, coverUpdates)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val duration = playback.durationMs
    val positionFraction = if (duration > 0) {
        (playback.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shownFraction = if (dragging) dragFraction else positionFraction
    val shownPosition = if (dragging) (dragFraction * duration).toLong() else playback.positionMs

    Box(Modifier.fillMaxSize().background(colors.background)) {
        // brilho suave no topo, na cor da marca
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.accent.copy(alpha = if (colors.isDark) 0.07f else 0.05f), Color.Transparent),
                    ),
                ),
        )

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KasielIconButton(
                    KasielIcons.ChevronDown,
                    "Fechar player",
                    onClose,
                    tint = colors.textPrimary,
                )
                Text(
                    "Tocando agora",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                KasielIconButton(
                    KasielIcons.MoreVertical,
                    "Mais opções",
                    onMore,
                    tint = colors.textPrimary,
                )
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                BoxWithConstraints {
                    val side = minOf(maxWidth, maxHeight)
                    VisualizerStage(
                        track = track,
                        cover = cover,
                        isPlaying = playback.isPlaying,
                        progress = positionFraction,
                        mode = visualizerMode,
                        displayMode = artDisplayMode,
                        onCycleMode = { onArtModeChange(nextArtMode(artDisplayMode)) },
                        modifier = Modifier.size(side),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            ArtModeSelector(current = artDisplayMode, onSelect = onArtModeChange)
            Spacer(Modifier.height(6.dp))

            Text(
                text = when {
                    visualizerMode == VisualizerMode.Off -> "Visualizador desligado"
                    artDisplayMode == ArtDisplayMode.Cover -> "Capa do álbum"
                    artDisplayMode == ArtDisplayMode.Visualizer -> "Visualizador · FFT do áudio ao vivo"
                    else -> "Capa + visualizador · FFT ao redor da capa"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        track.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        buildString {
                            append(track.displayArtist)
                            if (track.displayAlbum.isNotBlank()) {
                                append(" · ")
                                append(track.displayAlbum)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                KasielIconButton(
                    icon = if (isFavorite) KasielIcons.Heart else KasielIcons.HeartOutline,
                    contentDescription = if (isFavorite) "Remover das favoritas" else "Adicionar às favoritas",
                    onClick = onToggleFavorite,
                    tint = if (isFavorite) colors.accent else colors.textSecondary,
                    size = 42.dp,
                )
            }

            Spacer(Modifier.height(10.dp))
            KasielSlider(
                value = shownFraction,
                onValueChange = {
                    dragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    onSeekFraction(dragFraction)
                    dragging = false
                },
                enabled = duration > 0,
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatDuration(shownPosition),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatDuration(duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                KasielIconButton(
                    KasielIcons.Queue,
                    "Fila",
                    onOpenQueue,
                    size = 40.dp,
                    tint = colors.textSecondary,
                )
                KasielIconButton(
                    KasielIcons.SkipPrevious,
                    "Faixa anterior",
                    onPrevious,
                    size = 46.dp,
                    tint = colors.textPrimary,
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    if (playback.buffering) {
                        CircularProgressIndicator(
                            color = colors.onAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp),
                        )
                    } else {
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = Color.Transparent,
                            contentColor = colors.onAccent,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (playback.isPlaying) KasielIcons.Pause else KasielIcons.Play,
                                    contentDescription = if (playback.isPlaying) "Pausar" else "Tocar",
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(27.dp),
                                )
                            }
                        }
                    }
                }
                KasielIconButton(
                    KasielIcons.SkipNext,
                    "Próxima faixa",
                    onNext,
                    size = 46.dp,
                    tint = colors.textPrimary,
                )
                KasielIconButton(
                    if (playback.repeatOne) KasielIcons.RepeatOne else KasielIcons.Repeat,
                    when {
                        playback.repeatOne -> "Repetir esta faixa"
                        playback.repeatAll -> "Repetir fila"
                        else -> "Repetir desligado"
                    },
                    onClick = onToggleRepeat,
                    size = 40.dp,
                    tint = if (playback.repeatMode != 0) colors.accent else colors.textSecondary,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerPill("Fila", KasielIcons.Queue, onOpenQueue, Modifier.weight(1f))
                PlayerPill("Estilo", KasielIcons.Equalizer, onOpenStyle, Modifier.weight(1f))
                PlayerPill(
                    "Salvar",
                    KasielIcons.Plus,
                    onSaveToPlaylist,
                    Modifier.weight(1f),
                    highlighted = true,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ArtModeSelector(
    current: ArtDisplayMode,
    onSelect: (ArtDisplayMode) -> Unit,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(colors.surfaceMuted)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        ArtDisplayMode.entries.forEach { mode ->
            val selected = mode == current
            Surface(
                onClick = { onSelect(mode) },
                shape = RoundedCornerShape(50),
                color = if (selected) colors.accentSoft else Color.Transparent,
                contentColor = if (selected) colors.accent else colors.textSecondary,
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = when (mode) {
                            ArtDisplayMode.Cover -> KasielIcons.MusicNote
                            ArtDisplayMode.Visualizer -> KasielIcons.Equalizer
                            ArtDisplayMode.CoverWithVisualizer -> KasielIcons.Layers
                        },
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun nextArtMode(mode: ArtDisplayMode): ArtDisplayMode = when (mode) {
    ArtDisplayMode.Cover -> ArtDisplayMode.Visualizer
    ArtDisplayMode.Visualizer -> ArtDisplayMode.CoverWithVisualizer
    ArtDisplayMode.CoverWithVisualizer -> ArtDisplayMode.Cover
}

@Composable
private fun PlayerPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (highlighted) colors.accentSoft else colors.surfaceMuted,
        contentColor = if (highlighted) colors.accent else colors.textPrimary,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = if (highlighted) colors.accent else colors.textSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
