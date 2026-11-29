package es.enylrad.azucarillo.core.crypto

import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Seals credentials before they are written to disk, so a copy of the app's files doesn't reveal them. */
interface TokenCipher {
    /** The sealed form of [plain], always starting with [SEALED_PREFIX]. */
    fun seal(plain: String): String

    /** The original text, or null when it can't be opened (the key is gone or the data was altered). */
    fun open(sealed: String): String?

    companion object {
        /** Marks sealed values; no agent or GitHub token starts with it, so older plain values stand out. */
        const val SEALED_PREFIX = "sealed1:"
    }
}

/** What reading a stored credential gave: the value, and whether it was still plain text and needs sealing. */
data class OpenedToken(val value: String?, val needsSealing: Boolean)

/**
 * Reads a stored credential written by this version (sealed) or an older one (plain text). A
 * sealed value that can't be opened reads as missing: the user pairs or enters it again.
 */
fun TokenCipher.read(stored: String?): OpenedToken = when {
    stored == null -> OpenedToken(null, needsSealing = false)
    stored.startsWith(TokenCipher.SEALED_PREFIX) -> OpenedToken(open(stored), needsSealing = false)
    else -> OpenedToken(stored, needsSealing = true)
}

/**
 * AES-256-GCM with a random IV per value. The key comes from [key], which in the app is a
 * non-exportable Android Keystore key; tests pass a software one.
 */
open class AesGcmTokenCipher(private val key: () -> SecretKey) : TokenCipher {

    override fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return TokenCipher.SEALED_PREFIX + Base64.getEncoder().encodeToString(iv + body)
    }

    override fun open(sealed: String): String? = try {
        val bytes = Base64.getDecoder().decode(sealed.removePrefix(TokenCipher.SEALED_PREFIX))
        if (bytes.size <= IV_BYTES) {
            null
        } else {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
            String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
        }
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
