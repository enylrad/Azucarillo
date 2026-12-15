package es.enylrad.azucarillo.core.rotation.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import es.enylrad.azucarillo.core.common.time.toStoredDateTime
import es.enylrad.azucarillo.core.common.time.toStoredText
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * One marked blood sugar check. The fingertip is stored by name ([Fingertip.key]), as an injection's
 * site is. [day] is the local epoch day, for daily queries.
 */
@Entity(tableName = "measurements", indices = [Index("day")])
internal data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Local date and time, ISO-8601 (`2026-11-29T08:05:12`). */
    @ColumnInfo(name = "at") val at: String,
    @ColumnInfo(name = "day") val day: Long,
    @ColumnInfo(name = "fingertip") val fingertip: String,
) {
    /** Null when a row can't be read (an unknown fingertip), so one bad row never hides the rest. */
    fun toModel(): Measurement? {
        val fingertip = Fingertip.fromKey(fingertip) ?: return null
        val at = at.toStoredDateTime() ?: return null
        return Measurement(id, at, fingertip)
    }

    companion object {
        fun from(at: LocalDateTime, fingertip: Fingertip, id: Long = 0) = MeasurementEntity(
            id = id,
            at = at.toStoredText(),
            day = at.toLocalDate().toEpochDay(),
            fingertip = fingertip.key,
        )
    }
}

@Dao
internal interface MeasurementDao {
    @Insert
    suspend fun insert(entity: MeasurementEntity): Long

    @Update
    suspend fun update(entity: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertAll(entities: List<MeasurementEntity>)

    @Query("DELETE FROM measurements")
    suspend fun deleteAll()

    /** Swaps the whole history at once, for restoring a backup: never half old, half new. */
    @Transaction
    suspend fun replaceAll(entities: List<MeasurementEntity>) {
        deleteAll()
        insertAll(entities)
    }

    /** Emits whenever the table changes (Room re-runs it on every write), for the auto-backup. */
    @Query("SELECT COUNT(*) FROM measurements")
    fun count(): Flow<Int>

    @Query("SELECT * FROM measurements WHERE id = :id")
    suspend fun byId(id: Long): MeasurementEntity?

    /** Every check; a few thousand rows a year at most. */
    @Query("SELECT * FROM measurements ORDER BY at DESC")
    suspend fun all(): List<MeasurementEntity>

    @Query("SELECT * FROM measurements WHERE day >= :fromDay ORDER BY at DESC")
    fun since(fromDay: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE day >= :fromDay AND day < :toDay ORDER BY at DESC")
    fun between(fromDay: Long, toDay: Long): Flow<List<MeasurementEntity>>

    /** The epoch day of the oldest check, or null when there are none. */
    @Query("SELECT MIN(day) FROM measurements")
    fun firstDay(): Flow<Long?>
}
