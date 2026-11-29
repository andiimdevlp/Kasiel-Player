package com.kasiel.player.playback

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FftRadix2Test {

    private val size = 1024
    private val sampleRate = 44_100

    @Test
    fun `sine wave peaks at its bin`() {
        val frequency = 1_000.0
        val re = FloatArray(size) {
            sin(2.0 * PI * frequency * it / sampleRate).toFloat()
        }
        val im = FloatArray(size)
        FftRadix2(size).transform(re, im)

        var peakBin = 0
        var peak = 0.0
        for (bin in 1 until size / 2) {
            val magnitude = sqrt(re[bin].toDouble() * re[bin] + im[bin].toDouble() * im[bin])
            if (magnitude > peak) {
                peak = magnitude
                peakBin = bin
            }
        }
        val expected = (frequency * size / sampleRate).toInt()
        assertTrue("esperado bin $expected, veio $peakBin", kotlin.math.abs(expected - peakBin) <= 2)
        assertTrue("pico deveria ser forte", peak > 100.0)
    }

    @Test
    fun `silence produces no energy`() {
        val re = FloatArray(size)
        val im = FloatArray(size)
        FftRadix2(size).transform(re, im)
        for (bin in 0 until size) {
            assertEquals(0.0, sqrt(re[bin].toDouble() * re[bin] + im[bin].toDouble() * im[bin]), 0.0001)
        }
    }

    @Test
    fun `transform is reversible enough for magnitude symmetry`() {
        val re = FloatArray(size) { if (it == 0) 1f else 0f }
        val im = FloatArray(size)
        FftRadix2(size).transform(re, im)
        // Um impulso tem espectro plano: magnitudes semelhantes.
        val first = magnitude(re, im, 1)
        val mid = magnitude(re, im, size / 4)
        assertTrue(kotlin.math.abs(first - mid) < 0.5)
    }

    private fun magnitude(re: FloatArray, im: FloatArray, bin: Int): Double =
        sqrt(re[bin].toDouble() * re[bin] + im[bin].toDouble() * im[bin])
}
