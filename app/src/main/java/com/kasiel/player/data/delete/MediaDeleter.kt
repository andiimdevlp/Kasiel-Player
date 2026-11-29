package com.kasiel.player.data.delete

import android.content.ContentResolver
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.kasiel.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Exclusão de músicas do aparelho.
 *
 * Android 11+ (API 30): `MediaStore.createDeleteRequest` abre o diálogo do sistema onde o
 * usuário confirma a remoção. O app não precisa de "acesso a todos os arquivos".
 * Android 10 e anteriores: exclusão direta via ContentResolver (exige WRITE_EXTERNAL_STORAGE,
 * declarada no manifesto com maxSdkVersion=29 e pedida junto com a leitura).
 */
class MediaDeleter(private val context: Context) {

    val usesSystemConsent: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun createDeleteRequest(tracks: List<Track>): IntentSender? {
        if (!usesSystemConsent || tracks.isEmpty()) return null
        val uris = tracks.map { Uri.parse(it.uri) }
        return MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
    }

    /** Caminho legado (Android 8–10). Retorna quantas faixas foram removidas. */
    suspend fun deleteLegacy(tracks: List<Track>): Int = withContext(Dispatchers.IO) {
        var removed = 0
        tracks.forEach { track ->
            val deleted = runCatching {
                context.contentResolver.delete(Uri.parse(track.uri), null, null)
            }.getOrDefault(0)
            if (deleted > 0) removed++
        }
        removed
    }

    /** Verifica se a URI ainda existe (usado em testes). */
    fun exists(resolver: ContentResolver, uri: Uri): Boolean = runCatching {
        resolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)?.use {
            it.moveToFirst()
        } ?: false
    }.getOrDefault(false)
}
