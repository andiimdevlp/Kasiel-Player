package com.kasiel.player.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Garante a promessa central do Kasiel Player: playlist guarda referência, não arquivo.
 * Duas playlists com a mesma faixa continuam sendo um único áudio no aparelho.
 */
@RunWith(AndroidJUnit4::class)
class PlaylistDbTest {

    private lateinit var context: Context
    private lateinit var db: PlaylistDb

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DB_NAME)
        db = PlaylistDb(context)
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun addingTheSameTrackTwiceDoesNotDuplicate() {
        val playlistId = db.createPlaylist("Treino")!!
        assertTrue(db.addTrack(playlistId, "external_primary:10"))
        assertFalse(db.addTrack(playlistId, "external_primary:10"))

        assertEquals(listOf("external_primary:10"), db.playlistTrackKeys(playlistId))
        assertEquals(1, db.trackCounts()[playlistId])
    }

    @Test
    fun sameTrackInTwoPlaylistsKeepsOneReferenceEach() {
        val a = db.createPlaylist("A")!!
        val b = db.createPlaylist("B")!!
        assertTrue(db.addTrack(a, "external_primary:10"))
        assertTrue(db.addTrack(b, "external_primary:10"))

        assertEquals(setOf(a, b), db.playlistsContaining("external_primary:10"))
        assertEquals(1, db.playlistTrackKeys(a).size)
        assertEquals(1, db.playlistTrackKeys(b).size)
    }

    @Test
    fun playlistTracksSchemaHasNoFileColumns() {
        db.readableDatabase.rawQuery("PRAGMA table_info(playlist_tracks)", null).use { c ->
            val columns = buildSet {
                while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow("name")))
            }
            assertEquals(setOf("playlist_id", "track_key", "added_at"), columns)
        }
    }

    @Test
    fun duplicatePlaylistNameIsRejected() {
        assertNotNull(db.createPlaylist("Favoritas"))
        assertNull(db.createPlaylist("favoritas"))
        assertNull(db.createPlaylist("   "))
        assertEquals(1, db.playlists().size)
    }

    @Test
    fun deletingPlaylistRemovesOnlyItsReferences() {
        val a = db.createPlaylist("A")!!
        val b = db.createPlaylist("B")!!
        db.addTrack(a, "k1")
        db.addTrack(a, "k2")
        db.addTrack(b, "k1")

        assertTrue(db.deletePlaylist(a))
        assertEquals(1, db.playlists().size)
        assertEquals(listOf("k1"), db.playlistTrackKeys(b))
        assertTrue(db.playlistsContaining("k2").isEmpty())
    }

    @Test
    fun favoritesToggle() {
        assertTrue(db.toggleFavorite("k1"))
        assertTrue(db.isFavorite("k1"))
        assertEquals(listOf("k1"), db.favoriteKeys())
        assertFalse(db.toggleFavorite("k1"))
        assertFalse(db.isFavorite("k1"))
        assertTrue(db.favoriteKeys().isEmpty())
    }

    @Test
    fun trackOverridesPersistAndAreCleanedUp() {
        db.setTrackOverride("k1", "New Name.mp3")
        assertEquals("New Name.mp3", db.trackOverrides()["k1"])

        db.setTrackOverride("gone", "Gone.mp3")
        db.cleanupMissing(setOf("k1"))
        assertEquals(setOf("k1"), db.trackOverrides().keys)
    }

    @Test
    fun cleanupMissingRemovesStaleReferences() {
        val playlist = db.createPlaylist("A")!!
        db.addTrack(playlist, "keep")
        db.addTrack(playlist, "gone")
        db.toggleFavorite("gone")

        val removed = db.cleanupMissing(setOf("keep"))
        assertTrue(removed >= 1)
        assertEquals(listOf("keep"), db.playlistTrackKeys(playlist))
        assertTrue(db.favoriteKeys().isEmpty())
    }

    @Test
    fun playlistNameRenamesAndPersists() {
        val id = db.createPlaylist("Antiga")!!
        assertTrue(db.renamePlaylist(id, "Nova"))
        assertEquals("Nova", db.playlistName(id))
        assertEquals("Nova", db.playlists().first().name)
    }

    private companion object {
        const val DB_NAME = "kasiel_player.db"
    }
}
