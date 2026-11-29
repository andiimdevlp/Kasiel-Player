package com.kasiel.player.data.covers

import com.kasiel.player.data.model.Track
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CoverCandidate(
    val imageUrl: String,
    val title: String,
    val artist: String,
    val album: String,
    val source: String,
)

/**
 * Busca capas em APIs públicas que NÃO exigem chave: iTunes Search e Deezer.
 * Nada de login, nada de chave no APK. Se as duas falharem, o app mantém a
 * impressão digital visual da faixa.
 */
class CoverApi(private val userAgent: String = "KasielPlayer/1.0 (Android)") {

    suspend fun findCover(track: Track): CoverCandidate? = withContext(Dispatchers.IO) {
        val candidates = ArrayList<CoverCandidate>()
        runCatching { searchITunes(track) }.getOrDefault(emptyList()).let(candidates::addAll)
        // Se o iTunes não deu um bom resultado, tenta o Deezer antes de desistir.
        if (CoverMatcher.best(candidates, track) == null) {
            runCatching { searchDeezer(track) }.getOrDefault(emptyList()).let(candidates::addAll)
        }
        CoverMatcher.best(candidates, track)
    }

    suspend fun download(url: String): ByteArray? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 16_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "image/*")
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val type = connection.contentType.orEmpty()
            if (!type.startsWith("image/", ignoreCase = true)) return@withContext null
            val length = connection.contentLengthLong
            if (length > MAX_IMAGE_BYTES) return@withContext null
            val buffer = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val chunk = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_IMAGE_BYTES) return@withContext null
                    buffer.write(chunk, 0, read)
                }
            }
            buffer.toByteArray()
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun searchITunes(track: Track): List<CoverCandidate> {
        val term = buildString {
            append(track.artist)
            if (track.artist.isNotBlank()) append(' ')
            append(track.title)
        }.trim()
        if (term.isEmpty()) return emptyList()
        val url = "https://itunes.apple.com/search?term=${encode(term)}" +
            "&entity=song&limit=12&country=BR"
        val body = getText(url) ?: return emptyList()
        val results: JSONArray = JSONObject(body).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<CoverCandidate>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val art = item.optString("artworkUrl100").takeIf { it.isNotBlank() } ?: continue
            out += CoverCandidate(
                imageUrl = upscaleITunesArtwork(art),
                title = item.optString("trackName"),
                artist = item.optString("artistName"),
                album = item.optString("collectionName"),
                source = "iTunes",
            )
        }
        return out
    }

    private fun searchDeezer(track: Track): List<CoverCandidate> {
        if (track.title.isBlank()) return emptyList()
        val query = buildString {
            append("track:\"")
            append(track.title)
            append('"')
            if (track.artist.isNotBlank()) {
                append(" artist:\"")
                append(track.artist)
                append('"')
            }
        }
        val url = "https://api.deezer.com/search?q=${encode(query)}&limit=12"
        val body = getText(url) ?: return emptyList()
        val data: JSONArray = JSONObject(body).optJSONArray("data") ?: return emptyList()
        val out = ArrayList<CoverCandidate>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val album = item.optJSONObject("album") ?: continue
            val art = album.optString("cover_xl").ifBlank { album.optString("cover_big") }
            if (art.isBlank()) continue
            out += CoverCandidate(
                imageUrl = art,
                title = item.optString("title"),
                artist = item.optJSONObject("artist")?.optString("name").orEmpty(),
                album = album.optString("title"),
                source = "Deezer",
            )
        }
        return out
    }

    private fun getText(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun upscaleITunesArtwork(url: String): String =
        url.replace(Regex("\\d+x\\d+bb\\.(jpg|png)"), "600x600bb.$1")

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private companion object {
        const val MAX_IMAGE_BYTES = 8L * 1024 * 1024
    }
}
