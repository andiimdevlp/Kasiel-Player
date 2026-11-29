package com.kasiel.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kasiel.player.BuildConfig
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.ui.update.UpdateDownloadUi
import com.kasiel.player.ui.update.UpdateUiState
import com.kasiel.player.util.formatBytes
import java.util.Locale

@Composable
fun UpdateBanner(
    version: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.accentSoft,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Nova versão $version disponível",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    "Toque para ver as novidades e atualizar",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Text(
                "Atualizar",
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(4.dp))
            KasielIconButton(
                KasielIcons.Close,
                "Dispensar aviso de atualização",
                onDismiss,
                size = 30.dp,
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
fun UpdateSheet(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onOpenRelease: () -> Unit,
    onDismissVersion: () -> Unit,
) {
    val colors = KasielTheme.colors
    val info = state.available
    KasielSheet(onDismiss = onDismiss) {
        when {
            info == null && state.checking -> {
                SheetHeader("Verificando atualizações", "Consultando o GitHub Releases...")
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = colors.accent,
                        trackColor = colors.surfaceMuted,
                    )
                }
            }
            info == null -> {
                SheetHeader("Atualizações", "Não foi possível verificar agora.")
                Text(
                    state.message ?: "Tente novamente em instantes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Fechar", onDismiss)
            }
            else -> {
                SheetHeader(
                    "Atualização disponível",
                    "Versão ${info.version} · instalada ${BuildConfig.VERSION_NAME}",
                )
                if (info.notes.isNotBlank()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceMuted)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        Text(
                            info.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                when (val download = state.download) {
                    is UpdateDownloadUi.Downloading -> {
                        LinearProgressIndicator(
                            progress = { download.fraction },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.surfaceMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Baixando ${(download.fraction * 100).toInt()}% · " +
                                "${formatBytes(download.downloaded)} de ${formatBytes(download.total)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    is UpdateDownloadUi.Ready -> {
                        Text(
                            "APK baixado e verificado. Confirme a instalação no Android.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            "Abrir instalador",
                            onRetryInstall,
                            icon = KasielIcons.Download,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    is UpdateDownloadUi.Failed -> {
                        Text(
                            download.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            "Tentar de novo",
                            onDownload,
                            icon = KasielIcons.Download,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    UpdateDownloadUi.Idle -> {
                        PrimaryButton(
                            if (info.hasInstallableApk) "Baixar e instalar" else "Abrir página do release",
                            if (info.hasInstallableApk) onDownload else onOpenRelease,
                            icon = KasielIcons.Download,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onOpenRelease) {
                    Text("Ver no GitHub", color = colors.accent)
                }
                if (state.message != null) {
                    Text(
                        state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Text(
                    "O APK é verificado pelo SHA-256 do release e pela assinatura do app antes de abrir o instalador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismissVersion) {
                    Text("Agora não", color = colors.textSecondary)
                }
            }
        }
    }
}


@Composable
fun UpdateStatusLine(
    availableVersion: String?,
    checking: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = KasielTheme.colors
    val text = when {
        checking -> "Verificando no GitHub..."
        availableVersion != null -> "Nova versão $availableVersion disponível"
        else -> "Nenhuma atualização disponível"
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (availableVersion != null) colors.accent else colors.treble),
        )
        Spacer(Modifier.width(7.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
