package com.kasiel.player.data.update

import com.kasiel.player.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the latest GitHub Release. The response is small (metadata only); the APK is
 * downloaded later only after the user confirms.
 */
class UpdateApi(
    private val userAgent: String = "KasielPlayer/${BuildConfig.VERSION_NAME}",
) {

    suspend fun latestRelease(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL("${BuildConfig.GITHUB_RELEASES_API}/latest").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            }
            try {
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = connection.inputStream.bufferedReader().use { reader ->
                            val buffer = CharArray(4096)
                            val builder = StringBuilder()
                            var total = 0
                            while (true) {
                                val read = reader.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > MAX_RESPONSE_CHARS) {
                                    throw IOException("Resposta do GitHub muito grande.")
                                }
                                builder.append(buffer, 0, read)
                            }
                            builder.toString()
                        }
                        UpdateParser.parseLatestRelease(body)
                            ?: throw IOException("Release sem versão válida.")
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> null
                    403 -> throw IOException("Limite de consultas do GitHub atingido. Tente mais tarde.")
                    else -> throw IOException("GitHub respondeu ${connection.responseCode}.")
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private companion object {
        const val MAX_RESPONSE_CHARS = 512 * 1024
    }
}
