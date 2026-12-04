package es.enylrad.azucarillo.core.sync.model

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** A sealed document: what goes to the server. Without the family key it can't be read or changed. */
class Sealed(val nonce: ByteArray, val data: ByteArray)

/**
 * End-to-end encryption of the shared data: AES-256-GCM with the family key, which only the
 * family's phones hold (it travels in the pairing QR, never through the server). Each document is
 * bound to its family and id ([aad]), so a sealed document can't be moved to another place.
 */
object FamilyCrypto {
    const val KEY_BYTES = 32
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val ALGORITHM = "AES"
    private const val TRANSFORMATION = "$ALGORITHM/GCM/NoPadding"

    private val random = SecureRandom()

    fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    fun newKey(): ByteArray = randomBytes(KEY_BYTES)

    fun seal(key: ByteArray, plain: ByteArray, aad: String): Sealed {
        require(key.size == KEY_BYTES) { "Family keys are $KEY_BYTES bytes" }
        val nonce = randomBytes(NONCE_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, ALGORITHM), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return Sealed(nonce, cipher.doFinal(plain))
    }

    /** The plain bytes, or null when [sealed] wasn't made with [key] for [aad] or was altered. */
    fun open(key: ByteArray, sealed: Sealed, aad: String): ByteArray? = try {
        if (key.size != KEY_BYTES || sealed.nonce.size != NONCE_BYTES) {
            null
        } else {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, ALGORITHM), GCMParameterSpec(TAG_BITS, sealed.nonce))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            cipher.doFinal(sealed.data)
        }
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
