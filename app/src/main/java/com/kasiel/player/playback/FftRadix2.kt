package com.kasiel.player.playback

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * FFT radix-2 iterativa (in-place), separada do player para poder ser testada.
 * Tabelas de seno/cosseno calculadas uma única vez.
 */
internal class FftRadix2(private val size: Int) {

    private val cosTable = FloatArray(size / 2) { i -> cos(-2.0 * PI * i / size).toFloat() }
    private val sinTable = FloatArray(size / 2) { i -> sin(-2.0 * PI * i / size).toFloat() }

    fun transform(re: FloatArray, im: FloatArray) {
        require(re.size >= size && im.size >= size) { "Buffers menores que a FFT" }

        var j = 0
        for (i in 0 until size) {
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
            var bit = size shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
        }

        var length = 2
        while (length <= size) {
            val half = length / 2
            val step = size / length
            for (start in 0 until size step length) {
                var k = 0
                for (offset in 0 until half) {
                    val tableIndex = k * step
                    val wRe = cosTable[tableIndex]
                    val wIm = sinTable[tableIndex]
                    val a = start + offset
                    val b = a + half
                    val tRe = re[b] * wRe - im[b] * wIm
                    val tIm = re[b] * wIm + im[b] * wRe
                    re[b] = re[a] - tRe
                    im[b] = im[a] - tIm
                    re[a] += tRe
                    im[a] += tIm
                    k++
                }
            }
            length = length shl 1
        }
    }
}
