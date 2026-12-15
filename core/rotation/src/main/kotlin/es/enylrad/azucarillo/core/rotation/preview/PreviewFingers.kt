package es.enylrad.azucarillo.core.rotation.preview

import es.enylrad.azucarillo.core.rotation.data.FingerSnapshot
import es.enylrad.azucarillo.core.rotation.data.FingerState
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.FingerRound
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.Side
import java.time.LocalTime

/**
 * Made-up blood sugar checks for Compose previews, on the same days as [PreviewRotation]: three checks
 * a day following the rotation, one so far today and a thumb turned off. Never the child's data.
 */
object PreviewFingers {

    /** Fingertips turned off in settings. */
    val disabled: Set<Fingertip> = setOf(Fingertip(Finger.THUMB, Side.RIGHT))

    /** Oldest first. */
    val measurements: List<Measurement> = buildList {
        var cursor = 0
        for (daysAgo in DAYS_OF_HISTORY - 1 downTo 0) {
            val day = PreviewRotation.today.minusDays(daysAgo.toLong())
            for (time in if (daysAgo == 0) times.take(1) else times) {
                val fingertip = FingerRound.next(cursor, disabled) ?: continue
                add(Measurement(id = size.toLong(), at = day.atTime(time), fingertip = fingertip))
                cursor = FingerRound.cursorAfter(fingertip)
            }
        }
    }

    /** Where the rotation goes on after [measurements]. */
    val state: FingerState = FingerState(
        cursor = FingerRound.cursorAfter(measurements.last().fingertip),
        disabled = disabled,
    )

    /** Computed on use: [PreviewRotation.snapshot] reads it, and this object reads [PreviewRotation] as it starts. */
    val snapshot: FingerSnapshot get() = FingerSnapshot(measurements, state)

    private val times: List<LocalTime> get() = listOf(LocalTime.of(7, 50), LocalTime.of(13, 45), LocalTime.of(20, 40))
    private const val DAYS_OF_HISTORY = 3
}
