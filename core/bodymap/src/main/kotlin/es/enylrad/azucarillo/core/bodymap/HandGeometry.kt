package es.enylrad.azucarillo.core.bodymap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Side

/**
 * Where the hands' fingers are, in drawing units around x = 0. Both palms face the child, as when
 * holding them out for a check: their left hand is on the screen's left and **the thumbs point
 * outwards**. Only the left hand is written down; the right one is its mirror.
 */
internal object HandGeometry {

    /** A straight finger: from its [base] in the palm to the middle of its round [tip]. */
    class FingerShape(val base: Offset, val tip: Offset, val width: Float)

    /** Radius of a fingertip's point: it fits inside the narrowest finger. */
    const val POINT_RADIUS = 0.55f

    /** Both hands, with room for the next point's rings. */
    val bounds = Rect(-9f, 0.1f, 9f, 12.4f)

    /** The left hand's palm, and the wrist below it. */
    private val palm = Rect(-6.45f, 6.1f, -1.35f, 11.3f)
    private val wrist = Rect(-5.6f, 9f, -2.2f, 12.3f)

    private val leftFingers: Map<Finger, FingerShape> = mapOf(
        Finger.THUMB to FingerShape(Offset(-5.4f, 9.9f), Offset(-7.9f, 6.9f), width = 1.5f),
        Finger.INDEX to FingerShape(Offset(-5.7f, 7f), Offset(-6.3f, 2.5f), width = 1.35f),
        Finger.MIDDLE to FingerShape(Offset(-4.5f, 6.8f), Offset(-4.6f, 1.4f), width = 1.35f),
        Finger.RING to FingerShape(Offset(-3.3f, 6.8f), Offset(-2.95f, 2.1f), width = 1.35f),
        Finger.LITTLE to FingerShape(Offset(-2.05f, 7.2f), Offset(-1.3f, 3.9f), width = 1.2f),
    )

    fun finger(fingertip: Fingertip): FingerShape {
        val left = leftFingers.getValue(fingertip.finger)
        return FingerShape(left.base.onSide(fingertip.side), left.tip.onSide(fingertip.side), left.width)
    }

    fun position(fingertip: Fingertip): Offset = finger(fingertip).tip

    fun palm(side: Side): Rect = palm.onSide(side)

    fun wrist(side: Side): Rect = wrist.onSide(side)

    private fun Rect.onSide(side: Side): Rect = if (side == Side.LEFT) this else Rect(-right, top, -left, bottom)
}
