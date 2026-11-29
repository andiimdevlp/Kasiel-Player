package com.kasiel.player.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.data.model.Track
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.fingerprintFor
import com.kasiel.player.util.formatDuration

enum class AppTab(val label: String, val icon: ImageVector) {
    Library("Música", KasielIcons.MusicNote),
    Folders("Pastas", KasielIcons.Folder),
    Playlists("Playlists", KasielIcons.Playlist),
    Settings("Ajustes", KasielIcons.Settings),
}

@Composable
fun TrackRow(
    track: Track,
    cover: Bitmap?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    showTag: Boolean = true,
) {
    val colors = KasielTheme.colors
    val fingerprint = androidx.compose.runtime.remember(track.key) {
        fingerprintFor(track.key, track.title)
    }
    val tag = when (fingerprint.style) {
        0 -> Triple("GRAVES", colors.accent, colors.accentSoft)
        1 -> Triple("AGUDOS", colors.treble, colors.trebleSoft)
        else -> Triple("MIX", colors.textSecondary, colors.surfaceMuted)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent && isPlaying) colors.surfaceHigh else colors.surface,
        border = BorderStroke(
            1.dp,
            if (isCurrent) colors.accent.copy(alpha = 0.35f) else colors.border.copy(alpha = 0.65f),
        ),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArt(track, cover, size = 48.dp, corner = 10.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent && isPlaying) {
                        Icon(
                            KasielIcons.Equalizer,
                            contentDescription = "Tocando",
                            tint = colors.accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = track.displayTitle,
                        style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                        color = if (isCurrent) colors.accent else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${track.displayArtist} · ${formatDuration(track.durationMs)}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (showTag && cover == null) {
                        Spacer(Modifier.width(6.dp))
                        TagPill(tag.first, tag.second, tag.third)
                    }
                }
            }
            KasielIconButton(
                icon = KasielIcons.MoreVertical,
                contentDescription = "Mais opções de ${track.displayTitle}",
                onClick = onMore,
                size = 36.dp,
                tint = colors.textTertiary,
            )
        }
    }
}

@Composable
fun MiniPlayer(
    track: Track,
    cover: Bitmap?,
    isPlaying: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 6.dp,
        onClick = onOpen,
    ) {
        Column {
            Row(
                modifier = Modifier.height(60.dp).padding(start = 8.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArt(track, cover, size = 42.dp, corner = 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        track.displayTitle,
                        style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        track.displayArtist,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                KasielIconButton(
                    icon = if (isPlaying) KasielIcons.Pause else KasielIcons.Play,
                    contentDescription = if (isPlaying) "Pausar" else "Tocar",
                    onClick = onTogglePlay,
                    size = 40.dp,
                    tint = colors.textPrimary,
                )
                KasielIconButton(
                    icon = KasielIcons.SkipNext,
                    contentDescription = "Próxima",
                    onClick = onNext,
                    size = 36.dp,
                    tint = colors.textSecondary,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(colors.trackLine),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(colors.accent),
                )
            }
        }
    }
}

@Composable
fun KasielBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) colors.accentSoft else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = null,
                            tint = if (active) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        tab.label,
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) colors.accent else colors.textSecondary,
                    )
                }
            }
        }
    }
}
