package com.kasiel.player.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun `duration formats minutes and seconds`() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:01", formatDuration(500))
        assertEquals("3:29", formatDuration(209_000))
        assertEquals("0:59", formatDuration(59_400))
    }

    @Test
    fun `duration formats hours`() {
        assertEquals("1:02:03", formatDuration(3_723_000))
        assertEquals("10:00:00", formatDuration(36_000_000))
    }

    @Test
    fun `negative duration falls back to zero`() {
        assertEquals("0:00", formatDuration(-500))
    }

    @Test
    fun `total duration is human readable`() {
        assertEquals("0 min", formatTotalDuration(0))
        assertEquals("2 min", formatTotalDuration(90_000))
        assertEquals("1 h", formatTotalDuration(3_600_000))
        assertEquals("2 h 5 min", formatTotalDuration(7_500_000))
    }

    @Test
    fun `bytes format as MB and GB`() {
        assertEquals("0 MB", formatBytes(0))
        assertEquals("5.0 MB", formatBytes(5L * 1024 * 1024))
        assertEquals("2.0 GB", formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `counts use singular and plural`() {
        assertEquals("1 faixa", formatCount(1, "faixa", "faixas"))
        assertEquals("2 faixas", formatCount(2, "faixa", "faixas"))
        assertEquals("0 faixas", formatCount(0, "faixa", "faixas"))
    }
}
