package com.kasiel.player.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.kasiel.player.data.model.Playlist

/**
 * Banco de playlists e favoritos.
 *
 * Regra de ouro do Kasiel Player: playlists guardam somente a CHAVE LÓGICA da faixa
 * (`track_key`, formato "volume:id"). Nenhuma linha copia o arquivo de áudio, o path
 * ou os bytes. Por isso adicionar a mesma música em dez playlists continua ocupando
 * exatamente um arquivo no aparelho.
 *
 * A chave primária composta (playlist_id, track_key) garante que nem a mesma playlist
 * aceite a faixa duas vezes.
 */
class PlaylistDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PLAYLISTS (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_TRACKS (
                playlist_id INTEGER NOT NULL,
                track_key TEXT NOT NULL,
                added_at INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, track_key),
                FOREIGN KEY (playlist_id) REFERENCES $TABLE_PLAYLISTS(_id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_pt_media ON $TABLE_TRACKS(track_key)")
        db.execSQL(
            """
            CREATE TABLE $TABLE_FAVORITES (
                track_key TEXT PRIMARY KEY,
                added_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_OVERRIDES (
                track_key TEXT PRIMARY KEY,
                display_name TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_OVERRIDES (
                    track_key TEXT PRIMARY KEY,
                    display_name TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    // ---------------------------------------------------------------- playlists

    @Synchronized
    fun playlists(): List<Playlist> {
        val counts = trackCounts()
        val result = ArrayList<Playlist>()
        readableDatabase.query(
            TABLE_PLAYLISTS,
            arrayOf("_id", "name", "created_at"),
            null,
            null,
            null,
            null,
            "created_at ASC",
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow("_id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val createdIdx = c.getColumnIndexOrThrow("created_at")
            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                result += Playlist(
                    id = id,
                    name = c.getString(nameIdx),
                    trackCount = counts[id] ?: 0,
                    createdAt = c.getLong(createdIdx),
                )
            }
        }
        return result
    }

    @Synchronized
    fun createPlaylist(rawName: String): Long? {
        val name = rawName.trim().take(60)
        if (name.isEmpty()) return null
        val values = ContentValues().apply {
            put("name", name)
            put("created_at", System.currentTimeMillis())
        }
        val id = writableDatabase.insertWithOnConflict(
            TABLE_PLAYLISTS, null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
        return if (id == -1L) null else id
    }

    @Synchronized
    fun renamePlaylist(id: Long, rawName: String): Boolean {
        val name = rawName.trim().take(60)
        if (name.isEmpty()) return false
        val values = ContentValues().apply { put("name", name) }
        val rows = writableDatabase.update(
            TABLE_PLAYLISTS, values, "_id = ?", arrayOf(id.toString()),
        )
        return rows > 0
    }

    @Synchronized
    fun deletePlaylist(id: Long): Boolean {
        val rows = writableDatabase.delete(TABLE_PLAYLISTS, "_id = ?", arrayOf(id.toString()))
        return rows > 0
    }

    @Synchronized
    fun playlistName(id: Long): String? {
        readableDatabase.query(
            TABLE_PLAYLISTS, arrayOf("name"), "_id = ?", arrayOf(id.toString()),
            null, null, null,
        ).use { c -> return if (c.moveToFirst()) c.getString(0) else null }
    }

    // ----------------------------------------------------------------- faixas

    /**
     * Adiciona a chave da faixa à playlist. Não copia arquivo nem duplica a referência.
     * @return true se a faixa entrou agora; false se já estava na playlist.
     */
    @Synchronized
    fun addTrack(playlistId: Long, trackKey: String): Boolean {
        val values = ContentValues().apply {
            put("playlist_id", playlistId)
            put("track_key", trackKey)
            put("added_at", System.currentTimeMillis())
        }
        val row = writableDatabase.insertWithOnConflict(
            TABLE_TRACKS, null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
        return row != -1L
    }

    @Synchronized
    fun removeTrack(playlistId: Long, trackKey: String): Boolean {
        val rows = writableDatabase.delete(
            TABLE_TRACKS,
            "playlist_id = ? AND track_key = ?",
            arrayOf(playlistId.toString(), trackKey),
        )
        return rows > 0
    }

    @Synchronized
    fun playlistTrackKeys(playlistId: Long): List<String> {
        val keys = ArrayList<String>()
        readableDatabase.query(
            TABLE_TRACKS,
            arrayOf("track_key"),
            "playlist_id = ?",
            arrayOf(playlistId.toString()),
            null,
            null,
            "added_at ASC",
        ).use { c ->
            while (c.moveToNext()) keys += c.getString(0)
        }
        return keys
    }

    @Synchronized
    fun playlistsContaining(trackKey: String): Set<Long> {
        val ids = HashSet<Long>()
        readableDatabase.query(
            TABLE_TRACKS,
            arrayOf("playlist_id"),
            "track_key = ?",
            arrayOf(trackKey),
            null,
            null,
            null,
        ).use { c ->
            while (c.moveToNext()) ids += c.getLong(0)
        }
        return ids
    }

    @Synchronized
    fun trackCounts(): Map<Long, Int> {
        val counts = HashMap<Long, Int>()
        readableDatabase.rawQuery(
            "SELECT playlist_id, COUNT(*) FROM $TABLE_TRACKS GROUP BY playlist_id",
            null,
        ).use { c ->
            while (c.moveToNext()) counts[c.getLong(0)] = c.getInt(1)
        }
        return counts
    }

    // -------------------------------------------------------------- favoritos

    @Synchronized
    fun favoriteKeys(): List<String> {
        val keys = ArrayList<String>()
        readableDatabase.query(
            TABLE_FAVORITES, arrayOf("track_key"), null, null, null, null, "added_at DESC",
        ).use { c -> while (c.moveToNext()) keys += c.getString(0) }
        return keys
    }

    @Synchronized
    fun isFavorite(trackKey: String): Boolean {
        readableDatabase.query(
            TABLE_FAVORITES, arrayOf("track_key"), "track_key = ?", arrayOf(trackKey),
            null, null, null,
        ).use { return it.moveToFirst() }
    }

    /** @return novo estado (true = favorita). */
    @Synchronized
    fun toggleFavorite(trackKey: String): Boolean {
        if (isFavorite(trackKey)) {
            writableDatabase.delete(TABLE_FAVORITES, "track_key = ?", arrayOf(trackKey))
            return false
        }
        val values = ContentValues().apply {
            put("track_key", trackKey)
            put("added_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            TABLE_FAVORITES, null, values, SQLiteDatabase.CONFLICT_IGNORE,
        )
        return true
    }

    // ------------------------------------------------------------- manutenção

    /**
     * O MediaStore não deixa reescrever o TITLE de um áudio (ele deriva das tags).
     * Guardamos o nome escolhido localmente para a biblioteca exibir o novo nome
     * depois de renomear o arquivo.
     */
    @Synchronized
    fun setTrackOverride(trackKey: String, displayName: String) {
        val values = ContentValues().apply {
            put("track_key", trackKey)
            put("display_name", displayName)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_OVERRIDES, null, values, SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    @Synchronized
    fun trackOverrides(): Map<String, String> {
        val overrides = HashMap<String, String>()
        readableDatabase.query(
            TABLE_OVERRIDES, arrayOf("track_key", "display_name"), null, null, null, null, null,
        ).use { c ->
            while (c.moveToNext()) overrides[c.getString(0)] = c.getString(1)
        }
        return overrides
    }

    /**
     * Remove referências a faixas que não existem mais no aparelho (por exemplo, depois
     * de uma exclusão feita em outro app ou pelo próprio Kasiel Player).
     */
    @Synchronized
    fun cleanupMissing(validKeys: Set<String>): Int {
        if (validKeys.isEmpty()) return 0
        val stale = HashSet<String>()
        val all = HashSet<String>()
        readableDatabase.rawQuery(
            "SELECT track_key FROM $TABLE_TRACKS " +
                "UNION SELECT track_key FROM $TABLE_FAVORITES " +
                "UNION SELECT track_key FROM $TABLE_OVERRIDES",
            null,
        ).use { c -> while (c.moveToNext()) all += c.getString(0) }
        all.forEach { if (it !in validKeys) stale += it }
        if (stale.isEmpty()) return 0
        var removed = 0
        writableDatabase.beginTransaction()
        try {
            stale.chunked(400).forEach { chunk ->
                val args = chunk.toTypedArray()
                val placeholders = chunk.joinToString(",") { "?" }
                removed += writableDatabase.delete(
                    TABLE_TRACKS,
                    "track_key IN ($placeholders)",
                    args,
                )
                writableDatabase.delete(
                    TABLE_FAVORITES,
                    "track_key IN ($placeholders)",
                    args,
                )
                writableDatabase.delete(
                    TABLE_OVERRIDES,
                    "track_key IN ($placeholders)",
                    args,
                )
            }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
        return removed
    }

    private companion object {
        const val DB_NAME = "kasiel_player.db"
        const val DB_VERSION = 2
        const val TABLE_PLAYLISTS = "playlists"
        const val TABLE_TRACKS = "playlist_tracks"
        const val TABLE_FAVORITES = "favorites"
        const val TABLE_OVERRIDES = "track_overrides"
    }
}
