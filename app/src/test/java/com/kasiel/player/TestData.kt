package com.kasiel.player

import com.kasiel.player.data.model.Track

fun testTrack(
    id: Long,
    title: String,
    artist: String = "Artista",
    album: String = "Álbum",
    folderKey: String = "external_primary|Music",
    folderLabel: String = "Music",
    folderPath: String = "Music",
    volume: String = "external_primary",
    durationMs: Long = 180_000,
    sizeBytes: Long = 1_000,
    dateAdded: Long = 0,
    albumId: Long = id,
    trackNumber: Int = 0,
): Track = Track(
    id = id,
    volume = volume,
    uri = "content://media/$volume/audio/media/$id",
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    durationMs = durationMs,
    folderKey = folderKey,
    folderLabel = folderLabel,
    folderPath = folderPath,
    mimeType = "audio/mpeg",
    sizeBytes = sizeBytes,
    dateAdded = dateAdded,
    trackNumber = trackNumber,
    year = 2024,
)
