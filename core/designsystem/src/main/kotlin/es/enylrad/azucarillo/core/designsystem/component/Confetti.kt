package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A burst of confetti from the top center that falls and fades. It fires each time [trigger]
 * changes to a new non-null value (not when the screen comes back with one it already played);
 * place it over the screen, it doesn't take touches.
 */
@Composable
fun Confetti(trigger: Int?, modifier: Modifier = Modifier) {
    val dark = AzucarilloTheme.colors.isDark
    val palette = remember(dark) {
        listOf(AzAccent.Abdomen, AzAccent.Arms, AzAccent.Legs, AzAccent.Gold, AzAccent.Brand)
            .map { accentColors(it, dark).main }
    }
    val progress = remember { Animatable(1f) }
    val pieces = remember(trigger) { if (trigger == null) emptyList() else List(PIECES) { Piece.random(palette) } }
    var played by rememberSaveable { mutableStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger == null || trigger == played) return@LaunchedEffect
        played = trigger
        progress.snapTo(0f)
        progress.animateTo(1f, tween(DURATION_MILLIS, easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val time = progress.value
        if (time >= 1f || pieces.isEmpty()) return@Canvas
        val origin = Offset(size.width / 2, size.height * ORIGIN_HEIGHT)
        val unit = size.minDimension
        val alpha = (1f - time).coerceIn(0f, 1f)
        pieces.forEach { piece ->
            val travel = piece.speed * unit * time
            val x = origin.x + cos(piece.angle) * travel
            val y = origin.y + sin(piece.angle) * travel + GRAVITY * unit * time * time
            rotate(piece.spin * time * MAX_SPIN_DEGREES, Offset(x, y)) {
                val width = unit * piece.size
                val height = width / 2
                drawRect(piece.color.copy(alpha = alpha), Offset(x - width / 2, y - height / 2), Size(width, height))
            }
        }
    }
}

private data class Piece(val angle: Float, val speed: Float, val size: Float, val spin: Float, val color: Color) {
    companion object {
        fun random(palette: List<Color>) = Piece(
            // Mostly upwards, fanning out to both sides.
            angle = (-PI / 2 + Random.nextDouble(-FAN_SPREAD / 2, FAN_SPREAD / 2)).toFloat(),
            speed = Random.nextDouble(MIN_SPEED, MAX_SPEED).toFloat(),
            size = Random.nextDouble(MIN_SIZE, MAX_SIZE).toFloat(),
            spin = Random.nextDouble(-1.0, 1.0).toFloat(),
            color = palette.random(),
        )
    }
}

private const val PIECES = 70
private const val DURATION_MILLIS = 1800
private const val GRAVITY = 1.1f

/** Where the burst starts, as a share of the screen's height. */
private const val ORIGIN_HEIGHT = 0.35f

/** The widest fan of the burst, in radians around straight up (a little over half a turn). */
private const val FAN_SPREAD = PI * 1.1

/** Speed and size of a piece, as shares of the screen's shorter side. */
private const val MIN_SPEED = 0.35
private const val MAX_SPEED = 0.95
private const val MIN_SIZE = 0.02
private const val MAX_SIZE = 0.04

/** The fastest piece turns twice over the burst; [Piece.spin] scales it and picks the direction. */
private const val MAX_SPIN_DEGREES = 720f
