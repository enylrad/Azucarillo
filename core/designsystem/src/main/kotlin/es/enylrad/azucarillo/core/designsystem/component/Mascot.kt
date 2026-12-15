package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.semantics.contentDescription
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** How the mascot feels, which changes its face. */
enum class MascotMood {
    /** Default: smiling and blinking. */
    Happy,

    /** Something is still to do: eyebrows up, eager. */
    Cheering,

    /** Just done: eyes closed in a big grin, with a jump. */
    Celebrating,
}

object MascotDefaults {
    /** The mascot greeting from the top of a screen. */
    val Size = 96.dp
}

/**
 * Azucarillo, the app's sugar-cube mascot, drawn in code. It bobs gently, blinks now and then and
 * jumps each time [celebrateKey] changes to a new value (after an injection is marked).
 */
@Composable
fun Mascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = MascotDefaults.Size,
    celebrateKey: Int? = null,
    contentDescription: String? = null,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val transition = rememberInfiniteTransition(label = "mascot")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BOB_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val blink = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BLINK_EVERY)
            blink.animateTo(EYES_SHUT, tween(BLINK_CLOSE_MILLIS))
            blink.animateTo(1f, tween(BLINK_OPEN_MILLIS))
        }
    }
    val jump = remember { Animatable(0f) }
    var jumped by rememberSaveable { mutableStateOf(celebrateKey) }
    LaunchedEffect(celebrateKey) {
        if (celebrateKey == null || celebrateKey == jumped) return@LaunchedEffect
        jumped = celebrateKey
        jump.snapTo(0f)
        jump.animateTo(1f, tween(JUMP_MILLIS, easing = FastOutSlowInEasing))
        jump.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Canvas(
        modifier = modifier
            .size(size)
            .contentDescription(contentDescription)
            .graphicsLayer {
                translationY = -(bob * BOB_HEIGHT + jump.value * JUMP_HEIGHT) * this.size.height
                rotationZ = (bob - 0.5f) * TILT_DEGREES
            },
    ) {
        // Everything below is drawn as a fraction of the canvas.
        val unit = this.size.minDimension
        val shadowScale = 1f - bob * BOB_SHADOW_SHRINK - jump.value * JUMP_SHADOW_SHRINK
        drawOval(
            color = colors.mascotShadow,
            topLeft = Offset(unit * (0.5f - 0.3f * shadowScale), unit * 0.9f),
            size = Size(unit * 0.6f * shadowScale, unit * 0.07f),
        )
        drawCube(unit, colors.mascot, colors.mascotShade, accentColors(AzAccent.Gold, colors.isDark).main)
        drawFace(unit, mood, blink.value, colors.mascotInk, colors.mascotShine, accent.main)
    }
}

private fun DrawScope.drawCube(unit: Float, fill: Color, shade: Color, sparkle: Color) {
    val left = unit * 0.12f
    val top = unit * 0.1f
    val faceSize = Size(unit * 0.76f, unit * 0.76f)
    val corner = CornerRadius(unit * 0.18f)
    // Darker back face, a little offset, so the cube reads as a 3D lump of sugar.
    drawRoundRect(shade, Offset(left + unit * 0.04f, top + unit * 0.04f), faceSize, corner)
    drawRoundRect(fill, Offset(left, top), faceSize, corner)
    drawRoundRect(shade, Offset(left, top), faceSize, corner, style = Stroke(width = unit * 0.025f))
    // Sugar grains.
    val grains = listOf(0.25f to 0.22f, 0.7f to 0.2f, 0.78f to 0.7f, 0.22f to 0.75f, 0.5f to 0.16f, 0.82f to 0.42f)
    grains.forEach { (x, y) -> drawCircle(shade, radius = unit * 0.018f, center = Offset(unit * x, unit * y)) }
    // A four-pointed golden sparkle.
    val center = Offset(unit * 0.88f, unit * 0.1f)
    val reach = unit * 0.09f
    val star = Path().apply {
        moveTo(center.x, center.y - reach)
        quadraticTo(center.x, center.y, center.x + reach, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + reach)
        quadraticTo(center.x, center.y, center.x - reach, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - reach)
        close()
    }
    drawPath(star, sparkle)
}

private fun DrawScope.drawFace(unit: Float, mood: MascotMood, blink: Float, ink: Color, shine: Color, accent: Color) {
    val eyeY = unit * 0.46f
    val eyes = listOf(unit * 0.37f, unit * 0.63f)
    val thickLine = Stroke(width = unit * 0.035f, cap = StrokeCap.Round)
    when (mood) {
        MascotMood.Celebrating -> eyes.forEach { eyeX ->
            // Closed, happy eyes: little upside-down arcs.
            val path = Path().apply {
                moveTo(eyeX - unit * 0.06f, eyeY + unit * 0.02f)
                quadraticTo(eyeX, eyeY - unit * 0.06f, eyeX + unit * 0.06f, eyeY + unit * 0.02f)
            }
            drawPath(path, ink, style = thickLine)
        }

        else -> eyes.forEach { eyeX ->
            scale(scaleX = 1f, scaleY = blink, pivot = Offset(eyeX, eyeY)) {
                drawCircle(ink, radius = unit * 0.055f, center = Offset(eyeX, eyeY))
                val glint = Offset(eyeX + unit * 0.018f, eyeY - unit * 0.02f)
                drawCircle(shine, radius = unit * 0.018f, center = glint)
            }
        }
    }
    if (mood == MascotMood.Cheering) {
        // Raised, curved eyebrows: eager and cheerful, never cross.
        eyes.forEach { eyeX ->
            val brow = Path().apply {
                moveTo(eyeX - unit * 0.05f, eyeY - unit * 0.1f)
                quadraticTo(eyeX, eyeY - unit * 0.15f, eyeX + unit * 0.05f, eyeY - unit * 0.1f)
            }
            drawPath(brow, ink, style = Stroke(width = unit * 0.025f, cap = StrokeCap.Round))
        }
    }
    // Cheeks, each a little further out than its eye.
    eyes.forEach { eyeX ->
        val outwards = if (eyeX < unit / 2) -unit * 0.06f else unit * 0.06f
        val cheek = Offset(eyeX + outwards, eyeY + unit * 0.1f)
        drawCircle(accent.copy(alpha = CHEEK_ALPHA), radius = unit * 0.05f, center = cheek)
    }
    val mouthY = unit * 0.6f
    if (mood == MascotMood.Celebrating) {
        val mouth = Path().apply {
            moveTo(unit * 0.4f, mouthY)
            lineTo(unit * 0.6f, mouthY)
            quadraticTo(unit * 0.5f, mouthY + unit * 0.2f, unit * 0.4f, mouthY)
            close()
        }
        drawPath(mouth, ink)
    } else {
        val smile = Path().apply {
            moveTo(unit * 0.42f, mouthY)
            quadraticTo(unit * 0.5f, mouthY + unit * 0.09f, unit * 0.58f, mouthY)
        }
        drawPath(smile, ink, style = thickLine)
    }
}

@PreviewLightDark
@Composable
private fun MascotPreview() {
    AzPreviewColumn {
        Row(horizontalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
            MascotMood.entries.forEach { mood -> Mascot(mood) }
        }
    }
}

private const val BOB_MILLIS = 1400
private val BLINK_EVERY = 3800.milliseconds

/** A blink: the eyes nearly shut, quickly, then open a little slower. */
private const val EYES_SHUT = 0.1f
private const val BLINK_CLOSE_MILLIS = 80
private const val BLINK_OPEN_MILLIS = 120

/** The idle bob and the celebration jump, as shares of the mascot's height. */
private const val BOB_HEIGHT = 0.04f
private const val JUMP_HEIGHT = 0.25f
private const val JUMP_MILLIS = 220

/** The total sway of the idle bob, from leaning one way to the other. */
private const val TILT_DEGREES = 4f

/** The cheeks are a soft blush of the accent. */
private const val CHEEK_ALPHA = 0.35f

/** The floor shadow shrinks as the cube rises. */
private const val BOB_SHADOW_SHRINK = 0.1f
private const val JUMP_SHADOW_SHRINK = 0.3f
