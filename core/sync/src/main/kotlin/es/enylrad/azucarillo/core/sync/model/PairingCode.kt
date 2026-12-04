package es.enylrad.azucarillo.core.sync.model

import java.util.Base64

/**
 * What the child's phone shows as a QR so a parent's phone can follow it: the family's id, the
 * secret that lets a phone join it, and the key that decrypts its data. Anyone holding it can read
 * the child's records, so it's only ever shown on screen and stored sealed.
 */
class PairingCode(val familyId: String, val joinSecret: String, val key: ByteArray) {

    fun toUri(): String =
        "$PREFIX?$PARAM_VERSION=$VERSION&$PARAM_FAMILY=$familyId&$PARAM_SECRET=$joinSecret&$PARAM_KEY=${encode(key)}"

    override fun equals(other: Any?): Boolean = other is PairingCode &&
        familyId == other.familyId && joinSecret == other.joinSecret && key.contentEquals(other.key)

    override fun hashCode(): Int = 31 * (31 * familyId.hashCode() + joinSecret.hashCode()) + key.contentHashCode()

    /** Never prints the secret or the key, so a log can't leak them. */
    override fun toString(): String = "PairingCode(familyId=$familyId)"

    companion object {
        private const val PREFIX = "azucarillo://pair"
        private const val VERSION = "1"

        /** The code's parameters, one letter each to keep the QR small. */
        private const val PARAM_VERSION = "v"
        private const val PARAM_FAMILY = "f"
        private const val PARAM_SECRET = "s"
        private const val PARAM_KEY = "k"

        private const val ID_BYTES = 16

        /** An id as [encode] writes [ID_BYTES] random bytes: URL-safe Base64, without padding. */
        private val ID = Regex("[A-Za-z0-9_-]{${encode(ByteArray(ID_BYTES)).length}}")

        fun create(): PairingCode = PairingCode(
            familyId = encode(FamilyCrypto.randomBytes(ID_BYTES)),
            joinSecret = encode(FamilyCrypto.randomBytes(ID_BYTES)),
            key = FamilyCrypto.newKey(),
        )

        /** Reads a scanned or pasted code, or null when it isn't a valid Azucarillo code. */
        fun parse(text: String): PairingCode? {
            val trimmed = text.trim()
            if (!trimmed.startsWith("$PREFIX?")) return null
            val params = trimmed.removePrefix("$PREFIX?").split('&').mapNotNull { pair ->
                val parts = pair.split('=', limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            if (params[PARAM_VERSION] != VERSION) return null
            val familyId = params[PARAM_FAMILY]?.takeIf(ID::matches) ?: return null
            val joinSecret = params[PARAM_SECRET]?.takeIf(ID::matches) ?: return null
            val key = params[PARAM_KEY]?.let(::decode)?.takeIf { it.size == FamilyCrypto.KEY_BYTES } ?: return null
            return PairingCode(familyId, joinSecret, key)
        }

        private fun encode(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        private fun decode(text: String): ByteArray? = try {
            Base64.getUrlDecoder().decode(text)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
