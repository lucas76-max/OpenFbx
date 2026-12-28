package fr.openfbx.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.openfbx.BuildConfig
import fr.openfbx.core.model.AccentPalette
import fr.openfbx.core.model.AppSettings
import fr.openfbx.core.model.ThemeMode
import fr.openfbx.ui.components.ConfirmDialog
import fr.openfbx.ui.components.ConnectedButtonGroup
import fr.openfbx.ui.components.EmptyPane
import fr.openfbx.ui.components.ExpressiveSheet
import fr.openfbx.ui.components.InfoRow
import fr.openfbx.ui.components.InlineError
import fr.openfbx.ui.components.InlineNotice
import fr.openfbx.ui.components.LoadingPane
import fr.openfbx.ui.components.PillButton
import fr.openfbx.ui.components.PillTone
import fr.openfbx.ui.components.ScreenScaffold
import fr.openfbx.ui.components.SectionCard
import fr.openfbx.ui.components.StatusPill
import fr.openfbx.ui.components.SwitchRow
import fr.openfbx.ui.permissionLabel
import fr.openfbx.ui.theme.MATERIAL_SHAPE_KEYS
import fr.openfbx.ui.theme.ShapeBadge
import fr.openfbx.ui.theme.expressiveShape
import fr.openfbx.ui.theme.swatch
import java.util.Locale

private val themeModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.OLED)
private val themeLabels = listOf("Auto", ThemeMode.LIGHT.label, ThemeMode.DARK.label, ThemeMode.OLED.label)

private fun themeCaption(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Suit le thème d'Android : clair ou sombre."
    ThemeMode.LIGHT -> "Surfaces tonales claires, primary au ton 40."
    ThemeMode.DARK -> "Surfaces sombres teintées, primary au ton 80."
    ThemeMode.OLED -> "Noir absolu, conteneurs de 5 à 15 % de clarté."
}

@Composable
fun SettingsScreen(
    onOpenLogs: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmForget by rememberSaveable { mutableStateOf(false) }
    var shapesOpen by rememberSaveable { mutableStateOf(false) }

    ScreenScaffold(title = "Réglages", onRefresh = viewModel::load) {
        state.message?.let { InlineNotice(it) }
        state.error?.let { InlineError(it) { viewModel.load() } }

        if (state.loading) {
            LoadingPane()
            return@ScreenScaffold
        }

        AppearanceCard(
            settings = state.settings,
            onThemeMode = viewModel::setThemeMode,
            onAccent = viewModel::setAccent,
            onDynamicColor = viewModel::setDynamicColor,
            onOpenShapes = { shapesOpen = true },
        )

        state.config?.let { config ->
            SectionCard(title = "Freebox") {
                InfoRow("Nom", config.displayName)
                InfoRow("Adresse", "${config.host}:${config.httpsPort}", mono = true)
                InfoRow("Version d'API", config.apiVersion ?: "v${config.apiMajor}")
                config.apiDomain?.let { InfoRow("Domaine distant", it, mono = true) }
                config.certFingerprint?.let { fingerprint ->
                    FingerprintBlock(fingerprint)
                }
            }
        }

        SectionCard(title = "Droits accordés") {
            if (state.permissions.isEmpty()) {
                EmptyPane("Aucun droit lisible pour l'instant.")
            } else {
                state.permissions.entries
                    .sortedBy { it.key }
                    .forEach { (key, granted) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                text = if (granted) "accordé" else "refusé",
                                tone = if (granted) PillTone.POSITIVE else PillTone.NEGATIVE,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(permissionLabel(key), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                Text(
                    "Ces droits se modifient dans Freebox OS → Paramètres → Gestion des accès.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(title = "Sécurité") {
            PillButton(
                text = "Oublier l'empreinte du certificat",
                onClick = viewModel::resetPin,
                enabled = !state.busy,
                filled = false,
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                text = "Oublier cette Freebox",
                onClick = { confirmForget = true },
                enabled = !state.busy,
                filled = false,
                compact = true,
                content = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard(title = "Journaux") {
            Text(
                "Toutes les requêtes envoyées à la Freebox, leurs erreurs et les événements de " +
                    "l'application sont conservés en mémoire (800 entrées).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PillButton(
                text = "Ouvrir les journaux",
                onClick = onOpenLogs,
                filled = false,
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard(title = "À propos") {
            InfoRow("Application", "OpenFbx")
            InfoRow("Version", BuildConfig.VERSION_NAME)
            InfoRow("API", "Freebox OS (locale)")
            InfoRow("Interface", "Material 3 Expressive")
            Text(
                "OpenFbx est un client non officiel. Il n'est ni édité ni soutenu par Free. " +
                    "Les fonctions disponibles dépendent du modèle de Freebox, du firmware et des droits " +
                    "accordés à l'application.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmForget) {
        ConfirmDialog(
            title = "Oublier la Freebox ?",
            text = "Le jeton d'appairage chiffré sera supprimé de ce téléphone et il faudra refaire " +
                "l'appairage (validation sur l'écran de la Freebox).",
            confirmLabel = "Oublier",
            onConfirm = viewModel::forgetBox,
            onDismiss = { confirmForget = false },
        )
    }

    if (shapesOpen) {
        ShapeLibrarySheet(onDismiss = { shapesOpen = false })
    }
}

@Composable
private fun AppearanceCard(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onAccent: (AccentPalette) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onOpenShapes: () -> Unit,
) {
    val modeIndex = themeModes.indexOf(settings.themeMode).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(shapeKey = "Cookie9Sided", icon = Icons.Filled.Palette, size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Apparence", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Thème, couleurs et formes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Thème", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                text = themeLabels[modeIndex],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ConnectedButtonGroup(
            options = themeLabels,
            selected = modeIndex,
            onSelect = { index -> onThemeMode(themeModes[index]) },
        )
        Text(
            text = themeCaption(settings.themeMode),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Palette", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                text = if (settings.dynamicColor) "Material You" else settings.accent.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AccentPalette.entries.forEach { palette ->
                PaletteSwatch(
                    palette = palette,
                    selected = settings.accent == palette && !settings.dynamicColor,
                    onClick = { onAccent(palette) },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (settings.dynamicColor) "Couleur active (Material You) : " else "Couleur active (primary) : ") +
                    activeColorHex(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SwitchRow(
            title = "Couleurs dynamiques",
            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                "Reprendre la palette de l'écran (Material You)"
            } else {
                "Nécessite Android 12 ou plus : la palette manuelle est utilisée"
            },
            checked = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            onCheckedChange = onDynamicColor,
        )

        PillButton(
            text = "Bibliothèque de formes (35)",
            onClick = onOpenShapes,
            icon = Icons.Filled.Category,
            filled = false,
            compact = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Les 35 formes M3 Expressive natives (MaterialShapes), en grille de 5 colonnes. */
@Composable
private fun ShapeLibrarySheet(onDismiss: () -> Unit) {
    ExpressiveSheet(onDismiss = onDismiss) {
        Text("Formes Material (35)", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Bibliothèque décorative M3 Expressive : chaque pastille est une MaterialShapes officielle de Material 3.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MATERIAL_SHAPE_KEYS.chunked(5).forEachIndexed { rowIndex, rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowKeys.forEach { key ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(expressiveShape(key))
                                .background(
                                    if ((rowIndex + key.length) % 3 == 0) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                ),
                        )
                        Text(
                            text = key.removeSuffix("Sided").removeSuffix("Leaf"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(5 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Couleur principale réellement appliquée, en hexadécimal (preuve visible du thème). */
@Composable
private fun activeColorHex(): String =
    String.format(Locale.FRANCE, "#%06X", MaterialTheme.colorScheme.primary.toArgb() and 0xFFFFFF)

@Composable
private fun FingerprintBlock(fingerprint: String) {
    val clipboard = LocalClipboardManager.current
    val formatted = formatFingerprint(fingerprint)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Empreinte du certificat",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        TextButton(onClick = { clipboard.setText(AnnotatedString(formatted)) }) {
            Text("Copier l'empreinte")
        }
        Text(
            "Toute autre empreinte est refusée : c'est ce qui protège contre une usurpation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** SHA-256 hexadécimal → paires séparées par deux-points, huit paires par ligne. */
private fun formatFingerprint(raw: String): String {
    val clean = raw.filter { it.isLetterOrDigit() }.uppercase()
    if (clean.length < 4) return raw
    return clean.chunked(2).chunked(8).joinToString("\n") { group -> group.joinToString(":") }
}

@Composable
private fun PaletteSwatch(
    palette: AccentPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(palette.swatch()),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Palette sélectionnée",
                    tint = Color(0xFF1B1026),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            palette.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(54.dp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
