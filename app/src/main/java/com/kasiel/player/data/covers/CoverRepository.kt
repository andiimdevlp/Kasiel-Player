package com.kasiel.player.data.covers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.util.LruCache
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.prefs.AppPrefs
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

enum class CoverSource { Cache, Embedded, Internet }

sealed interface CoverOutcome {
    data class Ready(val bitmap: Bitmap, val source: CoverSource) : CoverOutcome
    data object NotFound : CoverOutcome
    data object NoNetwork : CoverOutcome
    data class Failed(val message: String) : CoverOutcome
}

/**
 * Gerencia as capas: arte embutida no arquivo, cache em disco e download da internet.
 *
 * As imagens ficam em `filesDir/covers` — nunca dentro da pasta de músicas. Assim o
 * Kasiel Player não cria arquivos ao lado das faixas nem duplica o áudio.
 */
class CoverRepository(
    private val context: Context,
    private val prefs: AppPrefs,
) {

    private val api = CoverApi()
    private val dir = File(context.filesDir, "covers")
    private val memory = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val attempted = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val embeddedTried = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val embeddedSemaphore = Semaphore(2)

    private val _updates = MutableStateFlow(0L)
    /** Muda quando uma capa entra/sai do cache; a lista recarrega as imagens visíveis. */
    val updates: StateFlow<Long> = _updates.asStateFlow()

    init {
        dir.mkdirs()
    }

    fun trackFile(track: Track): File = File(dir, "track_${safe(track.key)}.jpg")

    fun albumFile(track: Track): File? {
        if (track.albumId <= 0) return null
        return File(dir, "album_${safe(track.volume)}_${track.albumId}.jpg")
    }

    fun hasCachedCover(track: Track): Boolean =
        memory.get(track.key) != null || trackFile(track).exists() || albumFile(track)?.exists() == true

    /** Lê somente o que já está em memória/disco. Rápido, seguro para a lista. */
    suspend fun loadCached(track: Track): Bitmap? = withContext(Dispatchers.IO) {
        memory.get(track.key)?.let { return@withContext it }
        val cached = decodeFile(trackFile(track)) ?: decodeFile(albumFile(track))
        if (cached != null) {
            memory.put(track.key, cached)
            return@withContext cached
        }
        // Sem capa no cache: tenta a arte embutida no próprio MP3 (uma vez por faixa).
        if (!embeddedTried.add(track.key)) return@withContext null
        val embedded = embeddedSemaphore.withPermit { readEmbedded(track) }
            ?: return@withContext null
        persist(track, embedded, saveAlbum = true)
        embedded
    }

    /**
     * Garante uma capa para a faixa que está tocando: cache → arte embutida → internet
     * (se permitido). Uma tentativa de rede por faixa por sessão, a menos que [force].
     */
    suspend fun ensureCover(
        track: Track,
        allowNetwork: Boolean = prefs.autoCovers.value,
        force: Boolean = false,
    ): CoverOutcome = withContext(Dispatchers.IO) {
        loadCached(track)?.let { return@withContext CoverOutcome.Ready(it, CoverSource.Cache) }

        readEmbedded(track)?.let { bitmap ->
            persist(track, bitmap, saveAlbum = true)
            return@withContext CoverOutcome.Ready(bitmap, CoverSource.Embedded)
        }

        if (!allowNetwork) return@withContext CoverOutcome.NotFound
        if (!force && !attempted.add(track.key)) return@withContext CoverOutcome.NotFound
        if (!hasNetwork()) return@withContext CoverOutcome.NoNetwork

        val candidate = runCatching { api.findCover(track) }.getOrNull()
            ?: return@withContext CoverOutcome.NotFound
        val bytes = runCatching { api.download(candidate.imageUrl) }.getOrNull()
            ?: return@withContext CoverOutcome.Failed("Não foi possível baixar a imagem.")
        val bitmap = decodeBytes(bytes) ?: return@withContext CoverOutcome.Failed("Imagem inválida.")
        persist(track, bitmap, saveAlbum = true)
        _updates.value = SystemClock.elapsedRealtime()
        CoverOutcome.Ready(bitmap, CoverSource.Internet)
    }

    /** Busca manualmente (ignora a tentativa já feita na sessão). */
    suspend fun refreshFromInternet(track: Track): CoverOutcome =
        ensureCover(track, allowNetwork = true, force = true)

    suspend fun clearCache(): Int = withContext(Dispatchers.IO) {
        memory.evictAll()
        val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
        var removed = 0
        files.forEach { if (it.delete()) removed++ }
        attempted.clear()
        embeddedTried.clear()
        _updates.value = SystemClock.elapsedRealtime()
        removed
    }

    fun cacheSizeBytes(): Long {
        val files = dir.listFiles() ?: return 0
        return files.filter { it.isFile }.sumOf { it.length() }
    }

    // ------------------------------------------------------------------ interno

    private fun readEmbedded(track: Track): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(track.uri))
            val bytes = retriever.embeddedPicture ?: return null
            decodeBytes(bytes)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun persist(track: Track, bitmap: Bitmap, saveAlbum: Boolean) {
        runCatching {
            FileOutputStream(trackFile(track)).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            if (saveAlbum) {
                albumFile(track)?.let { file ->
                    if (!file.exists()) {
                        FileOutputStream(file).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                    }
                }
            }
            memory.put(track.key, bitmap)
        }
    }

    private fun decodeFile(file: File?): Bitmap? {
        if (file == null || !file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, TARGET_PX)
            }
            BitmapFactory.decodeFile(file.absolutePath, options)
        }.getOrNull()
    }

    private fun decodeBytes(bytes: ByteArray): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, TARGET_PX)
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()

    private fun sampleSizeFor(width: Int, height: Int, target: Int): Int {
        var sample = 1
        var largest = maxOf(width, height)
        while (largest / 2 >= target) {
            largest /= 2
            sample *= 2
        }
        return sample
    }

    private fun hasNetwork(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun safe(value: String): String =
        value.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(80)

    private companion object {
        const val TARGET_PX = 640
    }
}
