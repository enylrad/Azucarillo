package es.enylrad.azucarillo.core.rotation.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import es.enylrad.azucarillo.core.common.time.toStoredDateTime
import es.enylrad.azucarillo.core.common.time.toStoredText
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * One marked injection. Meal and site are stored by name ([Meal.name], [Site.key]) so reordering
 * the enums never changes what old rows mean. [day] is the local epoch day, for daily queries.
 */
@Entity(tableName = "injections", indices = [Index("day")])
internal data class InjectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Local date and time, ISO-8601 (`2026-11-29T08:05:12`). */
    @ColumnInfo(name = "at") val at: String,
    @ColumnInfo(name = "day") val day: Long,
    @ColumnInfo(name = "meal") val meal: String,
    @ColumnInfo(name = "site") val site: String,
) {
    /** Null when a row can't be read (an unknown meal or site), so one bad row never hides the rest. */
    fun toModel(): Injection? {
        val meal = Meal.fromStored(meal) ?: return null
        val site = Site.fromKey(site) ?: return null
        val at = at.toStoredDateTime() ?: return null
        return Injection(id, at, meal, site)
    }

    companion object {
        fun from(at: LocalDateTime, meal: Meal, site: Site, id: Long = 0) = InjectionEntity(
            id = id,
            at = at.toStoredText(),
            day = at.toLocalDate().toEpochDay(),
            meal = meal.name,
            site = site.key,
        )
    }
}

@Dao
internal interface InjectionDao {
    @Insert
    suspend fun insert(entity: InjectionEntity): Long

    @Update
    suspend fun update(entity: InjectionEntity)

    @Query("DELETE FROM injections WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertAll(entities: List<InjectionEntity>)

    @Query("DELETE FROM injections")
    suspend fun deleteAll()

    /** Swaps the whole history at once, for restoring a backup: never half old, half new. */
    @Transaction
    suspend fun replaceAll(entities: List<InjectionEntity>) {
        deleteAll()
        insertAll(entities)
    }

    /** Emits whenever the table changes (Room re-runs it on every write), for the auto-backup. */
    @Query("SELECT COUNT(*) FROM injections")
    fun count(): Flow<Int>

    @Query("SELECT * FROM injections WHERE id = :id")
    suspend fun byId(id: Long): InjectionEntity?

    /** Every injection; a few thousand rows at most after years of use. */
    @Query("SELECT * FROM injections ORDER BY at DESC")
    suspend fun all(): List<InjectionEntity>

    @Query("SELECT * FROM injections WHERE day >= :fromDay ORDER BY at DESC")
    fun since(fromDay: Long): Flow<List<InjectionEntity>>

    @Query("SELECT * FROM injections WHERE day >= :fromDay AND day < :toDay ORDER BY at DESC")
    fun between(fromDay: Long, toDay: Long): Flow<List<InjectionEntity>>

    /** The epoch day of the oldest injection, or null when there are none. */
    @Query("SELECT MIN(day) FROM injections")
    fun firstDay(): Flow<Long?>

    @Query("SELECT * FROM injections WHERE day = :day ORDER BY at DESC")
    suspend fun onDay(day: Long): List<InjectionEntity>
}

/** Everything recorded: the injections and, since version 2, the blood sugar checks. */
@Database(
    entities = [InjectionEntity::class, MeasurementEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
internal abstract class InjectionDatabase : RoomDatabase() {
    abstract fun injections(): InjectionDao

    abstract fun measurements(): MeasurementDao

    companion object {
        const val FILE_NAME = "injections.db"
    }
}
