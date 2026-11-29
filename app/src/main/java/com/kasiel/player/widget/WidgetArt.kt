package com.kasiel.player.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.min

/**
 * Desenha a capa do widget — ou uma mini-wave determinística quando a faixa não tem capa,
 * seguindo a linguagem visual do visualizador (graves = laranja, agudos = azul).
 */
object WidgetArt {

    private const val SIZE = 220

    fun cover(snapshot: WidgetSnapshot): Bitmap {
        val path = snapshot.artworkPath
        if (!path.isNullOrBlank()) {
            decodeSquare(path)?.let { return round(it) }
        }
        return placeholder(snapshot.title.ifBlank { snapshot.artist.ifBlank { "Kasiel" } })
    }

    private fun decodeSquare(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= SIZE && bounds.outHeight / (sample * 2) >= SIZE) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(path, options) }.getOrNull()
    }

    private fun round(source: Bitmap): Bitmap {
        val side = min(source.width, source.height)
        val left = (source.width - side) / 2f
        val top = (source.height - side) / 2f
        val output = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, SIZE.toFloat(), SIZE.toFloat()),
                SIZE * 0.22f,
                SIZE * 0.22f,
                Path.Direction.CW,
            )
        }
        canvas.clipPath(clip)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left.toInt(), top.toInt(), (left + side).toInt(), (top + side).toInt()),
            Rect(0, 0, SIZE, SIZE),
            paint,
        )
        if (source !== output) source.recycle()
        return output
    }

    private fun placeholder(seed: String): Bitmap {
        val hash = seed.hashCode()
        val style = (hash and 0x7fffffff) % 3
        val (colors, accent) = when (style) {
            0 -> intArrayOf(0xFF3D1E0A.toInt(), 0xFF1F1520.toInt(), 0xFF0B0812.toInt()) to 0xFFFC941C.toInt()
            1 -> intArrayOf(0xFF0A1A3D.toInt(), 0xFF1A1428.toInt(), 0xFF080610.toInt()) to 0xFF5CB3FF.toInt()
            else -> intArrayOf(0xFF1F1528.toInt(), 0xFF161222.toInt(), 0xFF08060F.toInt()) to 0xFFFFB574.toInt()
        }
        val output = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val background = RadialGradient(
            SIZE / 2f,
            SIZE * 0.92f,
            SIZE * 1.1f,
            colors,
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        paint.shader = background
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), paint)
        paint.shader = null

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                SIZE / 2f,
                SIZE / 2f,
                SIZE * 0.55f,
                intArrayOf((accent and 0x00FFFFFF) or 0x66000000, Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE * 0.55f, glow)

        val bars = FloatArray(8) { index ->
            val value = ((hash ushr (index * 3)) and 0xF) / 15f
            (0.28f + value * 0.72f)
        }
        val blue = 0xFF5CB3FF.toInt()
        val amber = 0xFFFFB574.toInt()
        val barColors = intArrayOf(blue, amber, accent, accent, accent, accent, amber, blue)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val width = SIZE * 0.055f
        val inner = SIZE * 0.10f
        val maxLength = SIZE * 0.30f
        for (index in bars.indices) {
            val angle = -90f + index * 45f
            val length = inner + bars[index] * maxLength
            barPaint.color = barColors[index]
            canvas.save()
            canvas.rotate(angle, SIZE / 2f, SIZE / 2f)
            canvas.drawRoundRect(
                SIZE / 2f - width / 2f,
                SIZE / 2f - length,
                SIZE / 2f + width / 2f,
                SIZE / 2f - inner,
                width / 2f,
                width / 2f,
                barPaint,
            )
            canvas.restore()
        }
        paint.color = accent
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE * 0.075f, paint)
        return output
    }
}
