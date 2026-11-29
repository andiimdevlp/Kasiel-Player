package com.kasiel.player.data.rename

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameTest {

    @Test
    fun `splits and keeps the extension`() {
        assertEquals("mp3", FileName.extension("Golden Hour.mp3"))
        assertEquals("Golden Hour", FileName.baseName("Golden Hour.mp3"))
        assertEquals("Golden Hour.mp3", FileName.withExtension("old.mp3", "Golden Hour"))
    }

    @Test
    fun `handles names without extension`() {
        assertEquals("", FileName.extension("Golden Hour"))
        assertEquals("Golden Hour", FileName.baseName("Golden Hour"))
        assertEquals("New name", FileName.withExtension("Golden Hour", "New name"))
    }

    @Test
    fun `handles dots in the middle`() {
        assertEquals("v1.2", FileName.baseName("v1.2.mp3"))
        assertEquals("mp3", FileName.extension("v1.2.mp3"))
    }

    @Test
    fun `rejects empty and invalid names`() {
        assertTrue(FileName.validate("a.mp3", " ") == FileName.RenameError.Empty)
        assertTrue(FileName.validate("a.mp3", "") == FileName.RenameError.Empty)
        assertTrue(FileName.validate("a.mp3", "x/y") == FileName.RenameError.Invalid)
        assertTrue(FileName.validate("a.mp3", "x\\y") == FileName.RenameError.Invalid)
        assertTrue(FileName.validate("a.mp3", "x:y") == FileName.RenameError.Invalid)
        assertTrue(FileName.validate("a.mp3", "x*y") == FileName.RenameError.Invalid)
    }

    @Test
    fun `rejects the same name`() {
        assertEquals(FileName.RenameError.Unchanged, FileName.validate("a.mp3", "a"))
        assertEquals(FileName.RenameError.Unchanged, FileName.validate("a.mp3", " a "))
    }

    @Test
    fun `accepts a valid new name`() {
        assertNull(FileName.validate("a.mp3", "b"))
        assertNull(FileName.validate("a.mp3", "Águas de Março"))
        assertNull(FileName.validate("a.mp3", "Track 01 - Live"))
    }

    @Test
    fun `rejects very long names`() {
        assertEquals(
            FileName.RenameError.TooLong,
            FileName.validate("a.mp3", "x".repeat(121)),
        )
    }

    @Test
    fun `guesses extension from mime type`() {
        assertEquals("mp3", FileName.extensionForMime("audio/mpeg"))
        assertEquals("m4a", FileName.extensionForMime("audio/mp4"))
        assertEquals("flac", FileName.extensionForMime("audio/flac"))
        assertEquals("ogg", FileName.extensionForMime("audio/ogg"))
        assertEquals("wav", FileName.extensionForMime("audio/x-wav"))
        assertEquals("", FileName.extensionForMime("application/octet-stream"))
    }
}
