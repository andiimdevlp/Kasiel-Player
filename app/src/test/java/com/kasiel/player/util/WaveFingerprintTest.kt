package com.kasiel.player.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveFingerprintTest {

    @Test
    fun `same track always has the same fingerprint`() {
        val first = fingerprintFor("external_primary:1", "Golden Hour")
        val second = fingerprintFor("external_primary:1", "Golden Hour")
        assertEquals(first, second)
    }

    @Test
    fun `different tracks have different fingerprints`() {
        val first = fingerprintFor("external_primary:1", "Golden Hour")
        val second = fingerprintFor("external_primary:2", "Clair de Lune")
        assertNotEquals(first, second)
    }

    @Test
    fun `bars stay inside range`() {
        repeat(200) { index ->
            val fingerprint = fingerprintFor("key-$index", "Faixa $index", barCount = 8)
            assertEquals(8, fingerprint.bars.size)
            fingerprint.bars.forEach { bar ->
                assertTrue("barra fora da faixa: $bar", bar in 0.18f..1.0f)
            }
            assertTrue(fingerprint.bassBias in 0f..1f)
            assertTrue(fingerprint.style in 0..2)
        }
    }

    @Test
    fun `style categories cover all three profiles`() {
        val styles = (0 until 300).map { fingerprintFor("k$it", "t$it").style }.toSet()
        assertEquals(setOf(0, 1, 2), styles)
    }
}
