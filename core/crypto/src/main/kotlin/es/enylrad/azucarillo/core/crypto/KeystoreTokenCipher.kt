package es.enylrad.azucarillo.core.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [AesGcmTokenCipher] with a key that lives in the Android Keystore: it never leaves the secure
 * hardware, so the app's files alone (a rooted copy, a stray backup) can't be decrypted.
 */
@Singleton
class KeystoreTokenCipher @Inject constructor() : AesGcmTokenCipher(::keystoreKey)

private const val KEY_ALIAS = "azucarillo_tokens"
private const val KEYSTORE = "AndroidKeyStore"

private val keyLock = Any()

private fun keystoreKey(): SecretKey = synchronized(keyLock) {
    val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
    (store.getKey(KEY_ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        .apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    .build(),
            )
        }
        .generateKey()
}

/** AES-256. */
private const val KEY_SIZE_BITS = 256
