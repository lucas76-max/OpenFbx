package fr.openfbx.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import fr.openfbx.core.model.AccentPalette

/**
 * Teintes de base de chaque palette d'accent.
 *
 * Les rôles Material 3 (primary, containers, tertiary, neutres) sont dérivés par
 * tons autour de la teinte choisie, comme dans le prototype Material 3 Expressive :
 * primary au ton 40 en clair et 80 en sombre, conteneurs 90 (clair) et 30 (sombre),
 * neutres légèrement teintés, tertiary décalé de +60°.
 */
internal data class AccentHue(val hue: Float, val chroma: Float)

internal fun AccentPalette.hue(): AccentHue = when (this) {
    AccentPalette.VIOLET -> AccentHue(268f, 0.48f)
    AccentPalette.INDIGO -> AccentHue(242f, 0.46f)
    AccentPalette.BLEU -> AccentHue(210f, 0.48f)
    AccentPalette.TURQUOISE -> AccentHue(184f, 0.44f)
    AccentPalette.VERT -> AccentHue(142f, 0.42f)
    AccentPalette.AMBRE -> AccentHue(45f, 0.50f)
    AccentPalette.ROSE -> AccentHue(336f, 0.46f)
    AccentPalette.ROUGE -> AccentHue(8f, 0.48f)
}

/** Couleur d'aperçu (pastille de la section Palette) : le `primary` du mode sombre. */
fun AccentPalette.swatch(): Color = darkAccent(this).primary

private fun wrap(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color =
    Color.hsl(hue = wrap(hue), saturation = saturation.coerceIn(0f, 1f), lightness = lightness.coerceIn(0f, 1f))

// --------------------------------------------------------------------- schémas

private fun lightAccent(palette: AccentPalette): ColorScheme {
    val h = palette.hue().hue
    return lightColorScheme(
        primary = hsl(h, 0.48f, 0.40f),
        onPrimary = hsl(h, 1.00f, 0.99f),
        primaryContainer = hsl(h, 0.52f, 0.90f),
        onPrimaryContainer = hsl(h, 0.44f, 0.18f),
        inversePrimary = hsl(h, 0.48f, 0.78f),
        secondary = hsl(h, 0.16f, 0.42f),
        onSecondary = Color.White,
        secondaryContainer = hsl(h, 0.18f, 0.92f),
        onSecondaryContainer = hsl(h, 0.14f, 0.18f),
        tertiary = hsl(h + 60f, 0.24f, 0.42f),
        onTertiary = Color.White,
        tertiaryContainer = hsl(h + 60f, 0.30f, 0.90f),
        onTertiaryContainer = hsl(h + 60f, 0.26f, 0.18f),
        background = hsl(268f, 0.05f, 0.98f),
        onBackground = hsl(268f, 0.08f, 0.11f),
        surface = hsl(268f, 0.05f, 0.98f),
        onSurface = hsl(268f, 0.08f, 0.11f),
        surfaceVariant = hsl(268f, 0.06f, 0.90f),
        onSurfaceVariant = hsl(268f, 0.06f, 0.30f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = hsl(268f, 0.05f, 0.96f),
        surfaceContainer = hsl(268f, 0.05f, 0.94f),
        surfaceContainerHigh = hsl(268f, 0.06f, 0.92f),
        surfaceContainerHighest = hsl(268f, 0.06f, 0.90f),
        surfaceBright = hsl(268f, 0.05f, 0.98f),
        surfaceDim = hsl(268f, 0.05f, 0.88f),
        outline = hsl(268f, 0.05f, 0.50f),
        outlineVariant = hsl(268f, 0.06f, 0.80f),
        inverseSurface = hsl(268f, 0.08f, 0.16f),
        inverseOnSurface = hsl(268f, 0.06f, 0.94f),
        error = hsl(6f, 0.66f, 0.42f),
        onError = Color.White,
        errorContainer = hsl(6f, 0.70f, 0.92f),
        onErrorContainer = hsl(6f, 0.60f, 0.20f),
        scrim = Color.Black,
    )
}

private fun darkAccent(palette: AccentPalette, oled: Boolean = false): ColorScheme {
    val h = palette.hue().hue
    val low = if (oled) hsl(268f, 0.06f, 0.05f) else hsl(268f, 0.05f, 0.08f)
    val container = if (oled) hsl(268f, 0.06f, 0.07f) else hsl(268f, 0.05f, 0.12f)
    val high = if (oled) hsl(268f, 0.06f, 0.10f) else hsl(268f, 0.06f, 0.15f)
    val highest = if (oled) hsl(268f, 0.06f, 0.13f) else hsl(268f, 0.06f, 0.18f)
    val base = if (oled) Color.Black else hsl(268f, 0.05f, 0.06f)
    return darkColorScheme(
        primary = hsl(h, 0.48f, 0.80f),
        onPrimary = hsl(h, 0.50f, 0.20f),
        primaryContainer = hsl(h, 0.46f, 0.30f),
        onPrimaryContainer = hsl(h, 0.60f, 0.90f),
        inversePrimary = hsl(h, 0.48f, 0.40f),
        secondary = hsl(h, 0.16f, 0.78f),
        onSecondary = hsl(h, 0.16f, 0.20f),
        secondaryContainer = hsl(h, 0.16f, 0.24f),
        onSecondaryContainer = hsl(h, 0.16f, 0.90f),
        tertiary = hsl(h + 60f, 0.30f, 0.80f),
        onTertiary = hsl(h + 60f, 0.26f, 0.20f),
        tertiaryContainer = hsl(h + 60f, 0.24f, 0.30f),
        onTertiaryContainer = hsl(h + 60f, 0.30f, 0.90f),
        background = base,
        onBackground = hsl(268f, 0.08f, 0.90f),
        surface = base,
        onSurface = hsl(268f, 0.08f, 0.90f),
        surfaceVariant = hsl(268f, 0.06f, 0.22f),
        onSurfaceVariant = hsl(268f, 0.06f, 0.76f),
        surfaceContainerLowest = if (oled) Color.Black else hsl(268f, 0.05f, 0.04f),
        surfaceContainerLow = low,
        surfaceContainer = container,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceBright = if (oled) hsl(268f, 0.06f, 0.12f) else hsl(268f, 0.06f, 0.24f),
        surfaceDim = base,
        outline = hsl(268f, 0.05f, 0.55f),
        outlineVariant = if (oled) hsl(268f, 0.06f, 0.24f) else hsl(268f, 0.06f, 0.28f),
        inverseSurface = hsl(268f, 0.06f, 0.90f),
        inverseOnSurface = hsl(268f, 0.08f, 0.12f),
        error = hsl(6f, 0.62f, 0.72f),
        onError = hsl(6f, 0.70f, 0.16f),
        errorContainer = hsl(6f, 0.52f, 0.28f),
        onErrorContainer = hsl(6f, 0.60f, 0.92f),
        scrim = Color.Black,
    )
}

fun lightSchemeFor(palette: AccentPalette): ColorScheme = lightAccent(palette)

/**
 * Applique les neutres OLED (noir absolu) à un schéma existant, en conservant
 * les couleurs d'accent. Permet les couleurs dynamiques **et** le mode OLED en
 * même temps, au lieu de les rendre exclusifs.
 */
fun ColorScheme.withOledSurfaces(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = hsl(268f, 0.06f, 0.05f),
    surfaceContainer = hsl(268f, 0.06f, 0.07f),
    surfaceContainerHigh = hsl(268f, 0.06f, 0.10f),
    surfaceContainerHighest = hsl(268f, 0.06f, 0.13f),
    surfaceVariant = hsl(268f, 0.06f, 0.14f),
    surfaceDim = Color.Black,
    surfaceBright = hsl(268f, 0.06f, 0.12f),
    outlineVariant = hsl(268f, 0.06f, 0.24f),
)

fun darkSchemeFor(palette: AccentPalette): ColorScheme = darkAccent(palette)

fun oledSchemeFor(palette: AccentPalette): ColorScheme = darkAccent(palette, oled = true)
