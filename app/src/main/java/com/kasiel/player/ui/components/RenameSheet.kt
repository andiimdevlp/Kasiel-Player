package com.kasiel.player.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kasiel.player.data.model.Track
import com.kasiel.player.data.rename.FileName
import com.kasiel.player.ui.theme.KasielTheme

/**
 * Bottom sheet to rename the real file. The extension is shown separately and never edited.
 */
@Composable
fun RenameTrackSheet(
    track: Track,
    onDismiss: () -> Unit,
    onRename: (newDisplayName: String) -> Unit,
) {
    val colors = KasielTheme.colors
    val currentName = remember(track.key, track.displayName) {
        track.displayName.ifBlank {
            val extension = FileName.extensionForMime(track.mimeType)
            if (extension.isBlank()) track.displayTitle else "${track.displayTitle}.$extension"
        }
    }
    val extension = remember(currentName) { FileName.extension(currentName) }
    var name by remember(currentName) { mutableStateOf(FileName.baseName(currentName)) }
    var error by remember { mutableStateOf<FileName.RenameError?>(null) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun submit() {
        val validation = FileName.validate(currentName, name)
        error = validation
        if (validation == null) {
            onRename(FileName.withExtension(currentName, name.trim()))
        }
    }

    KasielSheet(onDismiss = onDismiss) {
        Column(Modifier.imePadding()) {
            Text(
                "Renomear arquivo",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                currentName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    singleLine = true,
                    label = { Text("Nome do arquivo") },
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
                if (extension.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        ".$extension",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Novo nome: ${FileName.withExtension(currentName, name.trim().ifBlank { "…" })}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when (error) {
                        FileName.RenameError.Empty -> "Digite um nome."
                        FileName.RenameError.Invalid -> "Use um nome sem / \\ : * ? \" < > |."
                        FileName.RenameError.TooLong -> "O nome é longo demais."
                        FileName.RenameError.Unchanged -> "Esse já é o nome atual."
                        null -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger,
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "O Android vai pedir confirmação para modificar o arquivo. O nome exibido na biblioteca " +
                    "também é atualizado; as tags internas do áudio não são reescritas.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                SecondaryButton("Cancelar", onDismiss)
                Spacer(Modifier.width(8.dp))
                PrimaryButton(
                    "Renomear",
                    onClick = { submit() },
                    enabled = name.isNotBlank() && name.trim() != FileName.baseName(currentName),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
