package fr.openfbx.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Les 35 formes Material 3 Expressive (androidx.graphics.shapes.MaterialShapes).
 * Mêmes noms que dans le prototype web validé.
 */
val MATERIAL_SHAPE_KEYS: List<String> = listOf(
    "Circle", "Square", "Slanted", "Arch", "Fan", "Arrow", "SemiCircle", "Oval", "Pill", "Triangle",
    "Diamond", "ClamShell", "Pentagon", "Gem", "Sunny", "VerySunny",
    "Cookie4Sided", "Cookie6Sided", "Cookie7Sided", "Cookie9Sided", "Cookie12Sided",
    "Ghostish", "Clover4Leaf", "Clover8Leaf", "Burst", "SoftBurst", "Boom", "SoftBoom",
    "Flower", "Puffy", "PuffyDiamond", "PixelCircle", "PixelTriangle", "Bun", "Heart",
)

/**
 * Forme Material 3 Expressive native, prête pour `Modifier.clip`, `background` ou
 * `graphicsLayer`. C'est l'API officielle [MaterialShapes] de Material 3 1.5.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveShape(key: String): Shape = when (key) {
    "Square" -> MaterialShapes.Square.toShape()
    "Slanted" -> MaterialShapes.Slanted.toShape()
    "Arch" -> MaterialShapes.Arch.toShape()
    "Fan" -> MaterialShapes.Fan.toShape()
    "Arrow" -> MaterialShapes.Arrow.toShape()
    "SemiCircle" -> MaterialShapes.SemiCircle.toShape()
    "Oval" -> MaterialShapes.Oval.toShape()
    "Pill" -> MaterialShapes.Pill.toShape()
    "Triangle" -> MaterialShapes.Triangle.toShape()
    "Diamond" -> MaterialShapes.Diamond.toShape()
    "ClamShell" -> MaterialShapes.ClamShell.toShape()
    "Pentagon" -> MaterialShapes.Pentagon.toShape()
    "Gem" -> MaterialShapes.Gem.toShape()
    "Sunny" -> MaterialShapes.Sunny.toShape()
    "VerySunny" -> MaterialShapes.VerySunny.toShape()
    "Cookie4Sided" -> MaterialShapes.Cookie4Sided.toShape()
    "Cookie6Sided" -> MaterialShapes.Cookie6Sided.toShape()
    "Cookie7Sided" -> MaterialShapes.Cookie7Sided.toShape()
    "Cookie9Sided" -> MaterialShapes.Cookie9Sided.toShape()
    "Cookie12Sided" -> MaterialShapes.Cookie12Sided.toShape()
    "Ghostish" -> MaterialShapes.Ghostish.toShape()
    "Clover4Leaf" -> MaterialShapes.Clover4Leaf.toShape()
    "Clover8Leaf" -> MaterialShapes.Clover8Leaf.toShape()
    "Burst" -> MaterialShapes.Burst.toShape()
    "SoftBurst" -> MaterialShapes.SoftBurst.toShape()
    "Boom" -> MaterialShapes.Boom.toShape()
    "SoftBoom" -> MaterialShapes.SoftBoom.toShape()
    "Flower" -> MaterialShapes.Flower.toShape()
    "Puffy" -> MaterialShapes.Puffy.toShape()
    "PuffyDiamond" -> MaterialShapes.PuffyDiamond.toShape()
    "PixelCircle" -> MaterialShapes.PixelCircle.toShape()
    "PixelTriangle" -> MaterialShapes.PixelTriangle.toShape()
    "Bun" -> MaterialShapes.Bun.toShape()
    "Heart" -> MaterialShapes.Heart.toShape()
    else -> MaterialShapes.Circle.toShape()
}

/** Pastille décorative : une forme Material 3 Expressive et une icône centrée. */
@Composable
fun ShapeBadge(
    shapeKey: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(expressiveShape(shapeKey))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size * 0.48f),
            )
        }
    }
}

/**
 * Morph au press : un conteneur arrondi (28 dp) devient plus « carré » (16 dp)
 * avec le ressort spatial rapide officiel, puis revient à sa forme.
 */
@Composable
fun Modifier.pressMorph(
    interactionSource: MutableInteractionSource,
    rest: Dp,
    pressed: Dp = 16.dp,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (isPressed) pressed else rest,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pressMorph",
    )
    return this.clip(RoundedCornerShape(radius))
}
