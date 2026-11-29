package es.enylrad.azucarillo.core.crypto

import javax.crypto.KeyGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TokenCipherTest {

    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = AesGcmTokenCipher { key }

    @Test
    fun `a sealed token opens to the original and never shows it`() {
        val sealed = cipher.seal("ghp_secret")
        assertTrue(sealed.startsWith(TokenCipher.SEALED_PREFIX))
        assertFalse("ghp_secret" in sealed)
        assertEquals("ghp_secret", cipher.open(sealed))
        // A fresh IV each time: the same token never looks the same twice.
        assertNotEquals(sealed, cipher.seal("ghp_secret"))
    }

    @Test
    fun `altered data or another key reads as missing`() {
        val sealed = cipher.seal("token")
        val tampered = sealed.dropLast(2) + if (sealed.endsWith("AA")) "BB" else "AA"
        assertNull(cipher.open(tampered))
        val otherKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        assertNull(AesGcmTokenCipher { otherKey }.open(sealed))
        assertNull(cipher.open(TokenCipher.SEALED_PREFIX + "not base64!"))
        assertNull(cipher.open(TokenCipher.SEALED_PREFIX))
    }

    @Test
    fun `plain values from older versions are read and flagged for sealing`() {
        assertEquals(OpenedToken("old-token", needsSealing = true), cipher.read("old-token"))
        assertEquals(OpenedToken("new", needsSealing = false), cipher.read(cipher.seal("new")))
        assertEquals(OpenedToken(null, needsSealing = false), cipher.read(null))
    }
}
