package com.kasiel.player.util

import kotlin.math.abs

/**
 * "Impressão digital" visual determinística da faixa, usada quando não há capa.
 * Serve para que cada música tenha sempre o mesmo mini-visualizador na lista —
 * e o mesmo estilo (graves/agudos/mix), como o mockup propõe.
 *
 * É derivada de um hash estável da chave + título, não do áudio: não gasta CPU nem
 * armazenamento. Quando o áudio toca, o player usa a FFT real no palco principal.
 */
data class WaveFingerprint(
    val bars: FloatArray,
    val bassBias: Float,
) {
    val style: Int
        get() = when {
            bassBias >= 0.62f -> STYLE_BASS
            bassBias <= 0.38f -> STYLE_TREBLE
            else -> STYLE_MIX
        }

    override fun equals(other: Any?): Boolean =
        other is WaveFingerprint && bars.contentEquals(other.bars) && bassBias == other.bassBias

    override fun hashCode(): Int = 31 * bars.contentHashCode() + bassBias.hashCode()

    companion object {
        const val STYLE_BASS = 0
        const val STYLE_TREBLE = 1
        const val STYLE_MIX = 2
    }
}

fun fingerprintFor(key: String, title: String, barCount: Int = 8): WaveFingerprint {
    var seed = (key + "|" + title).hashCode().toLong() and 0xFFFFFFFFL
    if (seed == 0L) seed = 0x9E3779B9L
    val bars = FloatArray(barCount) { index ->
        seed = next(seed)
        val normalized = ((seed ushr 8) % 1000).toFloat() / 1000f
        // formato de onda: centro mais alto, pontas menores
        val envelope = 0.45f + 0.55f * kotlin.math.cos(
            (index.toFloat() / (barCount - 1).coerceAtLeast(1) - 0.5f) * 1.1f,
        )
        (0.22f + 0.78f * normalized * envelope).coerceIn(0.18f, 1f)
    }
    seed = next(seed)
    val bassBias = ((seed ushr 12) % 1000).toFloat() / 1000f
    return WaveFingerprint(bars, bassBias)
}

private fun next(seed: Long): Long {
    var x = seed
    x = x xor (x shl 13)
    x = x xor (x ushr 7)
    x = x xor (x shl 17)
    return abs(x) and 0xFFFFFFFFL
}
