package es.enylrad.azucarillo.core.rotation.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The checks' table in memory, with the same order and id rules as the real one. */
internal class FakeMeasurementDao : MeasurementDao {
    private val rows = MutableStateFlow(emptyList<MeasurementEntity>())
    private var lastId = 0L

    override suspend fun insert(entity: MeasurementEntity): Long {
        rows.value += entity.copy(id = ++lastId)
        return lastId
    }

    override suspend fun update(entity: MeasurementEntity) {
        rows.value = rows.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filter { it.id != id }
    }

    override suspend fun insertAll(entities: List<MeasurementEntity>) = entities.forEach { insert(it) }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }

    override fun count(): Flow<Int> = rows.map { it.size }

    override suspend fun byId(id: Long): MeasurementEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun all(): List<MeasurementEntity> = rows.value.sortedByDescending { it.at }

    override fun since(fromDay: Long): Flow<List<MeasurementEntity>> =
        rows.map { list -> list.filter { it.day >= fromDay }.sortedByDescending { it.at } }

    override fun between(fromDay: Long, toDay: Long): Flow<List<MeasurementEntity>> =
        since(fromDay).map { list -> list.filter { it.day < toDay } }

    override fun firstDay(): Flow<Long?> = rows.map { list -> list.minOfOrNull { it.day } }
}

/** The injections' table, in memory. */
internal class FakeInjectionDao : InjectionDao {
    private val rows = MutableStateFlow(emptyList<InjectionEntity>())
    private var lastId = 0L

    override suspend fun insert(entity: InjectionEntity): Long {
        rows.value += entity.copy(id = ++lastId)
        return lastId
    }

    override suspend fun update(entity: InjectionEntity) {
        rows.value = rows.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filter { it.id != id }
    }

    override suspend fun insertAll(entities: List<InjectionEntity>) = entities.forEach { insert(it) }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }

    override fun count(): Flow<Int> = rows.map { it.size }

    override suspend fun byId(id: Long): InjectionEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun all(): List<InjectionEntity> = rows.value.sortedByDescending { it.at }

    override fun since(fromDay: Long): Flow<List<InjectionEntity>> =
        rows.map { list -> list.filter { it.day >= fromDay }.sortedByDescending { it.at } }

    override fun between(fromDay: Long, toDay: Long): Flow<List<InjectionEntity>> =
        since(fromDay).map { list -> list.filter { it.day < toDay } }

    override fun firstDay(): Flow<Long?> = rows.map { list -> list.minOfOrNull { it.day } }

    override suspend fun onDay(day: Long): List<InjectionEntity> = all().filter { it.day == day }
}
