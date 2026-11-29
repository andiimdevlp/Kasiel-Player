package com.kasiel.player.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.Track
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.ui.theme.WaveStyle
import com.kasiel.player.ui.theme.waveColors
import kotlinx.coroutines.delay

@Composable
fun KasielIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    background: Color = Color.Transparent,
    tint: Color = KasielTheme.colors.textPrimary,
    border: Color? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .then(
                if (border != null) Modifier.border(BorderStroke(1.dp, border), CircleShape)
                else Modifier,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accent else colors.surface,
        contentColor = if (selected) colors.onAccent else colors.textPrimary,
        border = if (selected) null else BorderStroke(1.dp, colors.border),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leading != null) {
                Icon(leading, contentDescription = null, modifier = Modifier.size(13.dp))
            }
            Text(
                text = text,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun TagPill(text: String, fg: Color, bg: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
        )
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            color = KasielTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun KasielCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(KasielDimens.cardRadius),
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.7f)),
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textTertiary,
                uncheckedTrackColor = colors.surfaceMuted,
                uncheckedBorderColor = colors.border,
            ),
        )
    }
}

@Composable
fun SettingsClickRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(KasielIcons.ChevronRight, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceMuted)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { onSelect(option) },
                color = if (active) colors.accent else Color.Transparent,
                contentColor = if (active) colors.onAccent else colors.textSecondary,
                shape = RoundedCornerShape(11.dp),
            ) {
                Box(
                    Modifier.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val colors = KasielTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            PrimaryButton(actionLabel, onAction)
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                secondaryLabel,
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSecondary)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (enabled) colors.accent else colors.surfaceMuted,
        contentColor = if (enabled) colors.onAccent else colors.textTertiary,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, modifier = Modifier.size(16.dp))
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = colors.surfaceMuted,
        contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, colors.border),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, modifier = Modifier.size(16.dp))
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
        }
    }
}

/** Toast interno do app — aparece acima do mini player. */
@Composable
fun KasielSnackbar(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(message) {
        delay(3600)
        onDismiss()
    }
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (colors.isDark) Color(0xFF2E3540) else Color(0xFF1E232B),
        contentColor = Color.White,
        shadowElevation = 8.dp,
    ) {
        Text(
            text = message,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
fun KasielClickableValue(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        Spacer(Modifier.width(4.dp))
        Icon(KasielIcons.ChevronRight, null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
    }
}

/** Miniatura gráfica da marca, usada em "Sobre" — sem depender de bitmap. */
@Composable
fun MiniWavePlaceholder(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        drawRect(
            brush = Brush.linearGradient(waveColors(WaveStyle.Mix)),
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        val heights = listOf(0.12f, 0.24f, 0.36f, 0.46f, 0.36f, 0.24f, 0.12f)
        val colors = listOf(
            Color(0xFF5CB3FF),
            Color(0xFF5CB3FF),
            Color(0xFFFFB574),
            Color(0xFFFC941C),
            Color(0xFFFFB574),
            Color(0xFF5CB3FF),
            Color(0xFF5CB3FF),
        )
        val barWidth = size.width * 0.07f
        heights.forEachIndexed { index, fraction ->
            val x = cx + (index - 3) * size.width * 0.105f
            val barHeight = size.height * fraction
            drawRoundRect(
                color = colors[index],
                topLeft = Offset(x - barWidth / 2f, cy - barHeight / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f),
            )
        }
    }
}

/**
 * Mosaico de capas de uma playlist. Sem capas, usa a impressão digital das faixas.
 */
@Composable
fun PlaylistMosaic(
    tracks: List<Track>,
    coverRepo: CoverRepository,
    coverVersion: Long,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    val cell = (size - 3.dp) / 2
    val previews = tracks.take(4)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    waveColors(WaveStyle.Mix),
                ),
            ),
    ) {
        if (previews.isEmpty()) {
            Icon(
                KasielIcons.Playlist,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.align(Alignment.Center).size(size * 0.36f),
            )
        } else if (previews.size == 1) {
            val only = previews.first()
            val bitmap: Bitmap? = rememberCoverBitmap(coverRepo, only, coverVersion)
            TrackArt(
                track = only,
                bitmap = bitmap,
                size = size,
                corner = 14.dp,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Column(Modifier.padding(1.5.dp)) {
                Row {
                    MosaicCell(previews.getOrNull(0), coverRepo, coverVersion, cell, Modifier.weight(1f))
                    Spacer(Modifier.width(3.dp))
                    MosaicCell(previews.getOrNull(1), coverRepo, coverVersion, cell, Modifier.weight(1f))
                }
                Spacer(Modifier.height(3.dp))
                Row {
                    MosaicCell(previews.getOrNull(2), coverRepo, coverVersion, cell, Modifier.weight(1f))
                    Spacer(Modifier.width(3.dp))
                    MosaicCell(previews.getOrNull(3), coverRepo, coverVersion, cell, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MosaicCell(
    track: Track?,
    coverRepo: CoverRepository,
    coverVersion: Long,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    if (track == null) {
        Box(modifier.height(size).background(Color.White.copy(alpha = 0.05f)))
    } else {
        val bitmap: Bitmap? = rememberCoverBitmap(coverRepo, track, coverVersion)
        TrackArt(
            track = track,
            bitmap = bitmap,
            size = size,
            corner = 3.dp,
            modifier = modifier,
        )
    }
}
