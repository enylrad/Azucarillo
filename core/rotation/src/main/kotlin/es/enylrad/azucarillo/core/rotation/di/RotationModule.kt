package es.enylrad.azucarillo.core.rotation.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.enylrad.azucarillo.core.rotation.data.FingerStore
import es.enylrad.azucarillo.core.rotation.data.InjectionDao
import es.enylrad.azucarillo.core.rotation.data.InjectionDatabase
import es.enylrad.azucarillo.core.rotation.data.MeasurementDao
import es.enylrad.azucarillo.core.rotation.data.RotationStore
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Singleton

private val Context.rotationDataStore: DataStore<Preferences> by preferencesDataStore(name = RotationStore.FILE_NAME)

@Module
@InstallIn(SingletonComponent::class)
internal object RotationModule {

    @Provides
    @Singleton
    fun provideRotationStore(@ApplicationContext context: Context): RotationStore =
        RotationStore(context.rotationDataStore)

    @Provides
    @Singleton
    fun provideFingerStore(@ApplicationContext context: Context): FingerStore = FingerStore(context.rotationDataStore)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): InjectionDatabase =
        Room.databaseBuilder(context, InjectionDatabase::class.java, InjectionDatabase.FILE_NAME).build()

    @Provides
    fun provideInjectionDao(database: InjectionDatabase): InjectionDao = database.injections()

    @Provides
    fun provideMeasurementDao(database: InjectionDatabase): MeasurementDao = database.measurements()

    /** The device clock and time zone, read on every use so a change of zone takes effect. */
    @Provides
    fun provideClock(): Clock = DeviceClock
}

/**
 * Like [Clock.systemDefaultZone], but asks for the zone on every read: that one keeps the zone it
 * was created in, and the repositories that hold this clock live as long as the process.
 */
private object DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
