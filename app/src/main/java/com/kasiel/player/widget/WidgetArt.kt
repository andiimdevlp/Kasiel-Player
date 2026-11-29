package com.kasiel.player.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.kasiel.player.playback.VisualizerBus
import kotlin.math.sin

/**
 * Arte dos cinco widgets, na linguagem visual do visualizador:
 * capa real quando existe; capa quente/fria ou onda determinística quando não existe.
 */
object WidgetArt {

    private const val BLUE = 0xFF5CB3FF.toInt()
    private const val AMBER = 0xFFFFB574.toInt()
    private const val ACCENT = 0xFFFC941C.toInt()

    /** 2×2: arte quadrada com gradiente escuro na base para o texto. */
    fun small(
        snapshot: WidgetSnapshot,
        waveOnly: Boolean,
        size: Int = 420,
        phase: Float = 0f,
        bands: FloatArray? = null,
    ): Bitmap {
        val base = if (waveOnly) {
            waveSquare(seed(snapshot.title, snapshot.artist), size, phase, bands)
        } else {
            coverSquare(snapshot, size)
                ?: waveSquare(seed(snapshot.title, snapshot.artist), size, phase, bands)
        }
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(base, 0f, 0f, null)
        if (base !== output) base.recycle()

        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, size.toFloat(), size.toFloat()),
                size * 0.12f,
                size * 0.12f,
                Path.Direction.CW,
            )
        }
        canvas.save()
        canvas.clipPath(clip)
        val gradient = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                size * 0.46f,
                0f,
                size.toFloat(),
                intArrayOf(Color.TRANSPARENT, 0x22000000, 0xB3000000.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, size * 0.40f, size.toFloat(), size.toFloat(), gradient)
        canvas.restore()
        return output
    }

    /** 4×2: miniatura quadrada (capa ou onda). */
    fun thumb(
        snapshot: WidgetSnapshot,
        waveOnly: Boolean,
        size: Int = 180,
        phase: Float = 0f,
        bands: FloatArray? = null,
    ): Bitmap {
        if (!waveOnly) coverSquare(snapshot, size)?.let { return it }
        return waveSquare(seed(snapshot.title, snapshot.artist), size, phase, bands)
    }

    /** Quatro frames para o ViewFlipper: as barras se movem mesmo sem novas atualizações. */
    fun frames(
        snapshot: WidgetSnapshot,
        waveOnly: Boolean,
        size: Int,
        count: Int = 4,
    ): List<Bitmap> {
        val bands = VisualizerBus.snapshot()
        return (0 until count).map { index ->
            val phase = index.toFloat() / count
            if (waveOnly) {
                waveSquare(seed(snapshot.title, snapshot.artist), size, phase, bands)
            } else {
                coverSquare(snapshot, size)
                    ?: waveSquare(seed(snapshot.title, snapshot.artist), size, phase, bands)
            }
        }
    }

    /** 4×4: cabeçalho largo, capa ou onda horizontal. */
    fun wide(
        snapshot: WidgetSnapshot,
        waveOnly: Boolean,
        width: Int = 640,
        height: Int = 280,
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, width.toFloat(), height.toFloat()),
                height * 0.10f,
                height * 0.10f,
                Path.Direction.CW,
            )
        }
        canvas.clipPath(clip)

        val cover = if (waveOnly) null else decode(snapshot.artworkPath)
        if (cover != null) {
            drawCenterCrop(canvas, cover, width, height)
            cover.recycle()
            val gradient = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height * 0.30f, 0f, height.toFloat(),
                    intArrayOf(Color.TRANSPARENT, 0x22000000, 0x99000000.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradient)
        } else {
            drawWaveWide(canvas, width, height, seed(snapshot.title, snapshot.artist).hashCode())
        }
        return output
    }

    /** Miniatura "a seguir" a partir do cache de capa. */
    fun queueThumb(path: String?, size: Int = 90): Bitmap {
        val decoded = decode(path)
        if (decoded != null) {
            val output = roundCrop(decoded, size, size, size * 0.18f)
            decoded.recycle()
            return output
        }
        return waveSquare("queue", size)
    }

    private fun coverSquare(snapshot: WidgetSnapshot, size: Int): Bitmap? {
        val decoded = decode(snapshot.artworkPath) ?: return null
        val output = roundCrop(decoded, size, size, size * 0.12f)
        decoded.recycle()
        return output
    }

    private fun decode(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 720 && bounds.outHeight / (sample * 2) >= 720) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
    }

    private fun roundCrop(source: Bitmap, width: Int, height: Int, radius: Float): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(clip)
        drawCenterCrop(canvas, source, width, height)
        return output
    }

    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, width: Int, height: Int) {
        val scale = maxOf(width / source.width.toFloat(), height / source.height.toFloat())
        val sourceWidth = (width / scale).toInt().coerceAtMost(source.width)
        val sourceHeight = (height / scale).toInt().coerceAtMost(source.height)
        val left = (source.width - sourceWidth) / 2
        val top = (source.height - sourceHeight) / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left, top, left + sourceWidth, top + sourceHeight),
            Rect(0, 0, width, height),
            paint,
        )
    }

    private fun waveSquare(
        seed: String,
        size: Int,
        phase: Float = 0f,
        bands: FloatArray? = null,
    ): Bitmap {
        val hash = seed.hashCode()
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, size.toFloat(), size.toFloat()),
                size * 0.12f,
                size * 0.12f,
                Path.Direction.CW,
            )
        }
        canvas.clipPath(clip)
        drawWaveBackground(canvas, size.toFloat(), size.toFloat(), hash)

        val cx = size / 2f
        val cy = size / 2f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val barWidth = size * 0.022f
        val inner = size * 0.10f
        val maxLength = size * 0.27f
        val accent = accentFor(hash)
        for (index in 0 until 16) {
            val angle = -90f + index * 22.5f
            val base = ((hash ushr (index * 2)) and 0xF) / 15f
            val real = bands?.getOrNull(index * 2) ?: 0f
            val motion = 0.55f + 0.45f * sin(((phase + index * 0.055f) * 2f * Math.PI).toFloat())
            val energy = ((base * 0.35f + real * 0.65f) * motion).coerceIn(0f, 1f)
            val length = inner + (0.18f + energy * 0.82f) * maxLength
            barPaint.color = barColorFor(index, accent)
            canvas.save()
            canvas.rotate(angle, cx, cy)
            canvas.drawRoundRect(
                cx - barWidth / 2f,
                cy - length,
                cx + barWidth / 2f,
                cy - inner,
                barWidth / 2f,
                barWidth / 2f,
                barPaint,
            )
            canvas.restore()
        }
        return output
    }

    private fun drawWaveWide(canvas: Canvas, width: Int, height: Int, hash: Int) {
        drawWaveBackground(canvas, width.toFloat(), height.toFloat(), hash)
        val bars = 28
        val gap = width * 0.008f
        val barWidth = (width - gap * (bars - 1)) / bars
        val maxHeight = height * 0.70f
        val baseline = height * 0.88f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = accentFor(hash)
        for (index in 0 until bars) {
            val value = ((hash ushr (index * 3)) and 0xF) / 15f
            val barHeight = height * 0.10f + (0.25f + value * 0.75f) * maxHeight
            paint.color = barColorFor(index * 2, accent)
            val left = index * (barWidth + gap)
            canvas.drawRoundRect(
                left,
                baseline - barHeight,
                left + barWidth,
                baseline,
                barWidth / 2f,
                barWidth / 2f,
                paint,
            )
        }
    }

    private fun drawWaveBackground(canvas: Canvas, width: Float, height: Float, hash: Int) {
        val accent = accentFor(hash)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f,
                height * 0.88f,
                maxOf(width, height) * 0.85f,
                intArrayOf(0xFF1F1520.toInt(), 0xFF120E18.toInt(), 0xFF08060F.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, background)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f,
                height * 0.85f,
                maxOf(width, height) * 0.60f,
                intArrayOf((accent and 0x00FFFFFF) or 0x66000000, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(width / 2f, height * 0.85f, maxOf(width, height) * 0.60f, glow)
    }

    private fun drawCenterDisc(canvas: Canvas, cx: Float, cy: Float, radius: Float, accent: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC08060F.toInt() }
        canvas.drawCircle(cx, cy, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = radius * 0.12f
        paint.color = accent
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun seed(title: String, artist: String): String =
        (title + "|" + artist).ifBlank { "Kasiel" }

    private fun accentFor(hash: Int): Int = when ((hash and 0x7fffffff) % 3) {
        0 -> ACCENT
        1 -> BLUE
        else -> AMBER
    }

    private fun barColorFor(index: Int, accent: Int): Int = when {
        index < 4 -> BLUE
        index < 8 -> AMBER
        index < 12 -> accent
        else -> AMBER
    }
}
