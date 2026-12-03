package es.enylrad.azucarillo.core.rotation.model

/**
 * The rotation rules, kept pure so they are easy to test.
 *
 * Within a zone the sides alternate: 1 left, 1 right, 2 left, 2 right… 7 right, and then back to
 * 1 left. Each zone keeps a cursor, the position in that order where the next injection goes.
 * Disabled sites are skipped when the next site is worked out, never stored in the cursor, so
 * turning a site off (or on again) takes effect at once without losing the place.
 */
object Rotation {

    /** Positions in one full round of a zone. */
    const val SIZE = SITES_PER_SIDE * 2

    private val orders: Map<Zone, List<Site>> = Zone.entries.associateWith { zone ->
        (1..SITES_PER_SIDE).flatMap { number -> listOf(Site(zone, Side.LEFT, number), Site(zone, Side.RIGHT, number)) }
    }

    /** The sites of [zone] in the order they are used. */
    fun order(zone: Zone): List<Site> = orders.getValue(zone)

    /** Where [site] sits in its zone's order, 0 until [SIZE]. */
    fun indexOf(site: Site): Int = (site.number - 1) * 2 + if (site.side == Side.LEFT) 0 else 1

    /**
     * The next site to inject in [zone]: the first enabled one from [cursor] onwards, wrapping
     * around. Null when every site of the zone is disabled.
     */
    fun next(zone: Zone, cursor: Int, disabled: Set<Site>): Site? {
        val order = order(zone)
        val start = normalize(cursor)
        for (step in 0 until SIZE) {
            val site = order[(start + step) % SIZE]
            if (site !in disabled) return site
        }
        return null
    }

    /** The cursor after injecting at [site]: the position right after it, wrapping to the start. */
    fun cursorAfter(site: Site): Int = (indexOf(site) + 1) % SIZE

    /**
     * Whether [site] has already been used in the current round, that is, it comes before the
     * [next] site in the order. Used to tick sites off on the template.
     */
    fun isDoneThisRound(site: Site, next: Site?): Boolean =
        next != null && site.zone == next.zone && indexOf(site) < indexOf(next)

    /** Brings any stored value back into range, so a damaged cursor can't crash the app. */
    fun normalize(cursor: Int): Int = ((cursor % SIZE) + SIZE) % SIZE
}
