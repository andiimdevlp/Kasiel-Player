package com.kasiel.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasiel.player.data.covers.CoverRepository
import com.kasiel.player.data.model.Playlist
import com.kasiel.player.data.model.ArtDisplayMode
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.model.VisualizerMode
import com.kasiel.player.playback.PlaybackState
import com.kasiel.player.playback.QueueItem
import com.kasiel.player.ui.theme.KasielTheme
import com.kasiel.player.util.formatCount
import com.kasiel.player.util.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasielSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = KasielTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.border),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
fun SheetHeader(title: String, subtitle: String? = null) {
    Text(
        title,
        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
        color = KasielTheme.colors.textPrimary,
    )
    if (subtitle != null) {
        Spacer(Modifier.height(3.dp))
        Text(
            subtitle,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = KasielTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
fun SheetAction(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    tint: Color = KasielTheme.colors.textPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(KasielTheme.colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                color = tint,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = KasielTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** Ações da faixa. Pode incluir "Remover da playlist" quando aberta de uma playlist. */
@Composable
fun TrackActionsSheet(
    track: Track,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit,
    onDownloadCover: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    val colors = KasielTheme.colors
    KasielSheet(onDismiss) {
        SheetHeader(track.displayTitle, "${track.displayArtist} · ${track.displayAlbum}")
        SheetAction(
            KasielIcons.Play,
            "Tocar em seguida",
            onPlayNext,
            subtitle = "Coloca esta faixa logo depois da atual",
        )
        SheetAction(
            KasielIcons.Queue,
            "Adicionar ao fim da fila",
            onAddToQueue,
        )
        SheetAction(
            KasielIcons.Playlist,
            "Adicionar à playlist",
            onAddToPlaylist,
            subtitle = "Sem sair do que está tocando",
        )
        SheetAction(
            if (isFavorite) KasielIcons.Heart else KasielIcons.HeartOutline,
            if (isFavorite) "Remover das Favoritas" else "Adicionar às Favoritas",
            onToggleFavorite,
            tint = if (isFavorite) colors.accent else colors.textPrimary,
        )
        SheetAction(
            KasielIcons.Edit,
            "Renomear arquivo",
            onRename,
            subtitle = "Corrige o nome no aparelho; a extensão é mantida",
        )
        SheetAction(
            KasielIcons.CloudDownload,
            "Baixar capa da internet",
            onDownloadCover,
            subtitle = if (track.artist.isBlank()) "Busca pelo título" else "iTunes e Deezer",
        )
        if (onRemoveFromPlaylist != null) {
            SheetAction(
                KasielIcons.Close,
                "Remover desta playlist",
                onRemoveFromPlaylist,
                tint = colors.danger,
            )
        }
        SheetAction(
            KasielIcons.Trash,
            "Excluir do aparelho",
            onDelete,
            subtitle = "Apaga o arquivo de áudio do celular",
            tint = colors.danger,
        )
    }
}

@Composable
fun AddToPlaylistSheet(
    track: Track,
    playlists: List<Playlist>,
    containing: Set<Long>,
    onDismiss: () -> Unit,
    onToggle: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
) {
    val colors = KasielTheme.colors
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    KasielSheet(onDismiss) {
        SheetHeader("Adicionar à playlist", track.displayTitle)
        if (playlists.isEmpty() && !creating) {
            Text(
                "Você ainda não tem playlists. Crie a primeira e a faixa atual entra nela.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))
        }
        LazyColumn(
            modifier = Modifier.heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                val has = playlist.id in containing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggle(playlist.id) }
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (playlist.isFavorites) colors.accentSoft else colors.surfaceMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (playlist.isFavorites) KasielIcons.Heart else KasielIcons.Playlist,
                            null,
                            tint = if (playlist.isFavorites) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            playlist.name,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            formatCount(playlist.trackCount, "faixa", "faixas"),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (has) colors.accent else Color.Transparent)
                            .then(
                                if (has) Modifier else Modifier.clip(CircleShape),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (has) {
                            Icon(KasielIcons.Check, "Já está na playlist", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                        } else {
                            Icon(KasielIcons.Plus, "Adicionar", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (creating) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                placeholder = { Text("Nome da nova playlist") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Cancelar", { creating = false; newName = "" })
                PrimaryButton(
                    "Criar e adicionar",
                    onClick = {
                        val name = newName.trim()
                        if (name.isNotEmpty()) {
                            onCreatePlaylist(name)
                            creating = false
                            newName = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { creating = true }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KasielIcons.Plus, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Nova playlist",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    color = colors.accent,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Playlists guardam apenas a referência da faixa. O arquivo de áudio continua único no aparelho.",
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
        )
    }
}

@Composable
fun QueueSheet(
    playback: PlaybackState,
    trackLookup: (String) -> Track?,
    coverRepo: CoverRepository,
    coverVersion: Long,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleShuffle: () -> Unit,
) {
    val colors = KasielTheme.colors
    KasielSheet(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SheetHeaderText("Fila", formatCount(playback.queue.size, "faixa", "faixas"))
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (playback.shuffleEnabled) colors.accent else colors.surfaceMuted,
                contentColor = if (playback.shuffleEnabled) colors.onAccent else colors.textPrimary,
                onClick = onToggleShuffle,
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(KasielIcons.Shuffle, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Aleatório", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (playback.queue.isEmpty()) {
            Text(
                "A fila está vazia. Toque em uma música para começar.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = 20.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(playback.queue) { index, item ->
                    val current = index == playback.queueIndex
                    QueueRow(
                        item = item,
                        track = trackLookup(item.key),
                        coverRepo = coverRepo,
                        coverVersion = coverVersion,
                        current = current,
                        onClick = { onJump(index) },
                        onRemove = { onRemove(index) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onClear) {
                Text("Limpar fila", color = colors.danger)
            }
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItem,
    track: Track?,
    coverRepo: CoverRepository,
    coverVersion: Long,
    current: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = KasielTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (track != null) {
            val cover = rememberCoverBitmap(coverRepo, track, coverVersion)
            TrackArt(track, cover, size = 38.dp, corner = 8.dp)
        } else {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KasielIcons.MusicNote, null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title.ifBlank { "Faixa" },
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                color = if (current) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                item.artist.ifBlank { "—" },
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (current) {
            Icon(KasielIcons.Equalizer, "Tocando", tint = colors.accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        KasielIconButton(
            icon = KasielIcons.Close,
            contentDescription = "Remover da fila",
            onClick = onRemove,
            size = 32.dp,
            tint = colors.textTertiary,
        )
    }
}

/** Cabeçalho dentro de sheets que precisam de Row (sem espaçador extra). */
@Composable
private fun SheetHeaderText(title: String, subtitle: String?) {
    Text(
        title,
        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
        color = KasielTheme.colors.textPrimary,
    )
    if (subtitle != null) {
        Text(
            subtitle,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = KasielTheme.colors.textSecondary,
        )
    }
}

@Composable
fun StyleSheet(
    current: VisualizerMode,
    artMode: ArtDisplayMode,
    onArtModeSelect: (ArtDisplayMode) -> Unit,
    onSelect: (VisualizerMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = KasielTheme.colors
    KasielSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
        SheetHeader("Estilo do player", "O palco e o visualizador ficam fixos para todas as faixas.")

        Text(
            "VISUALIZAÇÃO",
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
            letterSpacing = 1.sp,
        )
        ArtDisplayMode.entries.forEach { mode ->
            val selected = mode == artMode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onArtModeSelect(mode) }
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.accent else colors.surfaceMuted),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when (mode) {
                            ArtDisplayMode.Cover -> KasielIcons.MusicNote
                            ArtDisplayMode.Visualizer -> KasielIcons.Equalizer
                            ArtDisplayMode.CoverWithVisualizer -> KasielIcons.Layers
                        },
                        null,
                        tint = if (selected) colors.onAccent else colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        mode.label,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = if (selected) colors.accent else colors.textPrimary,
                    )
                    Text(
                        when (mode) {
                            ArtDisplayMode.Cover -> "Só a capa, sem animação"
                            ArtDisplayMode.Visualizer -> "Barras ao vivo com o ícone no centro"
                            ArtDisplayMode.CoverWithVisualizer -> "Miniatura da capa no centro e FFT ao redor"
                        },
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (selected) {
                    Icon(KasielIcons.Check, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "VISUALIZADOR",
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
            letterSpacing = 1.sp,
        )
        VisualizerMode.entries.forEach { mode ->
            val selected = mode == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(mode) }
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.accent else colors.surfaceMuted),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KasielIcons.Equalizer,
                        null,
                        tint = if (selected) colors.onAccent else colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        mode.label,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        color = if (selected) colors.accent else colors.textPrimary,
                    )
                    Text(
                        mode.description(),
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (selected) {
                    Icon(KasielIcons.Check, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
        }
    }
}

private fun VisualizerMode.description(): String = when (this) {
    VisualizerMode.Auto -> "Segue o perfil da faixa (graves, agudos ou mix)"
    VisualizerMode.Bass -> "Barras quentes em destaque na base"
    VisualizerMode.Treble -> "Ripples frios em destaque no topo"
    VisualizerMode.Mix -> "Espectro completo, sem exagero"
    VisualizerMode.Off -> "Mostra só a capa, sem animação"
}

@Composable
fun CreatePlaylistSheet(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    KasielSheet(onDismiss) {
        SheetHeader("Nova playlist", "Você pode adicionar a faixa atual agora mesmo.")
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            placeholder = { Text("Nome da playlist") },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            label = "Criar playlist",
            onClick = {
                val trimmed = name.trim()
                if (trimmed.isNotEmpty()) {
                    onCreate(trimmed)
                    onDismiss()
                }
            },
            enabled = name.isNotBlank(),
        )
    }
}

@Composable
fun ConfirmDeleteDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = KasielTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text("Excluir do aparelho?") },
        text = {
            Text(
                "“${track.displayTitle}” será apagada do armazenamento do celular. " +
                    "O Android vai pedir sua confirmação. Essa ação não pode ser desfeita.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Excluir", color = colors.danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textSecondary)
            }
        },
    )
}

@Composable
fun DeleteQueuedDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = KasielTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text("Excluir músicas do aparelho?") },
        text = {
            Text(
                "$count músicas serão apagadas do armazenamento do celular. " +
                    "As playlists que apontam para elas serão limpas automaticamente.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Excluir", color = colors.danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textSecondary)
            }
        },
    )
}
