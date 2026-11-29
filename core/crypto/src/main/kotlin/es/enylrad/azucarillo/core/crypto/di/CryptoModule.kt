package es.enylrad.azucarillo.core.crypto.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import es.enylrad.azucarillo.core.crypto.KeystoreTokenCipher
import es.enylrad.azucarillo.core.crypto.TokenCipher

@Module
@InstallIn(SingletonComponent::class)
internal abstract class CryptoModule {
    @Binds
    abstract fun bindTokenCipher(cipher: KeystoreTokenCipher): TokenCipher
}
