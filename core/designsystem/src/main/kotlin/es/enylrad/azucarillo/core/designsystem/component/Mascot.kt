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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** How the mascot feels, which changes its face. */
enum class MascotMood {
    /** Default: smiling and blinking. */
    Happy,

    /** Something is still to do: eyebrows up, eager. */
    Cheering,

    /** Just done: eyes closed in a big grin, with a jump. */
    Celebrating,
}

/**
 * Azucarillo, the app's sugar-cube mascot, drawn in code. It bobs gently, blinks now and then and
 * jumps each time [celebrateKey] changes to a new value (after an injection is marked).
 */
@Composable
fun Mascot(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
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
            blink.animateTo(0.1f, tween(80))
            blink.animateTo(1f, tween(120))
        }
    }
    val jump = remember { Animatable(0f) }
    var jumped by rememberSaveable { mutableStateOf(celebrateKey) }
    LaunchedEffect(celebrateKey) {
        if (celebrateKey == null || celebrateKey == jumped) return@LaunchedEffect
        jumped = celebrateKey
        jump.snapTo(0f)
        jump.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        jump.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .graphicsLayer {
                translationY = -(bob * 0.04f + jump.value * 0.25f) * this.size.height
                rotationZ = (bob - 0.5f) * 4f
            },
    ) {
        val s = this.size.minDimension
        // Shadow on the floor shrinks as the cube rises.
        val shadowScale = 1f - bob * 0.1f - jump.value * 0.3f
        drawOval(
            color = Color.Black.copy(alpha = if (colors.isDark) 0.35f else 0.12f),
            topLeft = Offset(s * (0.5f - 0.3f * shadowScale), s * 0.9f),
            size = Size(s * 0.6f * shadowScale, s * 0.07f),
        )
        drawCube(s, colors.mascot, colors.mascotShade, accentColors(AzAccent.Gold, colors.isDark).main)
        drawFace(s, mood, blink.value, colors.mascotInk, accent.main)
    }
}

private fun DrawScope.drawCube(s: Float, fill: Color, shade: Color, sparkle: Color) {
    val left = s * 0.12f
    val top = s * 0.1f
    val side = s * 0.76f
    val corner = CornerRadius(s * 0.18f)
    // Darker back face, a little offset, so the cube reads as a 3D lump of sugar.
    drawRoundRect(shade, Offset(left + s * 0.04f, top + s * 0.04f), Size(side, side), corner)
    drawRoundRect(fill, Offset(left, top), Size(side, side), corner)
    drawRoundRect(shade, Offset(left, top), Size(side, side), corner, style = Stroke(width = s * 0.025f))
    // Sugar grains.
    val grains = listOf(0.25f to 0.22f, 0.7f to 0.2f, 0.78f to 0.7f, 0.22f to 0.75f, 0.5f to 0.16f, 0.82f to 0.42f)
    grains.forEach { (x, y) -> drawCircle(shade, radius = s * 0.018f, center = Offset(s * x, s * y)) }
    // A four-pointed golden sparkle.
    val c = Offset(s * 0.88f, s * 0.1f)
    val r = s * 0.09f
    val star = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(star, sparkle)
}

private fun DrawScope.drawFace(s: Float, mood: MascotMood, blink: Float, ink: Color, accent: Color) {
    val eyeY = s * 0.46f
    val eyes = listOf(s * 0.37f, s * 0.63f)
    when (mood) {
        MascotMood.Celebrating -> eyes.forEach { x ->
            // Closed, happy eyes: little upside-down arcs.
            val path = Path().apply {
                moveTo(x - s * 0.06f, eyeY + s * 0.02f)
                quadraticTo(x, eyeY - s * 0.06f, x + s * 0.06f, eyeY + s * 0.02f)
            }
            drawPath(path, ink, style = Stroke(width = s * 0.035f, cap = StrokeCap.Round))
        }
        else -> eyes.forEach { x ->
            scale(scaleX = 1f, scaleY = blink, pivot = Offset(x, eyeY)) {
                drawCircle(ink, radius = s * 0.055f, center = Offset(x, eyeY))
                drawCircle(Color.White, radius = s * 0.018f, center = Offset(x + s * 0.018f, eyeY - s * 0.02f))
            }
        }
    }
    if (mood == MascotMood.Cheering) {
        // Raised, curved eyebrows: eager and cheerful, never cross.
        eyes.forEach { x ->
            val brow = Path().apply {
                moveTo(x - s * 0.05f, eyeY - s * 0.1f)
                quadraticTo(x, eyeY - s * 0.15f, x + s * 0.05f, eyeY - s * 0.1f)
            }
            drawPath(brow, ink, style = Stroke(width = s * 0.025f, cap = StrokeCap.Round))
        }
    }
    // Cheeks.
    eyes.forEach { x -> drawCircle(accent.copy(alpha = 0.35f), radius = s * 0.05f, center = Offset(x + (if (x < s / 2) -s * 0.06f else s * 0.06f), eyeY + s * 0.1f)) }
    val mouthY = s * 0.6f
    if (mood == MascotMood.Celebrating) {
        val mouth = Path().apply {
            moveTo(s * 0.4f, mouthY)
            lineTo(s * 0.6f, mouthY)
            quadraticTo(s * 0.5f, mouthY + s * 0.2f, s * 0.4f, mouthY)
            close()
        }
        drawPath(mouth, ink)
    } else {
        val smile = Path().apply {
            moveTo(s * 0.42f, mouthY)
            quadraticTo(s * 0.5f, mouthY + s * 0.09f, s * 0.58f, mouthY)
        }
        drawPath(smile, ink, style = Stroke(width = s * 0.035f, cap = StrokeCap.Round))
    }
}

private const val BOB_MILLIS = 1400
private val BLINK_EVERY = 3800.milliseconds
