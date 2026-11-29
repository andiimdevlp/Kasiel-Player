package com.kasiel.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.BuildConfig
import com.kasiel.player.data.model.ThemeMode
import com.kasiel.player.data.model.VisualizerMode
import com.kasiel.player.ui.CoverTaskState
import com.kasiel.player.ui.LibraryUiState
import com.kasiel.player.ui.components.KasielCard
import com.kasiel.player.ui.components.KasielClickableValue
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.PrimaryButton
import com.kasiel.player.ui.components.SecondaryButton
import com.kasiel.player.ui.components.SectionTitle
import com.kasiel.player.ui.components.SegmentedControl
import com.kasiel.player.ui.components.SettingsClickRow
import com.kasiel.player.ui.components.SettingsSwitchRow
import com.kasiel.player.ui.components.UpdateStatusLine
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.ui.update.UpdateDownloadUi
import com.kasiel.player.ui.update.UpdateUiState
import com.kasiel.player.util.formatBytes
import com.kasiel.player.util.formatCount

@Composable
fun SettingsScreen(
    state: LibraryUiState,
    themeMode: ThemeMode,
    visualizerMode: VisualizerMode,
    autoCovers: Boolean,
    coverBytes: Long,
    coverTask: CoverTaskState,
    notificationsGranted: Boolean,
    updateState: UpdateUiState,
    contentPadding: PaddingValues,
    onThemeChange: (ThemeMode) -> Unit,
    onVisualizerClick: () -> Unit,
    onAutoCoversChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onOpenFolders: () -> Unit,
    onFetchMissingCovers: () -> Unit,
    onClearCovers: () -> Unit,
    onRequestPermission: () -> Unit,
    onRequestNotifications: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
) {
    val colors = KasielTheme.colors
    val libraryBytes = state.folders.sumOf { it.totalBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KasielDimens.screenPadding),
    ) {
        Spacer(Modifier.height(10.dp))
        Text("Ajustes", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Text(
            "Leve, local e sem conta.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(20.dp))

        SectionTitle("Aparência")
        Spacer(Modifier.height(8.dp))
        KasielCard {
            SegmentedControl(
                options = ThemeMode.entries,
                selected = themeMode,
                label = { it.label },
                onSelect = onThemeChange,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "O tema escuro é um cinza meia-noite (#171A20), não preto puro. " +
                    "O sistema segue o modo do Android.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Reprodução")
        Spacer(Modifier.height(8.dp))
        KasielCard(contentPadding = 12.dp) {
            SettingsClickRow(
                title = "Visualizador",
                subtitle = visualizerMode.label + " · FFT sem pedir microfone",
                onClick = onVisualizerClick,
                leading = KasielIcons.Equalizer,
            )
            SettingsClickRow(
                title = "Notificações do player",
                subtitle = if (notificationsGranted) "Concedidas" else "Toque para permitir os controles na barra",
                onClick = onRequestNotifications,
                leading = KasielIcons.MusicNote,
                trailing = {
                    Text(
                        if (notificationsGranted) "Ativo" else "Permitir",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (notificationsGranted) colors.textSecondary else colors.accent,
                    )
                },
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Capas")
        Spacer(Modifier.height(8.dp))
        KasielCard(contentPadding = 12.dp) {
            SettingsSwitchRow(
                title = "Baixar capas automaticamente",
                subtitle = "Busca no iTunes e no Deezer quando uma música começa",
                checked = autoCovers,
                onCheckedChange = onAutoCoversChange,
                leading = KasielIcons.CloudDownload,
            )
            if (coverTask.running) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = {
                        if (coverTask.total == 0) 0f else coverTask.done.toFloat() / coverTask.total
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = colors.accent,
                    trackColor = colors.surfaceMuted,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Buscando ${coverTask.done}/${coverTask.total} · ${coverTask.found} encontrada(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            } else {
                KasielClickableValue(
                    title = "Buscar capas faltantes",
                    value = "Até 30",
                    onClick = onFetchMissingCovers,
                    leading = KasielIcons.Search,
                )
            }
            KasielClickableValue(
                title = "Limpar capas baixadas",
                value = formatBytes(coverBytes),
                onClick = onClearCovers,
                leading = KasielIcons.Trash,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Biblioteca")
        Spacer(Modifier.height(8.dp))
        KasielCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBlock("Faixas", state.allCount.toString(), Modifier.weight(1f))
                StatBlock("Pastas", state.folders.size.toString(), Modifier.weight(1f))
                StatBlock("Áudio", formatBytes(libraryBytes), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Atualizar", onRefresh, icon = KasielIcons.Refresh)
                SecondaryButton("Pastas de música", onOpenFolders, icon = KasielIcons.Folder)
            }
            if (!state.permissionGranted) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Permitir acesso às músicas", onRequestPermission)
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Armazenamento e privacidade")
        Spacer(Modifier.height(8.dp))
        KasielCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    KasielIcons.MusicNote,
                    null,
                    tint = if (state.permissionGranted) colors.accent else colors.danger,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    if (state.permissionGranted) "Acesso às músicas concedido" else "Acesso às músicas pendente",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "O app lê somente metadados de áudio pelo MediaStore. Nada é enviado para servidores. " +
                    "Para excluir uma música, o Android mostra um diálogo de confirmação do sistema — " +
                    "o Kasiel Player não pede “acesso a todos os arquivos”.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Atualizações")
        Spacer(Modifier.height(8.dp))
        KasielCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Versão instalada",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        updateState.currentVersion,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                }
                if (updateState.checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent,
                    )
                } else {
                    UpdateStatusLine(
                        availableVersion = updateState.available?.version,
                        checking = false,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    "Verificar agora",
                    onCheckUpdates,
                    icon = KasielIcons.Refresh,
                )
                if (updateState.available != null) {
                    PrimaryButton(
                        "Ver detalhes",
                        onOpenUpdateSheet,
                        icon = KasielIcons.Download,
                    )
                }
            }
            if (updateState.download is UpdateDownloadUi.Downloading) {
                val download = updateState.download
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { download.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = colors.accent,
                    trackColor = colors.surfaceMuted,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Baixando ${(download.fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            if (updateState.message != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Consulta o GitHub Releases no máximo uma vez por dia. O download é verificado " +
                    "por SHA-256 e pela assinatura do app antes de abrir o instalador.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Sobre")
        Spacer(Modifier.height(8.dp))
        KasielCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    com.kasiel.player.ui.components.MiniWavePlaceholder(Modifier.fillMaxSize())
                }
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(
                        "Kasiel Player",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        "Versão ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Player de música local para Android. Capas via iTunes Search API e Deezer. " +
                    "Ícones desenhados no projeto. Sem anúncios, sem conta, sem nuvem.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun StatBlock(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = KasielTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
