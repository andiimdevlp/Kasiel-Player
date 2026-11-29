package com.kasiel.player.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun `normalizes tags and build suffixes`() {
        assertEquals("1.0.12", normalizeVersion("v1.0.12"))
        assertEquals("1.0.0", normalizeVersion("1.0.0-debug"))
        assertEquals("1.0.0", normalizeVersion("1.0.0+build.7"))
        assertEquals("2.3", normalizeVersion("V2.3"))
    }

    @Test
    fun `equal versions compare equal`() {
        assertEquals(0, compareVersions("1.0.0", "1.0.0"))
        assertEquals(0, compareVersions("v1.0", "1.0.0"))
        assertEquals(0, compareVersions("1.0.0-debug", "1.0.0"))
    }

    @Test
    fun `numeric segments are compared as numbers`() {
        assertTrue(compareVersions("1.0.10", "1.0.9") > 0)
        assertTrue(compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(compareVersions("2.0.0", "1.99.99") > 0)
    }

    @Test
    fun `isNewerVersion works with GitHub tags`() {
        assertTrue(isNewerVersion("v1.0.12", "1.0.0"))
        assertTrue(isNewerVersion("1.0.12", "1.0.11-debug"))
        assertFalse(isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("0.9.0", "1.0.0"))
    }

    @Test
    fun `missing segments count as zero`() {
        assertEquals(0, compareVersions("1.0", "1.0.0.0"))
        assertTrue(compareVersions("1.0.1", "1.0") > 0)
    }

    @Test
    fun `garbage version stays safe`() {
        assertEquals(0, compareVersions("", ""))
        assertEquals(0, compareVersions("v", "0.0.0"))
    }
}
