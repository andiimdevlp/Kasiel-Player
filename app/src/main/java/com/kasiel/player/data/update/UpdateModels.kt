package com.kasiel.player.data.update

import java.io.File

data class UpdateAsset(
    val name: String,
    val url: String,
    val sizeBytes: Long,
)

data class UpdateInfo(
    val tag: String,
    val version: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    val publishedAt: String,
    val apk: UpdateAsset?,
    val checksum: UpdateAsset?,
) {
    val hasInstallableApk: Boolean get() = apk != null
}

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
    data class Downloading(val downloaded: Long, val total: Long) : UpdateDownloadResult
    data class Ready(val file: File, val info: UpdateInfo) : UpdateDownloadResult
    data class SignatureMismatch(val file: File) : UpdateDownloadResult
    data class Invalid(val message: String) : UpdateDownloadResult
    data class Failed(val message: String) : UpdateDownloadResult
}

sealed interface InstallOutcome {
    data object Started : InstallOutcome
    data object NeedsPermission : InstallOutcome
    data class Failed(val message: String) : InstallOutcome
}
