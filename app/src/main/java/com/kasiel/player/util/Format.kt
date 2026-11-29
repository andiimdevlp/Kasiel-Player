package com.kasiel.player.util

import java.util.Locale
import kotlin.math.roundToInt

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = (ms + 500) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

fun formatTotalDuration(ms: Long): String {
    if (ms <= 0) return "0 min"
    val totalMinutes = (ms / 60_000.0).roundToInt().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) {
        String.format(Locale.ROOT, "%.1f GB", mb / 1024)
    } else if (mb >= 10) {
        String.format(Locale.ROOT, "%.0f MB", mb)
    } else {
        String.format(Locale.ROOT, "%.1f MB", mb)
    }
}

fun formatCount(count: Int, singular: String, plural: String): String =
    if (count == 1) "1 $singular" else "$count $plural"
