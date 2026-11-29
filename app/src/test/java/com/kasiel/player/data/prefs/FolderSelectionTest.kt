package com.kasiel.player.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSelectionTest {

    @Test
    fun `system folders are detected by name and path`() {
        assertTrue(FolderSelection.isSystemFolder("external_primary|Ringtones"))
        assertTrue(FolderSelection.isSystemFolder("external_primary|Notifications"))
        assertTrue(FolderSelection.isSystemFolder("external_primary|Alarms"))
        assertTrue(FolderSelection.isSystemFolder("external_primary|Android/media/com.app"))
        assertFalse(FolderSelection.isSystemFolder("external_primary|Music"))
        assertFalse(FolderSelection.isSystemFolder("external_primary|Music/Rock"))
    }

    @Test
    fun `default selection excludes system sounds`() {
        val all = setOf(
            "external_primary|Music",
            "external_primary|Download",
            "external_primary|Ringtones",
            "external_primary|Android/media",
        )
        val selected = FolderSelection.defaultSelected(all)
        assertEquals(setOf("external_primary|Music", "external_primary|Download"), selected)
    }

    @Test
    fun `new music folders are auto selected but user choice is preserved`() {
        val known = setOf("external_primary|Music", "external_primary|Download")
        val all = known + "external_primary|Music/Novo"
        val selected = setOf("external_primary|Music") // usuário desmarcou Download

        val merged = FolderSelection.mergeNew(all, known, selected)
        assertTrue("external_primary|Music/Novo" in merged)
        assertTrue("external_primary|Music" in merged)
        assertFalse("external_primary|Download" in merged)
    }

    @Test
    fun `new system folder is not auto selected`() {
        val merged = FolderSelection.mergeNew(
            all = setOf("external_primary|Music", "external_primary|Alarms"),
            known = setOf("external_primary|Music"),
            selected = setOf("external_primary|Music"),
        )
        assertEquals(setOf("external_primary|Music"), merged)
    }
}
