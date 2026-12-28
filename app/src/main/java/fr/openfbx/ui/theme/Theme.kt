package fr.openfbx.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.openfbx.core.log.AppLog
import fr.openfbx.core.model.AppSettings
import fr.openfbx.core.model.ThemeMode
import java.util.Locale

/**
 * Échelle de formes Material 3 Expressive : 4, 8, 12, 16 et 28 dp
 * (les composants de l'application utilisent aussi 20, 32, 40, 48 et la pilule).
 */
val OpenFbxShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Style « emphasized » : plus gras et plus serré que le style Material standard. */
private fun emph(size: Int, line: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

/** Roboto du système avec les styles emphasized de Material 3 Expressive. */
val OpenFbxTypography = Typography(
    displayLarge = emph(57, 64, 800, -0.5),
    displayMedium = emph(45, 52, 800, -0.4),
    displaySmall = emph(36, 44, 760, -0.3),
    headlineLarge = emph(32, 40, 760, -0.2),
    headlineMedium = emph(28, 36, 760, -0.1),
    headlineSmall = emph(24, 32, 740, 0.0),
    titleLarge = emph(22, 28, 700, 0.0),
    titleMedium = emph(16, 24, 650, 0.1),
    titleSmall = emph(14, 20, 620, 0.1),
    bodyLarge = emph(16, 24, 440, 0.15),
    bodyMedium = emph(14, 20, 440, 0.2),
    bodySmall = emph(12, 16, 440, 0.3),
    labelLarge = emph(14, 20, 640, 0.1),
    labelMedium = emph(12, 16, 600, 0.3),
    labelSmall = emph(11, 16, 600, 0.4),
)

/**
 * Thème OpenFbx, Material 3 Expressive.
 *
 * Trois modes propres (Clair, Sombre, OLED), huit couleurs sources et, sur
 * Android 12+, les couleurs dynamiques Material You. Le schéma de mouvement est
 * le schéma expressif officiel ([MotionScheme.expressive]) : les mêmes ressorts
 * que dans le prototype web validé.
 */
@Composable
fun OpenFbxTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.OLED -> true
    }

    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = settings.dynamicColor && dynamicSupported
    val context = LocalContext.current

    val colors = when {
        dynamicActive -> {
            val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (settings.themeMode == ThemeMode.OLED) base.withOledSurfaces() else base
        }
        settings.themeMode == ThemeMode.OLED -> oledSchemeFor(settings.accent)
        dark -> darkSchemeFor(settings.accent)
        else -> lightSchemeFor(settings.accent)
    }

    LaunchedEffect(colors.primary, colors.background, settings.themeMode, dynamicActive, settings.accent) {
        val primary = String.format(Locale.FRANCE, "#%06X", colors.primary.toArgb() and 0xFFFFFF)
        val background = String.format(Locale.FRANCE, "#%06X", colors.background.toArgb() and 0xFFFFFF)
        AppLog.d(
            "Thème",
            "Appliqué : ${settings.themeMode.name.lowercase()} ${if (dark) "sombre" else "clair"}, " +
                "dynamique=${if (dynamicActive) "oui" else "non"}, accent=${settings.accent.label}, " +
                "primary=$primary, fond=$background",
        )
    }

    MaterialTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        shapes = OpenFbxShapes,
        typography = OpenFbxTypography,
        content = content,
    )
}
