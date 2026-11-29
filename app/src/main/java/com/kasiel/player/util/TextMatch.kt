package com.kasiel.player.util

import java.text.Normalizer
import java.util.Locale

/**
 * Normalização usada para comparar metadados locais com resultados de APIs de capa.
 * Remove acentos, pontuação, "(feat. ...)", "- Remastered" e caixa.
 */
fun normalizeForMatch(input: String): String {
    val noDiacritics = Normalizer.normalize(input, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    return noDiacritics
        .lowercase(Locale.ROOT)
        .replace(Regex("\\((?:feat|ft|with|remaster|ao vivo|live)[^)]*\\)"), " ")
        .replace(Regex("\\[(?:feat|ft)[^]]*]"), " ")
        .replace(Regex("\\s-\\s(?:remaster|live|ao vivo).*$"), " ")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
}

fun similarity(a: String, b: String): Double {
    if (a.isBlank() || b.isBlank()) return 0.0
    if (a == b) return 1.0
    if (a.contains(b) || b.contains(a)) {
        val shorter = minOf(a.length, b.length).toDouble()
        val longer = maxOf(a.length, b.length).toDouble()
        return 0.75 + 0.25 * (shorter / longer)
    }
    val distance = levenshtein(a, b)
    val maxLen = maxOf(a.length, b.length)
    return (1.0 - distance.toDouble() / maxLen).coerceIn(0.0, 1.0)
}

private fun levenshtein(a: String, b: String): Int {
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    var previous = IntArray(b.length + 1) { it }
    var current = IntArray(b.length + 1)
    for (i in 1..a.length) {
        current[0] = i
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            current[j] = minOf(
                current[j - 1] + 1,
                previous[j] + 1,
                previous[j - 1] + cost,
            )
        }
        val swap = previous
        previous = current
        current = swap
    }
    return previous[b.length]
}
