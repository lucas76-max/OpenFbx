package fr.openfbx.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.openfbx.core.data.dto.ConnectionStatus
import fr.openfbx.ui.components.ConfirmDialog
import fr.openfbx.ui.components.EmptyPane
import fr.openfbx.ui.components.HeroCard
import fr.openfbx.ui.components.InfoRow
import fr.openfbx.ui.components.InlineError
import fr.openfbx.ui.components.InlineNotice
import fr.openfbx.ui.components.LoadingPane
import fr.openfbx.ui.components.PillButton
import fr.openfbx.ui.components.PillTone
import fr.openfbx.ui.components.ScreenScaffold
import fr.openfbx.ui.components.SectionCard
import fr.openfbx.ui.components.StatusPill
import fr.openfbx.ui.components.TonalStatTile
import fr.openfbx.ui.cpuTemperature
import fr.openfbx.ui.formatBytes
import fr.openfbx.ui.formatLinkSpeed
import fr.openfbx.ui.formatRate
import fr.openfbx.ui.formatUptime
import fr.openfbx.ui.humanMedia
import fr.openfbx.ui.theme.ShapeBadge
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    boxName: String,
    onOpenSystem: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenGraphs: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmReboot by rememberSaveable { mutableStateOf(false) }
    val samples = remember { mutableStateListOf<Long>() }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        while (true) {
            delay(5_000)
            viewModel.refreshLive()
        }
    }

    LaunchedEffect(state.connection?.rateDown) {
        val value = state.connection?.rateDown ?: return@LaunchedEffect
        samples.add(value)
        if (samples.size > 28) samples.removeAt(0)
    }

    ScreenScaffold(title = "Accueil", onRefresh = viewModel::refresh) {
        state.message?.let { message -> InlineNotice(message) }
        state.error?.let { message -> InlineError(message) { viewModel.refresh() } }

        if (state.loading) {
            LoadingPane("Connexion à la Freebox…")
            return@ScreenScaffold
        }

        val connection = state.connection
        if (connection == null) {
            EmptyPane("Débit indisponible pour l'instant.")
        } else {
            SpeedHero(connection = connection, samples = samples, onOpenGraphs = onOpenGraphs)
        }

        Spacer(Modifier.height(2.dp))

        // Carrousel multi-browse : trois tuiles de tailles et de tons différents.
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TonalStatTile(
                title = "Wi-Fi",
                value = "${state.accessPointEnabled}/${state.accessPointTotal}",
                caption = "points d'accès actifs",
                shapeKey = "Cookie9Sided",
                icon = Icons.Filled.Wifi,
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenWifi,
                modifier = Modifier.width(156.dp),
            )
            TonalStatTile(
                title = "Appareils",
                value = state.activeHosts.toString(),
                caption = "actifs sur le réseau",
                shapeKey = "Clover4Leaf",
                icon = Icons.Filled.Devices,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.width(156.dp),
            )
            TonalStatTile(
                title = "Freebox",
                value = state.system?.cpuTemperature()?.let { "%.0f°".format(it) } ?: "—",
                caption = "température CPU",
                shapeKey = "Flower",
                icon = Icons.Filled.Router,
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                content = MaterialTheme.colorScheme.onSurface,
                onClick = onOpenSystem,
                modifier = Modifier.width(156.dp),
            )
        }

        state.system?.let { system ->
            SectionCard(title = "Freebox") {
                InfoRow("Box", boxName)
                InfoRow("Modèle", system.boardName ?: system.mac)
                InfoRow("Firmware", system.firmwareVersion)
                InfoRow("Uptime", formatUptime(system.uptimeSeconds))
                InfoRow("Température CPU", system.cpuTemperature()?.let { "%.1f °C".format(it) } ?: "—")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                text = "Wi-Fi",
                onClick = onOpenWifi,
                filled = false,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = "Courbes",
                onClick = onOpenGraphs,
                filled = false,
                compact = true,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = "Système",
                onClick = onOpenSystem,
                filled = false,
                compact = true,
                modifier = Modifier.weight(1f),
            )
        }

        PillButton(
            text = if (state.rebooting) "Redémarrage…" else "Redémarrer la Freebox",
            onClick = { confirmReboot = true },
            icon = Icons.Filled.PowerSettingsNew,
            enabled = !state.rebooting,
            filled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (confirmReboot) {
        ConfirmDialog(
            title = "Redémarrer la Freebox ?",
            text = "La connexion Internet et le Wi-Fi seront coupés pendant environ deux minutes.",
            confirmLabel = "Redémarrer",
            onConfirm = viewModel::reboot,
            onDismiss = { confirmReboot = false },
        )
    }
}

/** Héros de l'Accueil : primaryContainer, coins 40 dp, Display Large et action dominante. */
@Composable
private fun SpeedHero(connection: ConnectionStatus, samples: List<Long>, onOpenGraphs: () -> Unit) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val rate = formatRate(connection.rateDown)
    val parts = rate.split(" ")
    val number = parts.firstOrNull() ?: rate
    val unit = parts.drop(1).joinToString(" ")

    HeroCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                StatusPill(
                    text = (if (connection.isUp) "Connectée" else "Hors ligne") + " · " + humanMedia(connection.media),
                    tone = if (connection.isUp) PillTone.POSITIVE else PillTone.NEGATIVE,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Débit descendant",
                    style = MaterialTheme.typography.labelLarge,
                    color = onContainer.copy(alpha = 0.80f),
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.displayLarge,
                        color = onContainer,
                        maxLines = 1,
                    )
                    if (unit.isNotBlank()) {
                        Text(
                            text = " $unit",
                            style = MaterialTheme.typography.titleLarge,
                            color = onContainer.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 9.dp),
                        )
                    }
                }
            }
            ShapeBadge(
                shapeKey = "VerySunny",
                icon = Icons.Filled.Download,
                size = 70.dp,
                container = MaterialTheme.colorScheme.primary,
                content = MaterialTheme.colorScheme.onPrimary,
            )
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = onContainer.copy(alpha = 0.80f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatRate(connection.rateUp)} montant",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.ShowChart,
                        contentDescription = null,
                        tint = onContainer.copy(alpha = 0.80f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "max ${formatLinkSpeed(connection.bandwidthDown)} ↓ · ${formatLinkSpeed(connection.bandwidthUp)} ↑",
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Sparkline(
                values = samples,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(width = 82.dp, height = 44.dp),
            )
        }

        PillButton(
            text = "Voir les courbes",
            onClick = onOpenGraphs,
            icon = Icons.Filled.ShowChart,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Sparkline(values: List<Long>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val maxValue = (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
        val stepX = size.width / (values.size - 1).toFloat()
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / maxValue) * size.height * 0.86f - size.height * 0.07f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 3f, cap = StrokeCap.Round))
        val lastX = size.width - stepX
        val lastY = size.height - ((values.lastOrNull() ?: 0L) / maxValue) * size.height * 0.86f - size.height * 0.07f
        if (lastX >= 0f) drawCircle(color = color, radius = 3.5f, center = Offset(lastX, lastY))
    }
}
