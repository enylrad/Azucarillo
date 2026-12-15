package es.enylrad.azucarillo.core.rotation.model

/**
 * Points used in turn, in [order], and then again from the first. Whoever uses a round keeps a cursor,
 * the position in that order where the next use goes. Disabled points are skipped when the next one is
 * worked out, never stored in the cursor, so turning a point off (or on again) takes effect at once
 * without losing the place.
 */
class Round<P>(val order: List<P>) {

    init {
        require(order.isNotEmpty()) { "A round needs at least one point" }
    }

    private val positions: Map<P, Int> = order.withIndex().associate { (position, point) -> point to position }

    val size: Int get() = order.size

    /** Where [point] sits in the order, 0 until [size]. */
    fun indexOf(point: P): Int = positions.getValue(point)

    /** The first enabled point from [cursor] onwards, wrapping around. Null when every point is [disabled]. */
    fun next(cursor: Int, disabled: Set<P>): P? {
        val start = normalize(cursor)
        return order.indices.map { order[(start + it) % size] }.firstOrNull { it !in disabled }
    }

    /** The cursor after using [point]: the position right after it, wrapping to the start. */
    fun cursorAfter(point: P): Int = (indexOf(point) + 1) % size

    /** Whether [point] has already been used in the current round, that is, it comes before the [next] one. */
    fun isDone(point: P, next: P): Boolean = indexOf(point) < indexOf(next)

    /** Brings any stored value back into range, so a damaged cursor can't crash the app. */
    fun normalize(cursor: Int): Int = cursor.mod(size)

    /**
     * The cursor to set when a correction turns the uses of this round from [before] into [after], or null
     * to leave it. It only moves when the latest use changes: it then follows the new latest one or, if
     * none is left, goes back to the deleted one's point, as Undo does. A next point chosen by hand so
     * survives corrections to older uses.
     */
    fun cursorAfterCorrection(before: List<PointUse<P>>, after: List<PointUse<P>>): Int? {
        val latestBefore = before.latest()
        val latestAfter = after.latest()
        return when {
            latestBefore?.id == latestAfter?.id && latestBefore?.point == latestAfter?.point -> null
            latestAfter != null -> cursorAfter(latestAfter.point)
            else -> latestBefore?.let { indexOf(it.point) }
        }
    }
}
