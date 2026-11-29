package com.kasiel.player.data.update

/**
 * Version parsing/comparison used by the in-app updater.
 * Accepts tags like "v1.0.12", build names like "1.0.0-debug" and plain "1.0".
 */
fun normalizeVersion(raw: String?): String =
    raw.orEmpty()
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .trim()

fun versionParts(raw: String?): List<Int> =
    normalizeVersion(raw)
        .split('.')
        .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }

fun compareVersions(a: String?, b: String?): Int {
    val left = versionParts(a)
    val right = versionParts(b)
    val size = maxOf(left.size, right.size)
    for (index in 0 until size) {
        val l = left.getOrElse(index) { 0 }
        val r = right.getOrElse(index) { 0 }
        if (l != r) return l.compareTo(r)
    }
    return 0
}

fun isNewerVersion(candidate: String?, current: String?): Boolean =
    compareVersions(candidate, current) > 0
