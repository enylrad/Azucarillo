package es.enylrad.azucarillo.core.preferences.model

/** Whose phone this is: the child's, which records the injections, or a parent's, which follows them. */
enum class AppRole {
    Child,
    Parent,
    ;

    companion object {
        /** Reads a stored value; null when nothing was chosen yet (or it can't be read). */
        fun fromStored(value: String?): AppRole? = entries.firstOrNull { it.name == value }
    }
}
