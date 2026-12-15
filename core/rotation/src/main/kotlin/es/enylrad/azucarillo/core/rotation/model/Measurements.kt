package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDateTime

/** One blood sugar check that was marked as done: where and when, never the reading. */
data class Measurement(
    override val id: Long,
    override val at: LocalDateTime,
    val fingertip: Fingertip,
) : PointUse<Fingertip> {
    override val point: Fingertip get() = fingertip
}

/** What marking a check changed, so it can be undone exactly. */
data class MeasurementReceipt(
    val measurement: Measurement,
    /** The cursor before the check moved it. */
    val previousCursor: Int,
)

/** Usage of every fingertip (unused ones too, with a zero count) in [measurements]. */
fun usageByFingertip(measurements: List<Measurement>): Map<Fingertip, PointUsage> =
    usageOf(Fingertip.ALL, measurements)
