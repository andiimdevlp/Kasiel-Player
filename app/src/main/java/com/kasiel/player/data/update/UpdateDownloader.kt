package com.kasiel.player.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.kasiel.player.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Downloads a release APK and verifies it before handing it to the installer:
 * SHA-256 from the release's SHA256SUMS.txt, package name, versionCode and signer certificate.
 */
class UpdateDownloader(private val context: Context) {

    suspend fun download(
        info: UpdateInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        val apkAsset = info.apk
            ?: return@withContext UpdateDownloadResult.Invalid("Este release não tem um APK para instalar.")
        val checksumAsset = info.checksum
            ?: return@withContext UpdateDownloadResult.Invalid("Este release não publicou o arquivo de checksum.")
        if (!UpdateParser.isTrustedDownloadUrl(apkAsset.url) ||
            !UpdateParser.isTrustedDownloadUrl(checksumAsset.url)
        ) {
            return@withContext UpdateDownloadResult.Invalid("O release aponta para um endereço não confiável.")
        }

        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        directory.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        val file = File(directory, "kasiel-${info.version}.apk")
        val partial = File(directory, "kasiel-${info.version}.part")

        try {
            val checksumText = fetchText(checksumAsset.url)
                ?: return@withContext UpdateDownloadResult.Failed("Não foi possível baixar o checksum.")
            val expected = UpdateParser.parseChecksum(checksumText, apkAsset.name)
                ?: return@withContext UpdateDownloadResult.Invalid("Checksum do APK não encontrado.")

            downloadTo(partial, apkAsset.url, apkAsset.sizeBytes, onProgress)

            val actual = sha256(partial)
            if (!MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray())) {
                partial.delete()
                return@withContext UpdateDownloadResult.Invalid(
                    "O checksum do APK não confere. O download foi descartado.",
                )
            }
            if (!partial.renameTo(file)) {
                partial.copyTo(file, overwrite = true)
                partial.delete()
            }

            validate(file, info)
        } catch (e: Exception) {
            partial.delete()
            if (file.exists() && file.length() == 0L) file.delete()
            UpdateDownloadResult.Failed(e.message ?: "Falha ao baixar a atualização.")
        }
    }

    private fun validate(file: File, info: UpdateInfo): UpdateDownloadResult {
        val flags = packageFlags()
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return UpdateDownloadResult.Invalid("O arquivo baixado não é um APK válido.")
        if (archive.packageName != context.packageName) {
            return UpdateDownloadResult.Invalid("O APK baixado é de outro aplicativo.")
        }
        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archive)
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            return UpdateDownloadResult.Invalid("O APK baixado não é mais novo que a versão instalada.")
        }
        val installed = runCatching {
            context.packageManager.getPackageInfo(context.packageName, flags)
        }.getOrNull() ?: return UpdateDownloadResult.Failed("Não foi possível ler a versão instalada.")

        val installedSigners = signerDigests(installed)
        val archiveSigners = signerDigests(archive)
        if (installedSigners.isEmpty() || archiveSigners.isEmpty() ||
            installedSigners.intersect(archiveSigners).isEmpty()
        ) {
            file.delete()
            return UpdateDownloadResult.SignatureMismatch(file)
        }
        return UpdateDownloadResult.Ready(file, info)
    }

    private fun downloadTo(
        target: File,
        url: String,
        expectedSize: Long,
        onProgress: (Long, Long) -> Unit,
    ) {
        val connection = openTrustedConnection(url, "application/octet-stream")
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Download respondeu ${connection.responseCode}.")
            }
            val contentLength = connection.contentLengthLong.takeIf { it > 0 } ?: expectedSize
            if (contentLength > MAX_APK_BYTES) throw IOException("APK maior que o limite de segurança.")
            var downloaded = 0L
            onProgress(0L, contentLength)
            FileOutputStream(target).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) throw IOException("APK maior que o limite de segurança.")
                        output.write(buffer, 0, read)
                        onProgress(downloaded, contentLength)
                    }
                }
            }
            if (downloaded <= 0L) throw IOException("Download vazio.")
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchText(url: String): String? {
        val connection = openTrustedConnection(url, "text/plain")
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                connection.inputStream.bufferedReader().use { reader ->
                    val builder = StringBuilder()
                    val buffer = CharArray(2048)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read <= 0) break
                        if (builder.length + read > MAX_CHECKSUM_CHARS) break
                        builder.append(buffer, 0, read)
                    }
                    builder.toString()
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun openTrustedConnection(url: String, accept: String): HttpURLConnection {
        var current = url
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateParser.isTrustedDownloadUrl(current)) {
                throw IOException("Endereço de download não confiável.")
            }
            val connection = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "KasielPlayer/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", accept)
            }
            when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> return connection
                in 300..399 -> {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Redirecionamento sem destino.")
                    connection.disconnect()
                    current = URI(current).resolve(location).toString()
                }
                else -> {
                    val code = connection.responseCode
                    connection.disconnect()
                    throw IOException("Download respondeu $code.")
                }
            }
        }
        throw IOException("Muitos redirecionamentos no download.")
    }

    private fun signerDigests(packageInfo: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.signingInfo?.apkContentsSigners.orEmpty()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.signatures.orEmpty()
        }
        return signatures.mapTo(HashSet()) { signature -> sha256(signature.toByteArray()) }
    }

    private fun packageFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

    private fun ByteArray.toHex(): String =
        joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        const val MAX_REDIRECTS = 5
        const val MAX_APK_BYTES = 50L * 1024 * 1024
        const val MAX_CHECKSUM_CHARS = 64 * 1024
    }
}
