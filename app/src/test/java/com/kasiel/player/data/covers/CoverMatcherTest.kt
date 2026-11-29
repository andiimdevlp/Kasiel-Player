package com.kasiel.player.data.covers

import com.kasiel.player.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CoverMatcherTest {

    private val track = testTrack(1, "Golden Hour", artist = "JVKE", album = "this is what ____ feels like")

    private fun candidate(
        title: String,
        artist: String,
        url: String = "https://example.com/cover.jpg",
    ) = CoverCandidate(url, title, artist, "Album", "test")

    @Test
    fun `exact title and artist wins`() {
        val candidates = listOf(
            candidate("Golden Hour", "JVKE"),
            candidate("Golden Hour", "Outro Artista"),
            candidate("Outra Música", "JVKE"),
        )
        val best = CoverMatcher.best(candidates, track)
        assertNotNull(best)
        assertEquals("JVKE", best!!.artist)
    }

    @Test
    fun `title with feat and punctuation still matches`() {
        val messy = testTrack(2, "Golden Hour (feat. Someone) - Remastered", artist = "JVKE")
        val best = CoverMatcher.best(listOf(candidate("Golden Hour", "JVKE")), messy)
        assertNotNull(best)
    }

    @Test
    fun `unrelated candidate is rejected`() {
        val best = CoverMatcher.best(listOf(candidate("Bohemian Rhapsody", "Queen")), track)
        assertNull(best)
    }

    @Test
    fun `unknown artist does not destroy title match`() {
        val noArtist = testTrack(3, "Golden Hour", artist = "")
        val best = CoverMatcher.best(listOf(candidate("Golden Hour", "Qualquer")), noArtist)
        assertNotNull(best)
    }

    @Test
    fun `empty candidates return null`() {
        assertNull(CoverMatcher.best(emptyList(), track))
    }
}
