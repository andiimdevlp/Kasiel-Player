package com.kasiel.player.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.ArtDisplayMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.model.VisualizerMode
import com.kasiel.player.playback.VisualizerBus
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.ui.theme.WaveStyle
import com.kasiel.player.ui.theme.waveAccent
import com.kasiel.player.ui.theme.waveColors
import com.kasiel.player.util.fingerprintFor
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.isActive

/** Carrega uma capa do cache (memória/disco) sem bloquear a composição. */
@Composable
fun rememberCoverBitmap(
    repo: CoverRepository,
    track: Track,
    version: Long,
): Bitmap? {
    val bitmap by produceState<Bitmap?>(initialValue = null, track.key, version) {
        value = repo.loadCached(track)
    }
    return bitmap
}

fun waveStyleFor(style: Int): WaveStyle = when (style) {
    0 -> WaveStyle.Bass
    1 -> WaveStyle.Treble
    else -> WaveStyle.Mix
}

/** Miniatura "impressão digital" da faixa, usada quando não há capa. */
@Composable
fun MiniWave(
    track: Track,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val fingerprint = remember(track.key) { fingerprintFor(track.key, track.title) }
    val style = waveStyleFor(fingerprint.style)
    val colors = waveColors(style)
    val accent = waveAccent(style)
    val blue = Color(0xFF5CB3FF)
    val amber = Color(0xFFFFB574)

    androidx.compose.foundation.Canvas(
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.21f)),
    ) {
        drawRect(
            brush = Brush.radialGradient(
                colors = colors,
                center = Offset(this.size.width * 0.5f, this.size.height * 0.92f),
                radius = this.size.width * 1.05f,
            ),
        )
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val inner = this.size.width * 0.10f
        val maxLength = this.size.width * 0.355f
        val barWidth = this.size.width * 0.06f
        val barColors = listOf(blue, amber, accent, accent, accent, accent, amber, blue)
        repeat(8) { index ->
            val angle = -90f + index * 45f
            val barLength = inner + fingerprint.bars[index] * maxLength
            rotate(angle, Offset(cx, cy)) {
                drawRoundRect(
                    color = barColors[index],
                    topLeft = Offset(cx - barWidth / 2f, cy - barLength),
                    size = Size(barWidth, barLength - inner + 1f),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
        drawCircle(color = colors.last().copy(alpha = 0.95f), radius = inner * 0.60f, center = Offset(cx, cy))
    }
}

@Composable
fun TrackArt(
    track: Track,
    bitmap: Bitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    corner: Dp = 10.dp,
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(RoundedCornerShape(corner)),
        )
    } else {
        MiniWave(track, modifier, size)
    }
}

/**
 * Palco do "Tocando agora": capa ou visualizador FFT ao vivo (sem pedir microfone).
 * O centro mostra a capa em miniatura e o progresso da faixa.
 */
@Composable
fun VisualizerStage(
    track: Track,
    cover: Bitmap?,
    isPlaying: Boolean,
    progress: Float,
    mode: VisualizerMode,
    displayMode: ArtDisplayMode,
    onCycleMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    val fingerprint = remember(track.key) { fingerprintFor(track.key, track.title) }
    val autoStyle = waveStyleFor(fingerprint.style)
    val activeStyle = when (mode) {
        VisualizerMode.Bass -> WaveStyle.Bass
        VisualizerMode.Treble -> WaveStyle.Treble
        VisualizerMode.Mix -> WaveStyle.Mix
        VisualizerMode.Auto -> autoStyle
        VisualizerMode.Off -> autoStyle
    }
    val wave = waveColors(activeStyle)
    val accent = waveAccent(activeStyle)
    val visualizerOff = mode == VisualizerMode.Off
    val coverOnly = displayMode == ArtDisplayMode.Cover || visualizerOff
    val coverVisible = coverOnly && cover != null
    val showCenterCover = !coverOnly && displayMode == ArtDisplayMode.CoverWithVisualizer
    val badge = when {
        coverOnly && cover != null -> "CAPA"
        coverOnly -> "CAPA INDISPONÍVEL"
        displayMode == ArtDisplayMode.CoverWithVisualizer -> "CAPA + VISUALIZADOR"
        else -> "VISUALIZADOR"
    }

    var bands by remember { mutableStateOf(FloatArray(32)) }
    androidx.compose.runtime.LaunchedEffect(track.key, mode, isPlaying) {
        var smoothed = FloatArray(32)
        var lastFrame = 0L
        while (isActive) {
            withFrameNanos { now ->
                val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastFrame = now
                val raw = if (isPlaying && mode != VisualizerMode.Off) liveBands(mode, fingerprint.bars) else FloatArray(32)
                val attack = (dt * 90f).coerceIn(0f, 1f)
                val release = (dt * 35f).coerceIn(0f, 1f)
                for (i in 0 until 32) {
                    val target = raw[i]
                    val value = smoothed[i]
                    smoothed[i] = if (target > value) {
                        value + (target - value) * attack
                    } else {
                        value + (target - value) * release
                    }
                }
                bands = smoothed.copyOf()
            }
        }
    }

    val pulse = bands.take(8).maxOrNull()?.coerceIn(0f, 1f) ?: 0f
    val animatedProgress = animateFloatAsState(progress.coerceIn(0f, 1f), label = "progress").value
    val discSize = 78.dp

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCycleMode),
    ) {
        if (coverVisible) {
            Image(
                bitmap = cover!!.asImageBitmap(),
                contentDescription = "Capa de ${track.displayAlbum}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.45f),
                        ),
                    ),
            )
        } else {
            androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = wave,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f),
                    ),
                )
                // brilho quente na base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.88f),
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width / 2f, size.height * 0.88f),
                )

                val cx = size.width / 2f
                val cy = size.height / 2f
                val ringBase = size.width * 0.285f
                // anéis que pulsam com os graves
                repeat(3) { ring ->
                    val radius = ringBase + ring * size.width * 0.065f + pulse * size.width * 0.012f
                    drawCircle(
                        color = accent.copy(alpha = 0.32f - ring * 0.07f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.6f - ring * 0.3f).dp.toPx()),
                    )
                }

                val barCount = 32
                val barWidth = 4.dp.toPx()
                val innerRadius = size.width * 0.20f
                val baseLength = 5.dp.toPx()
                val maxLength = size.width * 0.235f
                val spectrum = applyMode(bands, mode, fingerprint.bars)
                repeat(barCount) { index ->
                    val angle = -90f + index * (360f / barCount)
                    val distance = angularDistanceFromBottom(angle)
                    val spectrumIndex = (distance / 180f * (barCount - 1)).roundToInt().coerceIn(0, barCount - 1)
                    val energy = spectrum[spectrumIndex].coerceIn(0f, 1f)
                    val length = baseLength + energy * maxLength
                    val color = barColor(distance, accent)
                    rotate(angle, Offset(cx, cy)) {
                        drawRoundRect(
                            color = color.copy(alpha = 0.55f + energy * 0.45f),
                            topLeft = Offset(cx - barWidth / 2f, cy - innerRadius - length),
                            size = Size(barWidth, length),
                            cornerRadius = CornerRadius(barWidth / 2f),
                        )
                    }
                }
            }
        }

        // anel de progresso + disco central
        if (!coverVisible) {
            androidx.compose.foundation.Canvas(
                Modifier
                    .align(Alignment.Center)
                    .size(discSize + 16.dp),
            ) {
                val stroke = 3.dp.toPx()
                val radius = (size.minDimension - stroke) / 2f
                drawCircle(color = Color.White.copy(alpha = 0.12f), radius = radius, style = Stroke(stroke))
                if (animatedProgress > 0f) {
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                    )
                }
            }
        }

        if (!coverVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(discSize)
                    .clip(CircleShape)
                    .background(wave.last().copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (showCenterCover && cover != null) {
                    Image(
                        bitmap = cover.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = KasielIcons.Equalizer,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        // selo e botão de alternância
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = if (coverVisible) 0.42f else 0.32f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(onClick = onCycleMode),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (displayMode) {
                    ArtDisplayMode.Cover -> KasielIcons.Equalizer
                    ArtDisplayMode.Visualizer -> KasielIcons.MusicNote
                    ArtDisplayMode.CoverWithVisualizer -> KasielIcons.Layers
                },
                contentDescription = when (displayMode) {
                    ArtDisplayMode.Cover -> "Mostrar visualizador"
                    ArtDisplayMode.Visualizer -> "Mostrar capa"
                    ArtDisplayMode.CoverWithVisualizer -> "Mostrar só a capa"
                },
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }

        if (mode == VisualizerMode.Off) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    "Visualizador desligado",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                )
            }
        }
    }
}

/** Energia das bandas: FFT real quando há áudio, animação determinística quando não há. */
private fun liveBands(mode: VisualizerMode, fingerprint: FloatArray): FloatArray {
    val real = VisualizerBus.snapshot()
    val time = System.nanoTime() / 1_000_000_000.0
    val out = FloatArray(32)
    for (i in 0 until 32) {
        val fan = fingerprint[i % fingerprint.size]
        val synthetic = (0.28f + 0.72f * fan) *
            (0.55f + 0.45f * sin(time * (1.7 + i * 0.11) + i * 0.9).toFloat())
        val value = if (VisualizerBus.available) {
            // Sem camada sintética em cima do sinal real: as barras acompanham a batida.
            real[i]
        } else {
            synthetic * 0.7f
        }
        out[i] = value.coerceIn(0f, 1f)
    }
    return applyMode(out, mode, fingerprint)
}

private fun applyMode(values: FloatArray, mode: VisualizerMode, fingerprint: FloatArray): FloatArray {
    if (mode == VisualizerMode.Auto || mode == VisualizerMode.Off) return values
    val out = FloatArray(values.size)
    for (i in 0 until values.size) {
        val low = i < 11
        val high = i >= 22
        val gain = when (mode) {
            VisualizerMode.Bass -> if (low) 1.45f else if (high) 0.5f else 0.9f
            VisualizerMode.Treble -> if (high) 1.45f else if (low) 0.5f else 0.9f
            else -> 1f
        }
        out[i] = (values[i] * gain).coerceIn(0f, 1f)
    }
    // se a FFT ainda não existe, dá vida à animação com o fingerprint
    if (!VisualizerBus.available) {
        for (i in out.indices) {
            out[i] = (out[i] * 0.5f + fingerprint[i % fingerprint.size] * 0.55f).coerceIn(0f, 1f)
        }
    }
    return out
}

private fun angularDistanceFromBottom(angleDegrees: Float): Float {
    val normalized = ((angleDegrees - 90f) % 360f + 360f) % 360f
    return abs(if (normalized > 180f) 360f - normalized else normalized)
}

private fun barColor(distance: Float, accent: Color): Color {
    val t = (distance / 180f).coerceIn(0f, 1f)
    val amber = Color(0xFFFFB574)
    val blue = Color(0xFF5CB3FF)
    return if (t < 0.5f) lerp(accent, amber, t * 2f) else lerp(amber, blue, (t - 0.5f) * 2f)
}
