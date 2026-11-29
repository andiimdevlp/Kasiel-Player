package com.kasiel.player.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextMatchTest {

    @Test
    fun `removes accents and case`() {
        assertEquals("coracao", normalizeForMatch("Coração"))
        assertEquals("aguas de marco", normalizeForMatch("Águas de Março"))
    }

    @Test
    fun `removes feat and remaster suffixes`() {
        assertEquals("golden hour", normalizeForMatch("Golden Hour (feat. Someone)"))
        assertEquals("golden hour", normalizeForMatch("Golden Hour - Remastered 2011"))
    }

    @Test
    fun `identical strings score one`() {
        assertEquals(1.0, similarity("golden hour", "golden hour"), 0.0001)
    }

    @Test
    fun `containment scores high`() {
        assertTrue(similarity("golden hour", "golden hour live") > 0.7)
    }

    @Test
    fun `different strings score low`() {
        assertTrue(similarity("golden hour", "bohemian rhapsody") < 0.5)
    }

    @Test
    fun `empty input scores zero`() {
        assertEquals(0.0, similarity("", "x"), 0.0001)
    }
}
