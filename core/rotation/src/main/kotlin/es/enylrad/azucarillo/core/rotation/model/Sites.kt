package es.enylrad.azucarillo.core.rotation.model

/** Points on each side of a zone, numbered as on the paper templates. */
const val SITES_PER_SIDE = 7

/**
 * The three body zones. Each has its own rotation, which only moves when an injection is marked in
 * that zone. The abdomen uses the abdomen template; arms and legs both use the thigh template,
 * once per limb.
 */
enum class Zone {
    ABDOMEN,
    ARMS,
    LEGS,
    ;

    companion object {
        fun fromStored(name: String?): Zone? = entries.firstOrNull { it.name == name }
    }
}

/** The child's own left and right, never the viewer's. */
enum class Side { LEFT, RIGHT }

/** The two paper templates and the zones that use them. */
enum class Template { ABDOMEN, LIMB }

val Zone.template: Template
    get() = when (this) {
        Zone.ABDOMEN -> Template.ABDOMEN
        Zone.ARMS, Zone.LEGS -> Template.LIMB
    }

/** One injection point: a [number] from 1 to [SITES_PER_SIDE] on one [side] of a [zone]. */
data class Site(val zone: Zone, val side: Side, val number: Int) {
    init {
        require(number in 1..SITES_PER_SIDE) { "Site number $number out of 1..$SITES_PER_SIDE" }
    }

    /** Stable text form for storage, as `ABDOMEN_LEFT_3`. Never change it: saved data uses it. */
    val key: String get() = "${zone.name}_${side.name}_$number"

    companion object {
        /** Reads a [key] back; null for anything unknown, so a damaged value is just ignored. */
        fun fromKey(key: String): Site? {
            val parts = key.split('_')
            if (parts.size != KEY_PARTS) return null
            val zone = Zone.entries.firstOrNull { it.name == parts[0] } ?: return null
            val side = Side.entries.firstOrNull { it.name == parts[1] } ?: return null
            val number = parts[2].toIntOrNull()?.takeIf { it in 1..SITES_PER_SIDE } ?: return null
            return Site(zone, side, number)
        }

        /** Every site of [zone], in rotation order. */
        fun all(zone: Zone): List<Site> = Rotation.order(zone)

        /** Every site of every zone. */
        // Lazy: Rotation builds Site values while it initializes, so this must not run on class load.
        val ALL: List<Site> by lazy { Zone.entries.flatMap { all(it) } }
    }
}

/** A key is zone, side and number. */
private const val KEY_PARTS = 3
