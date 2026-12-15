package es.enylrad.azucarillo.core.sync.model

import es.enylrad.azucarillo.core.backup.model.Backup
import es.enylrad.azucarillo.core.backup.model.BackupFingers
import es.enylrad.azucarillo.core.backup.model.BackupInjection
import es.enylrad.azucarillo.core.backup.model.BackupMeasurement
import es.enylrad.azucarillo.core.backup.model.BackupRotation
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Both rotations and the meal plan, and when the child's phone last changed anything. */
@Serializable
data class StatePayload(
    val format: Int = SyncDocuments.FORMAT,
    /** Local date and time on the child's phone, ISO-8601. */
    val updatedAt: String,
    val rotation: BackupRotation,
    /** Null when the child's phone has a version without blood sugar checks. */
    val fingers: BackupFingers? = null,
)

/** The injections and blood sugar checks of one month. */
@Serializable
data class MonthPayload(
    val format: Int = SyncDocuments.FORMAT,
    /** `2026-12`. */
    val month: String,
    val injections: List<BackupInjection>,
    val measurements: List<BackupMeasurement> = emptyList(),
)

/** What the shared data holds once read back. */
data class SharedData(val snapshot: RotationSnapshot, val updatedAt: LocalDateTime?)

/** Why shared data couldn't be read. */
enum class SharedDataError {
    /** It isn't there yet, it was altered, or it was sealed with another key. */
    Unreadable,

    /** Written by a newer version of the app: update this phone. */
    NewerFormat,
}

class SharedDataException(val error: SharedDataError) : Exception(error.name)

/**
 * Splits the data into the documents the family shares: one with both rotations and the meal plan
 * ([STATE]) and one per month of history, so a change only rewrites what changed. Each one is the
 * same JSON as a backup file (so it reads leniently), compressed. Sealing is done elsewhere.
 */
object SyncDocuments {
    const val FORMAT = 1
    const val STATE = "state"
    private const val MONTH_PREFIX = "m-"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun monthId(month: YearMonth): String = "$MONTH_PREFIX$month"

    fun isDocumentId(id: String): Boolean = id == STATE || monthOf(id) != null

    private fun monthOf(id: String): YearMonth? {
        if (!id.startsWith(MONTH_PREFIX)) return null
        return runCatching { YearMonth.parse(id.removePrefix(MONTH_PREFIX)) }.getOrNull()
    }

    /** The documents for [snapshot], by id, compressed and not yet sealed. */
    fun split(snapshot: RotationSnapshot, now: LocalDateTime): Map<String, ByteArray> {
        // The backup format already says how each value is stored; the theme isn't shared.
        val backup = Backup.of(snapshot, ThemeMode.System, appVersion = "", now = now)
        val state = StatePayload(updatedAt = backup.exportedAt, rotation = backup.rotation, fingers = backup.fingers)
        val injections = snapshot.injections.sortedBy { it.at }.groupBy { YearMonth.from(it.at) }
        val measurements = snapshot.fingers?.measurements.orEmpty().sortedBy { it.at }.groupBy { YearMonth.from(it.at) }
        // A month may hold only injections or only checks.
        val months = (injections.keys + measurements.keys).associateWith { month ->
            MonthPayload(
                month = month.toString(),
                injections = injections[month].orEmpty().map(BackupInjection::of),
                measurements = measurements[month].orEmpty().map(BackupMeasurement::of),
            )
        }
        return buildMap {
            put(STATE, gzip(json.encodeToString(state)))
            months.toSortedMap().forEach { (month, payload) ->
                put(monthId(month), gzip(json.encodeToString(payload)))
            }
        }
    }

    /**
     * Reads documents made by [split] back into the app's data. Throws [SharedDataException] when
     * the state is missing or unreadable, or anything is from a newer format; a damaged month or
     * injection is skipped, as when importing a backup.
     */
    fun merge(documents: Map<String, ByteArray>): SharedData {
        val state = documents[STATE]?.let { decode<StatePayload>(it) }
            ?: throw SharedDataException(SharedDataError.Unreadable)
        if (state.format > FORMAT) throw SharedDataException(SharedDataError.NewerFormat)
        val months = documents.filterKeys { monthOf(it) != null }.values
            .mapNotNull { decode<MonthPayload>(it) }
        if (months.any { it.format > FORMAT }) throw SharedDataException(SharedDataError.NewerFormat)
        val backup = Backup(
            appVersion = "",
            exportedAt = state.updatedAt,
            injections = months.flatMap { it.injections },
            rotation = state.rotation,
            measurements = months.flatMap { it.measurements },
            fingers = state.fingers,
        )
        return SharedData(backup.toSnapshot(), backup.exportedAtTime)
    }

    private inline fun <reified T> decode(bytes: ByteArray): T? = try {
        json.decodeFromString<T>(gunzip(bytes))
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IOException) {
        null
    }

    private fun gzip(text: String): ByteArray = ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }.toByteArray()

    private fun gunzip(bytes: ByteArray): String = GZIPInputStream(bytes.inputStream()).use { input ->
        // A month of injections is a few KB; anything far bigger isn't ours.
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            if (out.size() > MAX_PLAIN_BYTES) throw IOException("Document too big")
        }
        out.toString(Charsets.UTF_8.name())
    }

    private const val MAX_PLAIN_BYTES = 4 * 1024 * 1024
}
