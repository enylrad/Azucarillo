package es.enylrad.azucarillo.core.sync.model

import java.util.Base64

/**
 * What the child's phone shows as a QR so a parent's phone can follow it: the family's id, the
 * secret that lets a phone join it, and the key that decrypts its data. Anyone holding it can read
 * the child's records, so it's only ever shown on screen and stored sealed.
 */
class PairingCode(val familyId: String, val joinSecret: String, val key: ByteArray) {

    fun toUri(): String = "$PREFIX?v=$VERSION&f=$familyId&s=$joinSecret&k=${encode(key)}"

    override fun equals(other: Any?): Boolean = other is PairingCode &&
        familyId == other.familyId && joinSecret == other.joinSecret && key.contentEquals(other.key)

    override fun hashCode(): Int = 31 * (31 * familyId.hashCode() + joinSecret.hashCode()) + key.contentHashCode()

    /** Never prints the secret or the key, so a log can't leak them. */
    override fun toString(): String = "PairingCode(familyId=$familyId)"

    companion object {
        private const val PREFIX = "azucarillo://pair"
        private const val VERSION = "1"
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
            if (params["v"] != VERSION) return null
            val familyId = params["f"]?.takeIf(ID::matches) ?: return null
            val joinSecret = params["s"]?.takeIf(ID::matches) ?: return null
            val key = params["k"]?.let(::decode)?.takeIf { it.size == FamilyCrypto.KEY_BYTES } ?: return null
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
