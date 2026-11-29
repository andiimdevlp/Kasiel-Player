package com.kasiel.player.ui.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kasiel.player.BuildConfig
import com.kasiel.player.KasielApp
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.update.InstallOutcome
import com.kasiel.player.data.update.UpdateDownloadResult
import com.kasiel.player.data.update.UpdateDownloader
import com.kasiel.player.data.update.UpdateInfo
import com.kasiel.player.data.update.UpdateInstaller
import com.kasiel.player.data.update.UpdateNotifier
import com.kasiel.player.data.update.isNewerVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UpdateDownloadUi {
    data object Idle : UpdateDownloadUi
    data class Downloading(
        val downloaded: Long,
        val total: Long,
        val fraction: Float,
    ) : UpdateDownloadUi
    data object Ready : UpdateDownloadUi
    data class Failed(val message: String) : UpdateDownloadUi
}

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val checking: Boolean = false,
    val available: UpdateInfo? = null,
    val dismissed: Boolean = false,
    val showSheet: Boolean = false,
    val message: String? = null,
    val download: UpdateDownloadUi = UpdateDownloadUi.Idle,
) {
    val showBanner: Boolean
        get() = available != null && !dismissed
}

/**
 * Checks GitHub Releases at most once a day, shows an in-app banner and posts a
 * notification. Downloads and installs only after the user confirms.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as KasielApp).container
    private val prefs = container.prefs
    private val api = com.kasiel.player.data.update.UpdateApi()
    private val downloader = UpdateDownloader(application)
    private val installer = UpdateInstaller(application)

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var lastDownloadedFile: java.io.File? = null

    init {
        if (!BuildConfig.DEBUG) {
            viewModelScope.launch {
                val lastCheck = prefs.lastUpdateCheckAt()
                if (System.currentTimeMillis() - lastCheck >= CHECK_INTERVAL_MS) {
                    check(manual = false)
                }
            }
        }
    }

    fun check(manual: Boolean) {
        if (_state.value.checking) return
        viewModelScope.launch {
            _state.update { it.copy(checking = true, message = null) }
            val result = api.latestRelease()
            result.onSuccess { info ->
                if (info == null) {
                    _state.update {
                        it.copy(
                            checking = false,
                            available = null,
                            message = if (manual) "Nenhum release publicado ainda." else null,
                        )
                    }
                    return@onSuccess
                }
                if (isNewerVersion(info.version, BuildConfig.VERSION_NAME)) {
                    val dismissed = prefs.dismissedUpdate() == info.version
                    _state.update {
                        it.copy(
                            checking = false,
                            available = info,
                            dismissed = dismissed,
                            download = UpdateDownloadUi.Idle,
                            showSheet = it.showSheet || manual,
                            message = null,
                        )
                    }
                    prefs.setLastUpdateCheckAt(System.currentTimeMillis())
                    if (prefs.lastNotifiedUpdate() != info.version) {
                        withContext(Dispatchers.Main) {
                            UpdateNotifier.notify(getApplication<Application>(), info)
                        }
                        prefs.setLastNotifiedUpdate(info.version)
                    }
                } else {
                    _state.update {
                        it.copy(
                            checking = false,
                            available = null,
                            message = "Você está na versão mais recente (${BuildConfig.VERSION_NAME}).",
                        )
                    }
                    prefs.setLastUpdateCheckAt(System.currentTimeMillis())
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        checking = false,
                        message = if (manual) {
                            error.message ?: "Não foi possível verificar atualizações."
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    fun downloadAndInstall() {
        val info = _state.value.available ?: return
        if (_state.value.download is UpdateDownloadUi.Downloading) return
        if (!info.hasInstallableApk) {
            openReleasePage()
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    download = UpdateDownloadUi.Downloading(0, info.apk?.sizeBytes ?: 0, 0f),
                    message = null,
                )
            }
            val result = downloader.download(info) { downloaded, total ->
                val fraction = if (total > 0) {
                    (downloaded.toFloat() / total).coerceIn(0f, 1f)
                } else {
                    0f
                }
                _state.update { current ->
                    if (current.download is UpdateDownloadUi.Downloading) {
                        current.copy(
                            download = UpdateDownloadUi.Downloading(downloaded, total, fraction),
                        )
                    } else {
                        current
                    }
                }
            }
            when (result) {
                is UpdateDownloadResult.Ready -> {
                    lastDownloadedFile = result.file
                    _state.update { it.copy(download = UpdateDownloadUi.Ready) }
                    install(result.file)
                }
                is UpdateDownloadResult.SignatureMismatch -> {
                    lastDownloadedFile = null
                    _state.update {
                        it.copy(
                            download = UpdateDownloadUi.Failed("Assinatura diferente."),
                            message = "A atualização foi baixada, mas foi assinada com outra chave. " +
                                "Instale o APK manualmente pela página do release.",
                        )
                    }
                }
                is UpdateDownloadResult.Invalid -> {
                    _state.update {
                        it.copy(
                            download = UpdateDownloadUi.Failed(result.message),
                            message = result.message,
                        )
                    }
                }
                is UpdateDownloadResult.Failed -> {
                    _state.update {
                        it.copy(
                            download = UpdateDownloadUi.Failed(result.message),
                            message = result.message,
                        )
                    }
                }
                is UpdateDownloadResult.Downloading -> Unit
            }
        }
    }

    fun retryInstall() {
        val file = lastDownloadedFile ?: run {
            downloadAndInstall()
            return
        }
        install(file)
    }

    private fun install(file: java.io.File) {
        when (val outcome = installer.install(file)) {
            InstallOutcome.Started -> {
                _state.update {
                    it.copy(message = "Instalador aberto. Confirme a atualização no Android.")
                }
            }
            InstallOutcome.NeedsPermission -> {
                installer.openInstallPermissionSettings()
                _state.update {
                    it.copy(
                        message = "Permita “instalar apps desconhecidos” para o Kasiel Player e tente de novo.",
                    )
                }
            }
            is InstallOutcome.Failed -> {
                _state.update { it.copy(message = outcome.message) }
            }
        }
    }

    fun dismiss() {
        val version = _state.value.available?.version ?: return
        prefs.setDismissedUpdate(version)
        _state.update { it.copy(dismissed = true, showSheet = false) }
    }

    fun showSheet() {
        _state.update { it.copy(showSheet = true) }
    }

    fun hideSheet() {
        _state.update { it.copy(showSheet = false) }
    }

    fun openReleasePage() {
        val url = _state.value.available?.releaseUrl
            ?.takeIf { it.startsWith("https://github.com/") }
            ?: "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest"
        installer.openReleasePage(url)
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    companion object {
        private const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000

        fun factory(application: Application) = viewModelFactory {
            initializer { UpdateViewModel(application) }
        }
    }
}
