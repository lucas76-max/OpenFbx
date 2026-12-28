package fr.openfbx.ui.files

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.openfbx.core.data.dto.FileEntry
import fr.openfbx.ui.components.EmptyPane
import fr.openfbx.ui.components.ExpressiveFilterChip
import fr.openfbx.ui.components.ExpressiveSheet
import fr.openfbx.ui.components.ExpressiveTextField
import fr.openfbx.ui.components.FabAction
import fr.openfbx.ui.components.FabMenu
import fr.openfbx.ui.components.FloatingToolbar
import fr.openfbx.ui.components.InfoRow
import fr.openfbx.ui.components.InlineError
import fr.openfbx.ui.components.InlineNotice
import fr.openfbx.ui.components.LoadingPane
import fr.openfbx.ui.components.PillButton
import fr.openfbx.ui.components.ScreenScaffold
import fr.openfbx.ui.components.TonalIconButton
import fr.openfbx.ui.components.ToolbarAction
import fr.openfbx.ui.formatBytes
import fr.openfbx.ui.formatDateShort
import fr.openfbx.ui.formatTimestamp
import fr.openfbx.ui.theme.ShapeBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_UPLOAD_BYTES = 128 * 1024 * 1024

@Composable
fun FilesScreen(viewModel: FilesViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fabOpen by rememberSaveable { mutableStateOf(false) }
    var newFolderDialog by rememberSaveable { mutableStateOf(false) }
    var newFileDialog by rememberSaveable { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }
    var detailTarget by remember { mutableStateOf<FileEntry?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = displayName(context, uri) ?: "fichier"
            val bytes = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            when {
                bytes == null -> localError = "Impossible de lire « $name »."
                bytes.size > MAX_UPLOAD_BYTES -> localError =
                    "« $name » dépasse 128 Mo : envoyez-le depuis un ordinateur sur le disque de la Freebox."
                bytes.isEmpty() -> viewModel.createFile(name, "")
                else -> viewModel.upload(name, bytes)
            }
        }
    }

    val canEdit = !state.busy && !state.uploading
    val folderTitle = state.crumbs.lastOrNull() ?: "Fichiers"

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(title = "Fichiers", onRefresh = viewModel::refresh) {
            state.message?.let { InlineNotice(it) }
            state.error?.let { InlineError(it) { viewModel.refresh() } }
            localError?.let { InlineError(it) { localError = null } }

            if (state.uploading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Envoi en cours", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = state.uploadingName ?: "fichier",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(
                        progress = { state.uploadProgress ?: 0f },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Text(
                        text = "${((state.uploadProgress ?: 0f) * 100).toInt()} %",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Fil d'Ariane en chips : 12 dp → pilule pour le dossier courant.
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveFilterChip(
                    text = "Racine",
                    selected = state.isRoot,
                    onClick = { viewModel.open("") },
                )
                state.crumbs.forEachIndexed { index, label ->
                    ExpressiveFilterChip(
                        text = label,
                        selected = index == state.crumbs.lastIndex,
                        onClick = { viewModel.open(state.crumbs.take(index + 1).joinToString("/")) },
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${state.entries.size} élément(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Disque de la Freebox",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.loading) {
                LoadingPane("Lecture du dossier…")
                return@ScreenScaffold
            }

            if (state.entries.isEmpty()) {
                EmptyPane("Ce dossier est vide.")
                return@ScreenScaffold
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 6.dp),
            ) {
                state.entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    FileRow(
                        entry = entry,
                        enabled = canEdit,
                        onOpen = {
                            if (entry.isDir) viewModel.openEntry(entry) else detailTarget = entry
                        },
                        onDetails = { detailTarget = entry },
                        onRename = { renameTarget = entry },
                        onDelete = { deleteTarget = entry },
                    )
                }
            }
        }

        if (state.isRoot) {
            FabMenu(
                expanded = fabOpen,
                onToggle = { fabOpen = !fabOpen },
                onDismiss = { fabOpen = false },
                actions = listOf(
                    FabAction("Nouveau dossier", Icons.Filled.CreateNewFolder) {
                        fabOpen = false
                        newFolderDialog = true
                    },
                    FabAction("Nouveau fichier", Icons.Filled.NoteAdd) {
                        fabOpen = false
                        newFileDialog = true
                    },
                    FabAction("Envoyer un fichier", Icons.Filled.Upload) {
                        fabOpen = false
                        uploadLauncher.launch(arrayOf("*/*"))
                    },
                ),
            )
        } else {
            FloatingToolbar(
                title = folderTitle,
                actions = listOf(
                    ToolbarAction(Icons.AutoMirrored.Filled.ArrowBack, "Dossier parent", { viewModel.up() }, primary = true),
                    ToolbarAction(Icons.Filled.CreateNewFolder, "Nouveau dossier", { newFolderDialog = true }, enabled = canEdit),
                    ToolbarAction(Icons.Filled.NoteAdd, "Nouveau fichier", { newFileDialog = true }, enabled = canEdit),
                    ToolbarAction(Icons.Filled.Upload, "Envoyer un fichier", { uploadLauncher.launch(arrayOf("*/*")) }, enabled = canEdit),
                ),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            )
        }
    }

    if (newFolderDialog) {
        NameSheet(
            title = "Nouveau dossier",
            label = "Nom du dossier",
            initial = "",
            confirmLabel = "Créer",
            onDismiss = { newFolderDialog = false },
            onConfirm = { name ->
                newFolderDialog = false
                viewModel.createFolder(name)
            },
        )
    }

    if (newFileDialog) {
        NewFileSheet(
            onDismiss = { newFileDialog = false },
            onConfirm = { name, content ->
                newFileDialog = false
                viewModel.createFile(name, content)
            },
        )
    }

    renameTarget?.let { entry ->
        NameSheet(
            title = "Renommer",
            label = "Nouveau nom",
            initial = entry.displayName,
            confirmLabel = "Renommer",
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                renameTarget = null
                viewModel.rename(entry, name)
            },
        )
    }

    detailTarget?.let { entry ->
        ExpressiveSheet(onDismiss = { detailTarget = null }) {
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (entry.isDir) "Dossier" else "Fichier",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!entry.isDir) {
                InfoRow("Taille", formatBytes(entry.size))
            }
            InfoRow(
                "Modifié le",
                formatTimestamp(entry.mtime?.let { if (it > 10_000_000_000L) it / 1000 else it }),
            )
            PillButton(
                text = "Renommer",
                onClick = {
                    renameTarget = entry
                    detailTarget = null
                },
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                text = "Fermer",
                onClick = { detailTarget = null },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    deleteTarget?.let { entry ->
        ExpressiveSheet(onDismiss = { deleteTarget = null }) {
            Text(
                text = if (entry.isDir) "Supprimer ce dossier ?" else "Supprimer ce fichier ?",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(entry.displayName, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (entry.isDir) {
                    "Le dossier et tout son contenu seront effacés définitivement du disque de la Freebox."
                } else {
                    "Le fichier sera effacé définitivement du disque de la Freebox."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PillButton(
                text = "Supprimer",
                onClick = {
                    deleteTarget = null
                    viewModel.delete(entry)
                },
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { deleteTarget = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Annuler")
            }
        }
    }
}

private fun entryMtimeSeconds(entry: FileEntry): Long? =
    entry.mtime?.let { if (it > 10_000_000_000L) it / 1000 else it }

@Composable
private fun FileRow(
    entry: FileEntry,
    enabled: Boolean,
    onOpen: () -> Unit,
    onDetails: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeBadge(
            shapeKey = if (entry.isDir) "Cookie4Sided" else "Circle",
            icon = if (entry.isDir) Icons.Filled.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
            size = 42.dp,
            container = if (entry.isDir) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
            content = if (entry.isDir) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (entry.isDir) "Dossier" else listOfNotNull(
                    formatBytes(entry.size),
                    formatDateShort(entryMtimeSeconds(entry)),
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (entry.isDir) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(20.dp),
            )
        }
        Box {
            TonalIconButton(
                icon = Icons.Filled.MoreVert,
                contentDescription = "Actions",
                onClick = { menuOpen = true },
                enabled = enabled,
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Détails") },
                    onClick = {
                        menuOpen = false
                        onDetails()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Renommer") },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Supprimer") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun NameSheet(
    title: String,
    label: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }

    ExpressiveSheet(onDismiss = onDismiss) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        ExpressiveTextField(
            value = value,
            onValueChange = { value = it },
            label = label,
            modifier = Modifier.fillMaxWidth(),
        )
        PillButton(
            text = confirmLabel,
            onClick = { onConfirm(value.trim()) },
            enabled = value.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Annuler")
        }
    }
}

@Composable
private fun NewFileSheet(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    ExpressiveSheet(onDismiss = onDismiss) {
        Text("Nouveau fichier", style = MaterialTheme.typography.headlineSmall)
        ExpressiveTextField(
            value = name,
            onValueChange = { name = it },
            label = "Nom (ex. notes.txt)",
            modifier = Modifier.fillMaxWidth(),
        )
        ExpressiveTextField(
            value = content,
            onValueChange = { content = it },
            label = "Contenu (facultatif)",
            singleLine = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Le fichier est créé dans le dossier affiché.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PillButton(
            text = "Créer",
            onClick = { onConfirm(name.trim(), content) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Annuler")
        }
    }
}

/** Nom lisible d'un document choisi dans le sélecteur Android. */
private fun displayName(context: Context, uri: Uri): String? {
    val fromProvider = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()
    return fromProvider ?: uri.lastPathSegment?.substringAfterLast('/')
}
