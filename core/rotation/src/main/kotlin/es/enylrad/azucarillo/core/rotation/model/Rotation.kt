package es.enylrad.azucarillo.core.rotation.model

/**
 * The rotation rules of the injections, kept pure so they are easy to test.
 *
 * Within a zone the sides alternate: 1 left, 1 right, 2 left, 2 right… 7 right, and then back to
 * 1 left. Each zone is a [Round] with its own cursor.
 */
object Rotation {

    /** Positions in one full round of a zone. */
    const val SIZE = SITES_PER_SIDE * 2

    private val rounds: Map<Zone, Round<Site>> = Zone.entries.associateWith { zone ->
        Round((1..SITES_PER_SIDE).flatMap { number -> Side.entries.map { side -> Site(zone, side, number) } })
    }

    internal fun round(zone: Zone): Round<Site> = rounds.getValue(zone)

    /** The sites of [zone] in the order they are used. */
    fun order(zone: Zone): List<Site> = round(zone).order

    /** Where [site] sits in its zone's order, 0 until [SIZE]. */
    fun indexOf(site: Site): Int = round(site.zone).indexOf(site)

    /**
     * The next site to inject in [zone]: the first enabled one from [cursor] onwards, wrapping
     * around. Null when every site of the zone is disabled.
     */
    fun next(zone: Zone, cursor: Int, disabled: Set<Site>): Site? = round(zone).next(cursor, disabled)

    /** The cursor after injecting at [site]: the position right after it, wrapping to the start. */
    fun cursorAfter(site: Site): Int = round(site.zone).cursorAfter(site)

    /**
     * Whether [site] has already been used in the current round, that is, it comes before the
     * [next] site in the order. Used to tick sites off on the template.
     */
    fun isDoneThisRound(site: Site, next: Site?): Boolean =
        next != null && site.zone == next.zone && round(site.zone).isDone(site, next)

    /** Brings any stored value back into range, so a damaged cursor can't crash the app. */
    fun normalize(cursor: Int): Int = cursor.mod(SIZE)
}
