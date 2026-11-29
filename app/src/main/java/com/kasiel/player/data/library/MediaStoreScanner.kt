package com.kasiel.player.data.library

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.kasiel.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Varre TODO o áudio disponível no aparelho via MediaStore — armazenamento interno e
 * cartões SD. Não percorre diretórios com `File.listFiles()`: o MediaStore é mais rápido,
 * não pede "todos os arquivos" e já entrega duração/álbum/capa embutida.
 *
 * MediaStore.Audio é indexado pelo sistema; arquivos recém-copiados podem demorar alguns
 * segundos para aparecer. O botão "Atualizar biblioteca" força uma nova varredura.
 */
class MediaStoreScanner(private val context: Context) {

    private val mutex = Mutex()

    suspend fun scan(): List<Track> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val byKey = LinkedHashMap<String, Track>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.getExternalVolumeNames(context).forEach { volume ->
                    runCatching { queryVolumeModern(volume) }
                        .getOrDefault(emptyList())
                        .forEach { byKey[it.key] = it }
                }
            } else {
                queryVolumeLegacy().forEach { byKey[it.key] = it }
            }
            byKey.values.toList()
        }
    }

    // ------------------------------------------------------------------ API 29+

    private fun queryVolumeModern(volume: String): List<Track> {
        val collection: Uri = MediaStore.Audio.Media.getContentUri(volume)
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.MediaColumns.DISPLAY_NAME,
        )
        val selection = "${MediaStore.Audio.Media.SIZE} > 0"
        val result = ArrayList<Track>()
        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            null,
        )?.use { c -> readModern(c, volume, collection, result) }
        return result
    }

    private fun readModern(
        c: Cursor,
        volume: String,
        collection: Uri,
        out: MutableList<Track>,
    ) {
        val idIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val albumIdIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val pathIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
        val mimeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
        val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val dateIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val trackIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
        val yearIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
        val nameIdx = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)

        while (c.moveToNext()) {
            val id = c.getLong(idIdx)
            val relativePath = (c.getString(pathIdx) ?: "").trim('/')
            val label = folderLabel(relativePath, volume)
            val track = Track(
                id = id,
                volume = volume,
                uri = ContentUris.withAppendedId(collection, id).toString(),
                title = c.getString(titleIdx).orEmpty().cleanUnknown(),
                artist = c.getString(artistIdx).orEmpty().cleanUnknown(),
                album = c.getString(albumIdx).orEmpty().cleanUnknown(),
                albumId = c.getLong(albumIdIdx),
                durationMs = c.getLong(durationIdx).coerceAtLeast(0),
                folderKey = "$volume|$relativePath",
                folderLabel = label,
                folderPath = folderPathLabel(relativePath, volume),
                mimeType = c.getString(mimeIdx).orEmpty(),
                sizeBytes = c.getLong(sizeIdx),
                dateAdded = c.getLong(dateIdx),
                trackNumber = (c.getInt(trackIdx) % 1000),
                year = c.getInt(yearIdx),
                displayName = c.getString(nameIdx).orEmpty(),
            )
            out += track
        }
    }

    // --------------------------------------------------------------- API 26–28

    private fun queryVolumeLegacy(): List<Track> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.MediaColumns.DISPLAY_NAME,
        )
        val result = ArrayList<Track>()
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.SIZE} > 0",
            null,
            null,
        )?.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val mimeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val trackIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)

            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                val data = c.getString(dataIdx).orEmpty()
                val relativePath = data.substringAfterStorageRoot().substringBeforeLast('/', "")
                val folderKey = "external|$relativePath"
                result += Track(
                    id = id,
                    volume = "external",
                    uri = ContentUris.withAppendedId(collection, id).toString(),
                    title = c.getString(titleIdx).orEmpty().cleanUnknown()
                        .ifBlank { data.substringAfterLast('/') },
                    artist = c.getString(artistIdx).orEmpty().cleanUnknown(),
                    album = c.getString(albumIdx).orEmpty().cleanUnknown(),
                    albumId = c.getLong(albumIdIdx),
                    durationMs = c.getLong(durationIdx).coerceAtLeast(0),
                    folderKey = folderKey,
                    folderLabel = folderLabel(relativePath, "external"),
                    folderPath = relativePath.ifBlank { "Armazenamento" },
                    mimeType = c.getString(mimeIdx).orEmpty(),
                    sizeBytes = c.getLong(sizeIdx),
                    dateAdded = c.getLong(dateIdx),
                    trackNumber = (c.getInt(trackIdx) % 1000),
                    year = c.getInt(yearIdx),
                    displayName = c.getString(nameIdx).orEmpty()
                        .ifBlank { data.substringAfterLast('/') },
                )
            }
        }
        return result
    }

    // ----------------------------------------------------------------- helpers

    private fun folderLabel(relativePath: String, volume: String): String {
        if (relativePath.isBlank()) return volumeName(volume)
        return relativePath.substringAfterLast('/').ifBlank { volumeName(volume) }
    }

    private fun folderPathLabel(relativePath: String, volume: String): String {
        if (relativePath.isBlank()) return volumeName(volume)
        val prefix = if (volume == MediaStore.VOLUME_EXTERNAL_PRIMARY || volume == "external") {
            ""
        } else {
            "Cartão SD · "
        }
        return prefix + relativePath
    }

    private fun volumeName(volume: String): String = when {
        volume == "external" -> "Armazenamento"
        volume == MediaStore.VOLUME_EXTERNAL_PRIMARY -> "Armazenamento interno"
        else -> "Cartão SD"
    }

    private fun String.cleanUnknown(): String =
        if (this == MediaStore.UNKNOWN_STRING || this == "<unknown>") "" else this.trim()

    private fun String.substringAfterStorageRoot(): String {
        val normalized = replace('\\', '/')
        val match = STORAGE_ROOT.find(normalized) ?: return normalized.trim('/')
        return normalized.substring(match.range.last + 1)
    }

    private companion object {
        val STORAGE_ROOT = Regex("^/(?:storage|sdcard)/[^/]+/")
    }
}
