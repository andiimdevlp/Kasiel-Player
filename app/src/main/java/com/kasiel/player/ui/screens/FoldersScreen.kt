package com.kasiel.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.data.model.MusicFolder
import com.kasiel.player.ui.LibraryUiState
import com.kasiel.player.ui.components.EmptyState
import com.kasiel.player.ui.components.KasielIcons
import com.kasiel.player.ui.components.PrimaryButton
import com.kasiel.player.ui.components.SecondaryButton
import com.kasiel.player.ui.theme.KasielDimens
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.formatBytes
import com.kasiel.player.util.formatCount

@Composable
fun FoldersScreen(
    state: LibraryUiState,
    contentPadding: PaddingValues,
    onToggleFolder: (String, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    val colors = KasielTheme.colors
    val selectedCount = state.folders.count { it.key in state.selectedFolders }
    val visibleCount = state.tracks.size

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
    ) {
        Column(
            Modifier.padding(
                start = KasielDimens.screenPadding,
                end = KasielDimens.screenPadding,
                top = 10.dp,
            ),
        ) {
            Text("Pastas", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(
                "$selectedCount de ${state.folders.size} pastas marcadas · $visibleCount faixas na biblioteca",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceMuted)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KasielIcons.Folder, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "A busca é feita em todo o armazenamento. Marque aqui só as pastas que são de música — " +
                        "as de sons do sistema entram desmarcadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Marcar todas", onSelectAll)
                SecondaryButton("Desmarcar todas", onSelectNone)
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!state.permissionGranted) {
            EmptyState(
                icon = KasielIcons.Folder,
                title = "Sem acesso ao armazenamento",
                body = "Permita a leitura de áudio para o Kasiel Player listar as pastas do aparelho.",
                actionLabel = "Permitir acesso",
                onAction = onRequestPermission,
                modifier = Modifier.weight(1f),
            )
        } else if (state.folders.isEmpty()) {
            EmptyState(
                icon = KasielIcons.Folder,
                title = "Nenhuma pasta com áudio",
                body = "Copie músicas para o celular e atualize a biblioteca para vê-las aqui.",
                actionLabel = "Atualizar biblioteca",
                onAction = onRefresh,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = KasielDimens.screenPadding,
                    end = KasielDimens.screenPadding,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(state.folders, key = { it.key }) { folder ->
                    FolderRow(
                        folder = folder,
                        checked = folder.key in state.selectedFolders,
                        onCheckedChange = { onToggleFolder(folder.key, it) },
                    )
                }
                item {
                    Text(
                        "Pastas novas aparecem marcadas automaticamente na próxima atualização. " +
                            "Desmarcar uma pasta não apaga nenhum arquivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRow(
    folder: MusicFolder,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = KasielTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f)),
        onClick = { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (checked) colors.accentSoft else colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KasielIcons.Folder,
                    null,
                    tint = if (checked) colors.accent else colors.textTertiary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (folder.path.isNotBlank() && folder.path != folder.label) {
                    Text(
                        folder.path,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${formatCount(folder.trackCount, "faixa", "faixas")} · ${formatBytes(folder.totalBytes)}",
                    fontSize = 10.5.sp,
                    color = colors.textTertiary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onAccent,
                    checkedTrackColor = colors.accent,
                    uncheckedThumbColor = colors.textTertiary,
                    uncheckedTrackColor = colors.surfaceMuted,
                    uncheckedBorderColor = colors.border,
                ),
            )
        }
    }
}
