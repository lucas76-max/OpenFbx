package fr.openfbx.ui.downloads

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.openfbx.core.data.dto.DownloadTask
import fr.openfbx.ui.components.EmptyPane
import fr.openfbx.ui.components.ExpressiveFilterChip
import fr.openfbx.ui.components.ExpressiveSheet
import fr.openfbx.ui.components.ExpressiveTextField
import fr.openfbx.ui.components.FolderPickerDialog
import fr.openfbx.ui.components.InlineError
import fr.openfbx.ui.components.InlineNotice
import fr.openfbx.ui.components.LoadingPane
import fr.openfbx.ui.components.PillButton
import fr.openfbx.ui.components.PillTone
import fr.openfbx.ui.components.ScreenScaffold
import fr.openfbx.ui.components.StatusPill
import fr.openfbx.ui.components.TonalIconButton
import fr.openfbx.ui.downloadStatusLabel
import fr.openfbx.ui.formatBytes
import fr.openfbx.ui.formatEta
import fr.openfbx.ui.formatRate
import fr.openfbx.ui.theme.ShapeBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val DOWNLOAD_FILTERS = listOf("Tous", "En cours", "En attente", "Partagés")

@Composable
fun DownloadsScreen(viewModel: DownloadsViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var addDialog by rememberSaveable { mutableStateOf(false) }
    var splitOpen by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(0) }
    var pendingTorrent by remember { mutableStateOf<TorrentProposal?>(null) }
    var removeTarget by remember { mutableStateOf<DownloadTask?>(null) }

    val torrentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = displayName(context, uri) ?: "fichier.torrent"
            val bytes = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            }
            pendingTorrent = if (bytes == null) TorrentProposal(name, null) else TorrentProposal(name, bytes)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3_000)
            viewModel.refresh(silent = true)
        }
    }

    ScreenScaffold(title = "Téléchargements", onRefresh = { viewModel.refresh() }) {
        state.message?.let { InlineNotice(it) }
        state.error?.let { InlineError(it) { viewModel.refresh() } }

        MeterCard(state)

        // Split button : action principale « Ajouter » + menu secondaire (lien ou .torrent).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = "Ajouter un téléchargement",
                onClick = { addDialog = true },
                icon = Icons.Filled.Add,
                modifier = Modifier.weight(1f),
            )
            Box {
                TonalIconButton(
                    icon = Icons.Filled.ExpandMore,
                    contentDescription = "Autres façons d'ajouter",
                    onClick = { splitOpen = true },
                )
                DropdownMenu(
                    expanded = splitOpen,
                    onDismissRequest = { splitOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Lien ou magnet") },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        onClick = {
                            splitOpen = false
                            addDialog = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Fichier .torrent") },
                        leadingIcon = { Icon(Icons.Filled.AttachFile, contentDescription = null) },
                        enabled = !state.uploading,
                        onClick = {
                            splitOpen = false
                            torrentLauncher.launch(arrayOf("application/x-bittorrent", "application/octet-stream", "*/*"))
                        },
                    )
                }
            }
        }

        // Chips de filtre : 12 dp → pilule pleine avec coche.
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DOWNLOAD_FILTERS.forEachIndexed { index, label ->
                ExpressiveFilterChip(
                    text = label,
                    selected = filter == index,
                    onClick = { filter = index },
                )
            }
        }

        if (state.uploading) {
            InlineNotice("Envoi de « ${state.uploadingName ?: "torrent"} » vers la Freebox…")
        }

        if (state.loading) {
            LoadingPane("Lecture de la file de téléchargement…")
            return@ScreenScaffold
        }

        val tasks = state.tasks.filterBy(filter)
        if (tasks.isEmpty()) {
            EmptyPane(
                if (state.tasks.isEmpty()) "Aucun téléchargement dans la file de la Freebox."
                else "Aucun téléchargement pour ce filtre.",
            )
        }

        tasks.forEach { task ->
            DownloadCard(
                task = task,
                busy = state.busy,
                onPause = { viewModel.pause(task) },
                onResume = { viewModel.resume(task) },
                onRetry = { viewModel.retry(task) },
                onRemove = { removeTarget = task },
            )
        }
    }

    if (addDialog) {
        AddDownloadSheet(
            onDismiss = { addDialog = false },
            onConfirm = { url, directory ->
                addDialog = false
                viewModel.add(url, directory)
            },
        )
    }

    pendingTorrent?.let { proposal ->
        TorrentSheet(
            proposal = proposal,
            onDismiss = { pendingTorrent = null },
            onConfirm = { directory ->
                val bytes = proposal.content
                pendingTorrent = null
                if (bytes != null) viewModel.addTorrent(proposal.name, bytes, directory)
            },
        )
    }

    removeTarget?.let { task ->
        RemoveDownloadSheet(
            task = task,
            onDismiss = { removeTarget = null },
            onRemove = { eraseFiles ->
                removeTarget = null
                viewModel.remove(task, eraseFiles)
            },
        )
    }
}

private fun List<DownloadTask>.filterBy(filter: Int): List<DownloadTask> = when (filter) {
    1 -> filter { it.isRunning }
    2 -> filter { it.status == "queued" || it.isPaused }
    3 -> filter { (it.txBytes ?: 0L) > 0L }
    else -> this
}

private data class TorrentProposal(val name: String, val content: ByteArray?)

@Composable
private fun MeterCard(state: DownloadsUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(
                shapeKey = "Cookie9Sided",
                icon = Icons.Filled.Download,
                size = 46.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Débit descendant",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = formatRate(state.rateDown),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(
                text = "${state.runningCount} en cours",
                tone = if (state.runningCount > 0) PillTone.POSITIVE else PillTone.NEUTRAL,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Montant ${formatRate(state.rateUp)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Partagé ${formatBytes(state.uploaded)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DownloadCard(
    task: DownloadTask,
    busy: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(
                shapeKey = if (task.isFinished) "Circle" else "Cookie7Sided",
                icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceContainerHighest,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.name ?: "Téléchargement ${task.id}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        task.typeLabel,
                        task.queuePos?.takeIf { it > 0 }?.let { "position $it" },
                    ).joinToString(" · ").ifBlank { "téléchargement" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val progress = task.progress
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Text(
                text = "${(progress * 100).toInt()} % · ${formatBytes(task.rxBytes)} / ${formatBytes(task.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Text(
                text = "Taille en cours d'estimation",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val transfer = buildList {
            if ((task.rxRate ?: 0L) > 0) add("${formatRate(task.rxRate)} ↓")
            if ((task.txRate ?: 0L) > 0) add("${formatRate(task.txRate)} ↑")
            if ((task.eta ?: 0L) > 0) add("reste ${formatEta(task.eta)}")
        }
        if (transfer.isNotEmpty()) {
            Text(
                text = transfer.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Envoi cumulé : c'est le total partagé depuis le début, pas le débit instantané.
        val uploaded = task.txBytes ?: 0L
        if (uploaded > 0L) {
            val ratio = (task.size ?: 0L).takeIf { it > 0L }
                ?.let { size -> String.format(Locale.FRANCE, "%.2f", uploaded.toDouble() / size) }
            Text(
                text = buildString {
                    append("Partagé : ")
                    append(formatBytes(uploaded))
                    if (ratio != null) {
                        append(" · ratio ")
                        append(ratio)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        task.errorText?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val active = task.isRunning && !task.isPaused
            if (active) {
                TonalIconButton(
                    icon = Icons.Filled.Pause,
                    contentDescription = "Mettre en pause",
                    onClick = onPause,
                    enabled = !busy,
                )
            } else if (!task.isFinished) {
                TonalIconButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDescription = "Relancer",
                    onClick = onResume,
                    enabled = !busy,
                    filled = true,
                )
            }
            if (task.isFailed) {
                Spacer(Modifier.width(6.dp))
                TonalIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = "Réessayer",
                    onClick = onRetry,
                    enabled = !busy,
                )
            }
            Spacer(Modifier.width(10.dp))
            StatusPill(text = downloadStatusLabel(task.status), tone = statusTone(task))
            Spacer(Modifier.weight(1f))
            TonalIconButton(
                icon = Icons.Filled.Delete,
                contentDescription = "Retirer le téléchargement",
                onClick = onRemove,
                enabled = !busy,
            )
        }
    }
}

private fun statusTone(task: DownloadTask): PillTone = when {
    task.isFailed -> PillTone.NEGATIVE
    task.isFinished || task.isRunning -> PillTone.POSITIVE
    else -> PillTone.NEUTRAL
}

@Composable
private fun FolderChoiceRow(directory: String?, onPick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = directory ?: "Dossier par défaut de la Freebox",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onPick) { Text("Choisir") }
    }
}

@Composable
private fun AddDownloadSheet(
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var directory by remember { mutableStateOf<String?>(null) }
    var pickFolder by remember { mutableStateOf(false) }

    ExpressiveSheet(onDismiss = onDismiss) {
        Text("Ajouter un téléchargement", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Lien HTTP, FTP ou magnet. Le téléchargement est effectué par la Freebox, même application fermée.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExpressiveTextField(
            value = url,
            onValueChange = { url = it },
            label = "Lien",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        FolderChoiceRow(directory = directory, onPick = { pickFolder = true })
        PillButton(
            text = "Lancer",
            onClick = { onConfirm(url.trim(), directory) },
            enabled = url.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Annuler")
        }
    }

    if (pickFolder) {
        FolderPickerDialog(
            initialPath = directory.orEmpty(),
            onDismiss = { pickFolder = false },
            onSelect = { chosen ->
                directory = chosen.ifBlank { null }
                pickFolder = false
            },
        )
    }
}

@Composable
private fun TorrentSheet(
    proposal: TorrentProposal,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var directory by remember { mutableStateOf<String?>(null) }
    var pickFolder by remember { mutableStateOf(false) }

    ExpressiveSheet(onDismiss = onDismiss) {
        Text("Ajouter ce torrent", style = MaterialTheme.typography.headlineSmall)
        Text(
            proposal.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (proposal.content == null) {
            Text(
                "Ce fichier n'a pas pu être lu. Choisissez-le à nouveau depuis le sélecteur Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        FolderChoiceRow(directory = directory, onPick = { pickFolder = true })
        PillButton(
            text = "Envoyer",
            onClick = { onConfirm(directory) },
            enabled = proposal.content != null,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Annuler")
        }
    }

    if (pickFolder) {
        FolderPickerDialog(
            initialPath = directory.orEmpty(),
            onDismiss = { pickFolder = false },
            onSelect = { chosen ->
                directory = chosen.ifBlank { null }
                pickFolder = false
            },
        )
    }
}

@Composable
private fun RemoveDownloadSheet(
    task: DownloadTask,
    onDismiss: () -> Unit,
    onRemove: (Boolean) -> Unit,
) {
    ExpressiveSheet(onDismiss = onDismiss) {
        Text("Retirer ce téléchargement ?", style = MaterialTheme.typography.headlineSmall)
        Text(task.name ?: "Téléchargement ${task.id}", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Retirer la tâche laisse les fichiers sur le disque de la Freebox. Les supprimer les efface définitivement.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PillButton(
            text = "Retirer la tâche",
            onClick = { onRemove(false) },
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
        PillButton(
            text = "Supprimer les fichiers",
            onClick = { onRemove(true) },
            container = MaterialTheme.colorScheme.errorContainer,
            content = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Annuler")
        }
    }
}

private fun displayName(context: Context, uri: Uri): String? {
    val fromProvider = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
    return fromProvider ?: uri.lastPathSegment?.substringAfterLast('/')
}
