package es.enylrad.azucarillo.core.rotation.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** An update must keep the history: databases of older versions open with everything they held. */
@RunWith(AndroidJUnit4::class)
class InjectionDatabaseMigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(instrumentation, InjectionDatabase::class.java)

    @Test
    fun version1KeepsItsInjectionsAndGainsMeasurements() = runBlocking {
        helper.createDatabase(TEST_DB, 1).use {
            it.execSQL(
                "INSERT INTO injections (id, at, day, meal, site) " +
                    "VALUES (7, '2026-11-29T08:05:12', 20786, 'BREAKFAST', 'ABDOMEN_LEFT_3')",
            )
        }
        helper.runMigrationsAndValidate(TEST_DB, 2, true).close()

        val database = Room.databaseBuilder(
            instrumentation.targetContext,
            InjectionDatabase::class.java,
            TEST_DB,
        ).build()
        helper.closeWhenFinished(database)
        val injection = database.injections().all().single().toModel()
        assertEquals(7, injection?.id)
        assertEquals(LocalDateTime.of(2026, 11, 29, 8, 5, 12), injection?.at)
        assertEquals(Meal.BREAKFAST, injection?.meal)
        assertEquals(Site(Zone.ABDOMEN, Side.LEFT, 3), injection?.site)

        val fingertip = Fingertip(Finger.INDEX, Side.LEFT)
        database.measurements().insert(MeasurementEntity.from(LocalDateTime.of(2026, 12, 15, 8, 0), fingertip))
        assertEquals(fingertip, database.measurements().all().single().toModel()?.fingertip)
    }
}

private const val TEST_DB = "migration-test.db"
