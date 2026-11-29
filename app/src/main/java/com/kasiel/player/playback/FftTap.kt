package com.kasiel.player.playback

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * FFT em tempo real sem pedir microfone.
 *
 * O ExoPlayer permite plugar um [TeeAudioProcessor] no AudioSink; ele entrega uma cópia
 * dos buffers PCM que já iam para o alto-falante. Calculamos a energia por banda e
 * publicamos em [VisualizerBus] para o Compose desenhar o visualizador radial.
 *
 * Vantagem em relação a android.media.audiofx.Visualizer: não exige RECORD_AUDIO.
 */
@UnstableApi
class FftTap : TeeAudioProcessor.AudioBufferSink {

    private val lock = Any()
    private var sampleRateHz = 44_100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT

    private val window = FloatArray(FFT_SIZE)
    private var fill = 0

    private val real = FloatArray(FFT_SIZE)
    private val imag = FloatArray(FFT_SIZE)
    private val fft = FftRadix2(FFT_SIZE)
    private val hann = FloatArray(FFT_SIZE) {
        (0.5 - 0.5 * cos(2.0 * Math.PI * it / (FFT_SIZE - 1))).toFloat()
    }

    private val smoothed = FloatArray(BANDS)
    private val peaks = FloatArray(BANDS) { 0.01f }
    private var lastPublishAt = 0L

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        synchronized(lock) {
            this.sampleRateHz = sampleRateHz.coerceAtLeast(8_000)
            this.channelCount = channelCount.coerceAtLeast(1)
            this.encoding = encoding
            fill = 0
            smoothed.fill(0f)
            peaks.fill(0.01f)
        }
    }

    override fun handleBuffer(buffer: java.nio.ByteBuffer) {
        synchronized(lock) {
            if (encoding != C.ENCODING_PCM_16BIT) return
            val duplicate = buffer.duplicate().order(ByteOrder.nativeOrder())
            val shorts = duplicate.asShortBuffer()
            val frames = shorts.remaining() / channelCount
            for (frame in 0 until frames) {
                var sum = 0f
                for (channel in 0 until channelCount) {
                    sum += shorts.get().toFloat()
                }
                window[fill++] = sum / (channelCount * 32_768f)
                if (fill == FFT_SIZE) {
                    analyze()
                    fill = 0
                }
            }
        }
    }

    private fun analyze() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPublishAt < MIN_PUBLISH_INTERVAL_MS) return
        lastPublishAt = now

        for (i in 0 until FFT_SIZE) {
            real[i] = window[i] * hann[i]
            imag[i] = 0f
        }
        fft.transform(real, imag)

        val nyquist = sampleRateHz / 2f
        val maxFreq = min(nyquist, 16_000f)
        val minFreq = 40f
        val ratio = maxFreq / minFreq

        for (band in 0 until BANDS) {
            val f0 = minFreq * ratio.pow(band.toFloat() / BANDS)
            val f1 = minFreq * ratio.pow((band + 1).toFloat() / BANDS)
            val bin0 = (f0 / sampleRateHz * FFT_SIZE).toInt().coerceIn(1, FFT_SIZE / 2 - 1)
            val bin1 = (f1 / sampleRateHz * FFT_SIZE).toInt().coerceIn(bin0, FFT_SIZE / 2 - 1)
            var sum = 0f
            for (bin in bin0..bin1) {
                val re = real[bin]
                val im = imag[bin]
                sum += sqrt(re * re + im * im)
            }
            val energy = sum / (bin1 - bin0 + 1)
            val compressed = ln(1f + energy * 0.8f)
            peaks[band] = max(compressed, peaks[band] * PEAK_DECAY).coerceAtLeast(0.004f)
            val normalized = (compressed / peaks[band]).coerceIn(0f, 1f)
            smoothed[band] = max(normalized * ATTACK_GAIN, smoothed[band] * RELEASE)
        }
        VisualizerBus.publish(smoothed.copyOf())
    }

    private companion object {
        const val FFT_SIZE = 1024
        const val BANDS = 32
        const val MIN_PUBLISH_INTERVAL_MS = 26L
        const val PEAK_DECAY = 0.9965f
        const val RELEASE = 0.74f
        const val ATTACK_GAIN = 1.15f
    }
}

/** Resultado da FFT compartilhado com a UI (mesmo processo do serviço). */
object VisualizerBus {
    private val bands = AtomicReference(FloatArray(32))

    @Volatile
    var playing: Boolean = false

    @Volatile
    var available: Boolean = false

    @Volatile
    var lastUpdateAt: Long = 0L

    fun publish(values: FloatArray) {
        bands.set(values)
        available = true
        lastUpdateAt = SystemClock.elapsedRealtime()
    }

    fun snapshot(): FloatArray = bands.get()

    fun reset() {
        bands.set(FloatArray(32))
        available = false
    }
}
