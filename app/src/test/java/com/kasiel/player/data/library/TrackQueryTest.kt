package com.kasiel.player.data.library

import com.kasiel.player.data.model.SortMode
import com.kasiel.player.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TrackQueryTest {

    private val music = testTrack(1, "Águas de Março", artist = "Tom Jobim", folderKey = "external_primary|Music")
    private val brisa = testTrack(2, "Brisa", artist = "Ana", folderKey = "external_primary|Music")
    private val zip = testTrack(3, "Zip", artist = "Zeca", folderKey = "external_primary|Download", durationMs = 300_000)
    private val all = listOf(music, brisa, zip)

    @Test
    fun `null selection means all folders`() {
        assertEquals(all, TrackQuery.filter(all, null))
    }

    @Test
    fun `empty selection means no tracks`() {
        assertEquals(emptyList<Any>(), TrackQuery.filter(all, emptySet()))
    }

    @Test
    fun `selection filters by folder`() {
        val filtered = TrackQuery.filter(all, setOf("external_primary|Music"))
        assertEquals(listOf("Águas de Março", "Brisa"), filtered.map { it.title })
    }

    @Test
    fun `title sort uses pt-BR collation`() {
        val sorted = TrackQuery.sort(all, SortMode.TitleAsc)
        assertEquals(listOf("Águas de Março", "Brisa", "Zip"), sorted.map { it.title })
    }

    @Test
    fun `artist sort falls back to title`() {
        val sameArtist = listOf(
            testTrack(10, "Zeta", artist = "Banda"),
            testTrack(11, "Alfa", artist = "Banda"),
        )
        val sorted = TrackQuery.sort(sameArtist, SortMode.ArtistAsc)
        assertEquals(listOf("Alfa", "Zeta"), sorted.map { it.title })
    }

    @Test
    fun `longest first`() {
        val sorted = TrackQuery.sort(all, SortMode.Longest)
        assertEquals("Zip", sorted.first().title)
    }

    @Test
    fun `sort does not mutate the input list`() {
        val input = mutableListOf(zip, music)
        val snapshot = input.toList()
        TrackQuery.sort(input, SortMode.TitleAsc)
        assertEquals(snapshot, input)
    }

    @Test
    fun `folders aggregate count and size and keep track order stable`() {
        val tracks = listOf(
            testTrack(1, "A", folderKey = "external_primary|Music", folderPath = "Music", sizeBytes = 100),
            testTrack(2, "B", folderKey = "external_primary|Music", folderPath = "Music", sizeBytes = 200),
            testTrack(3, "C", folderKey = "external_primary|Download", folderPath = "Download", sizeBytes = 50),
        )
        val folders = TrackQuery.folders(tracks)
        assertEquals(2, folders.size)
        val musicFolder = folders.first { it.key == "external_primary|Music" }
        assertEquals(2, musicFolder.trackCount)
        assertEquals(300, musicFolder.totalBytes)
        assertEquals(1, folders.first { it.key == "external_primary|Download" }.trackCount)
    }

    @Test
    fun `filter and sort can be composed`() {
        val result = TrackQuery.sort(
            TrackQuery.filter(all, setOf("external_primary|Music")),
            SortMode.TitleAsc,
        )
        assertEquals(listOf("Águas de Março", "Brisa"), result.map { it.title })
    }

    @Test
    fun `same list instance is returned when no filter`() {
        assertSame(all, TrackQuery.filter(all, null))
    }
}
