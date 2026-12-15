package es.enylrad.azucarillo.core.rotation.model

/** The fingers, in the order they take turns for the blood sugar check. */
enum class Finger { INDEX, MIDDLE, RING, LITTLE, THUMB }

/**
 * One fingertip to prick for a blood sugar check. It is never an injection [Site]: nothing meant for
 * insulin can end up on a finger, and neither rotation moves the other.
 */
data class Fingertip(val finger: Finger, val side: Side) {

    /** Stable text form for storage, as `INDEX_LEFT`. Never change it: saved data uses it. */
    val key: String get() = "${finger.name}_${side.name}"

    companion object {
        /** Every fingertip, in rotation order: the same finger of each hand, left first, then the next finger. */
        val ALL: List<Fingertip> = Finger.entries.flatMap { finger -> Side.entries.map { Fingertip(finger, it) } }

        /** Reads a [key] back; null for anything unknown, so a damaged value is just ignored. */
        fun fromKey(key: String): Fingertip? = ALL.firstOrNull { it.key == key }
    }
}

/** The blood sugar checks' rotation: one round over every fingertip. */
val FingerRound: Round<Fingertip> = Round(Fingertip.ALL)
