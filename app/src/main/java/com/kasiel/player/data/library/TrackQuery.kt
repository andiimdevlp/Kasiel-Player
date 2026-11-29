package com.kasiel.player.data.library

import com.kasiel.player.data.model.MusicFolder
import com.kasiel.player.data.model.SortMode
import com.kasiel.player.data.model.Track
import java.text.Collator
import java.util.Locale

/**
 * Filtro, ordenação e agrupamento por pasta — lógica pura, sem Android,
 * coberta por testes unitários.
 */
object TrackQuery {

    fun collator(): Collator = Collator.getInstance(Locale("pt", "BR")).apply {
        strength = Collator.PRIMARY
    }

    /** `null` = todas as pastas; conjunto vazio = nenhuma. */
    fun filter(tracks: List<Track>, selectedFolders: Set<String>?): List<Track> {
        if (selectedFolders == null) return tracks
        return tracks.filter { it.folderKey in selectedFolders }
    }

    fun sort(
        tracks: List<Track>,
        mode: SortMode,
        collator: Collator = collator(),
    ): List<Track> {
        val comparator: Comparator<Track> = when (mode) {
            SortMode.TitleAsc -> textComparator(collator, { it.displayTitle })
            SortMode.ArtistAsc -> textComparator(collator, { it.displayArtist }, { it.displayTitle })
            SortMode.AlbumAsc -> Comparator { a, b ->
                var result = collator.compare(a.displayAlbum, b.displayAlbum)
                if (result == 0) result = a.trackNumber.compareTo(b.trackNumber)
                if (result == 0) result = collator.compare(a.displayTitle, b.displayTitle)
                result
            }
            SortMode.Newest -> numberComparator(descending = true) { it.dateAdded }
                .then(textComparator(collator, { it.displayTitle }))
            SortMode.Longest -> numberComparator(descending = true) { it.durationMs }
                .then(textComparator(collator, { it.displayTitle }))
            SortMode.FolderAsc -> textComparator(collator, { it.folderPath }, { it.displayTitle })
        }
        return tracks.sortedWith(comparator)
    }

    fun folders(
        tracks: List<Track>,
        collator: Collator = collator(),
    ): List<MusicFolder> {
        data class Acc(var count: Int, var bytes: Long, val sample: Track)
        val grouped = LinkedHashMap<String, Acc>()
        tracks.forEach { track ->
            val current = grouped[track.folderKey]
            if (current == null) {
                grouped[track.folderKey] = Acc(1, track.sizeBytes, track)
            } else {
                current.count++
                current.bytes += track.sizeBytes
            }
        }
        return grouped.entries
            .map { (key, acc) ->
                MusicFolder(
                    key = key,
                    label = acc.sample.folderLabel,
                    path = acc.sample.folderPath,
                    volume = acc.sample.volume,
                    trackCount = acc.count,
                    totalBytes = acc.bytes,
                )
            }
            .sortedWith(compareBy(collator) { it.path })
    }

    private fun textComparator(
        collator: Collator,
        vararg selectors: (Track) -> String,
    ): Comparator<Track> = Comparator { a, b ->
        for (selector in selectors) {
            val result = collator.compare(selector(a), selector(b))
            if (result != 0) return@Comparator result
        }
        0
    }

    private fun numberComparator(
        descending: Boolean,
        selector: (Track) -> Long,
    ): Comparator<Track> = Comparator { a, b ->
        val result = selector(a).compareTo(selector(b))
        if (descending) -result else result
    }
}
