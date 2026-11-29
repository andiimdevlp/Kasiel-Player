package com.kasiel.player.data.rename

import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.kasiel.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface RenameResult {
    data class Success(val displayName: String) : RenameResult
    data class Failure(val message: String) : RenameResult
    data object NeedsConsent : RenameResult
}

/**
 * Renames the real file through MediaStore.
 *
 * Android 11+ requires the system write-consent dialog
 * (`MediaStore.createWriteRequest`) before another app's media can be modified.
 * Android 8–10 uses the WRITE_EXTERNAL_STORAGE permission declared for API <= 29.
 */
class MediaRenamer(private val context: Context) {

    val usesSystemConsent: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun createWriteRequest(track: Track): IntentSender? {
        if (!usesSystemConsent) return null
        return runCatching {
            MediaStore.createWriteRequest(
                context.contentResolver,
                listOf(Uri.parse(track.uri)),
            ).intentSender
        }.getOrNull()
    }

    suspend fun rename(track: Track, newDisplayName: String): RenameResult =
        withContext(Dispatchers.IO) {
            val title = FileName.baseName(newDisplayName)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, newDisplayName)
                put(MediaStore.Audio.Media.TITLE, title)
            }
            try {
                val rows = context.contentResolver.update(
                    Uri.parse(track.uri),
                    values,
                    null,
                    null,
                )
                if (rows > 0) {
                    // O MediaStore pode ajustar o nome se já existir outro arquivo igual.
                    val actual = context.contentResolver.query(
                        Uri.parse(track.uri),
                        arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                    RenameResult.Success(actual ?: newDisplayName)
                } else {
                    RenameResult.Failure("O Android não permitiu renomear este arquivo.")
                }
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                    RenameResult.NeedsConsent
                } else {
                    RenameResult.Failure(
                        "Sem permissão para renomear. Autorize a modificação e tente de novo.",
                    )
                }
            } catch (e: Exception) {
                RenameResult.Failure(e.message ?: "Não foi possível renomear o arquivo.")
            }
        }
}
