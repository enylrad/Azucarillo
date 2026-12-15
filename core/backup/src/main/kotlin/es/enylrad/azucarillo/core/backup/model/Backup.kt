package es.enylrad.azucarillo.core.backup.model

import es.enylrad.azucarillo.core.common.time.toStoredDateTime
import es.enylrad.azucarillo.core.common.time.toStoredText
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.data.FingerSnapshot
import es.enylrad.azucarillo.core.rotation.data.FingerState
import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.FingerRound
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * A copy of everything the family set up and recorded: the history, the rotation, the meal plan, the
 * blood sugar checks and the theme. Values are stored by name, like the app's own stores, so a backup keeps loading when
 * enums are reordered.
 *
 * The file format is versioned by [format]; a later version must keep reading format 1.
 */
@Serializable
data class Backup(
    val format: Int = BackupCodec.FORMAT,
    val appVersion: String,
    /** Local date and time, ISO-8601. */
    val exportedAt: String,
    val injections: List<BackupInjection>,
    val rotation: BackupRotation,
    val theme: String? = null,
    val measurements: List<BackupMeasurement> = emptyList(),
    /** Null in a backup made before the app recorded blood sugar checks: it says nothing about them. */
    val fingers: BackupFingers? = null,
) {
    val exportedAtTime: LocalDateTime? get() = exportedAt.toStoredDateTime()

    /**
     * The rotation as the app keeps it. Read leniently, like the app's stores: an injection that
     * can't be read is skipped and a missing setting falls back to its default.
     */
    fun toSnapshot(): RotationSnapshot = RotationSnapshot(
        injections = injections.mapNotNull { it.toModel() },
        state = RotationState(
            cursors = Zone.entries.associateWith { Rotation.normalize(rotation.cursors[it.name] ?: 0) },
            disabled = rotation.disabled.mapNotNull(Site::fromKey).toSet(),
            selectedZone = Zone.fromStored(rotation.selectedZone) ?: RotationState.DEFAULT_ZONE,
        ),
        mealPlan = MealPlan(
            times = Meal.entries.associateWith { meal ->
                val stored = rotation.mealTimes[meal.name]?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                stored ?: meal.defaultTime
            },
            reminders = Meal.entries.associateWith { rotation.mealReminders[it.name] ?: MealPlan.DEFAULT_REMINDER },
            remindersOn = rotation.remindersOn,
        ),
        fingers = fingers?.let { stored ->
            FingerSnapshot(
                measurements = measurements.mapNotNull { it.toModel() },
                state = FingerState(
                    cursor = FingerRound.normalize(stored.cursor),
                    disabled = stored.disabled.mapNotNull(Fingertip::fromKey).toSet(),
                ),
            )
        },
    )

    fun themeMode(): ThemeMode = ThemeMode.fromStored(theme)

    companion object {
        fun of(snapshot: RotationSnapshot, theme: ThemeMode, appVersion: String, now: LocalDateTime) = Backup(
            appVersion = appVersion,
            exportedAt = now.toStoredText(),
            injections = snapshot.injections.sortedBy { it.at }.map(BackupInjection::of),
            rotation = BackupRotation(
                cursors = Zone.entries.associate { it.name to snapshot.state.cursorOf(it) },
                disabled = snapshot.state.disabled.map { it.key }.sorted(),
                selectedZone = snapshot.state.selectedZone.name,
                mealTimes = Meal.entries.associate { it.name to snapshot.mealPlan.timeOf(it).toString() },
                mealReminders = Meal.entries.associate { it.name to snapshot.mealPlan.reminderOf(it) },
                remindersOn = snapshot.mealPlan.remindersOn,
            ),
            theme = theme.name,
            measurements = snapshot.fingers?.measurements.orEmpty().sortedBy { it.at }.map(BackupMeasurement::of),
            fingers = snapshot.fingers?.state?.let { state ->
                BackupFingers(cursor = state.cursor, disabled = state.disabled.map { it.key }.sorted())
            },
        )
    }
}

@Serializable
data class BackupInjection(
    /** Local date and time, ISO-8601. */
    val at: String,
    val meal: String,
    /** [Site.key], such as `ABDOMEN_LEFT_3`. */
    val site: String,
) {
    fun toModel(): Injection? {
        val at = at.toStoredDateTime() ?: return null
        val meal = Meal.fromStored(meal) ?: return null
        val site = Site.fromKey(site) ?: return null
        return Injection(id = 0, at = at, meal = meal, site = site)
    }

    companion object {
        fun of(injection: Injection) = BackupInjection(
            at = injection.at.toStoredText(),
            meal = injection.meal.name,
            site = injection.site.key,
        )
    }
}

@Serializable
data class BackupRotation(
    /** Zone name to its position in the rotation order. */
    val cursors: Map<String, Int> = emptyMap(),
    /** [Site.key]s of the points turned off. */
    val disabled: List<String> = emptyList(),
    val selectedZone: String? = null,
    /** Meal name to its time, `HH:mm`. */
    val mealTimes: Map<String, String> = emptyMap(),
    val mealReminders: Map<String, Boolean> = emptyMap(),
    val remindersOn: Boolean = MealPlan.DEFAULT_REMINDERS_ON,
)

@Serializable
data class BackupMeasurement(
    /** Local date and time, ISO-8601. */
    val at: String,
    /** [Fingertip.key], such as `INDEX_LEFT`. */
    val fingertip: String,
) {
    fun toModel(): Measurement? {
        val at = at.toStoredDateTime() ?: return null
        val fingertip = Fingertip.fromKey(fingertip) ?: return null
        return Measurement(id = 0, at = at, fingertip = fingertip)
    }

    companion object {
        fun of(measurement: Measurement) = BackupMeasurement(
            at = measurement.at.toStoredText(),
            fingertip = measurement.fingertip.key,
        )
    }
}

@Serializable
data class BackupFingers(
    /** The position in the fingers' rotation order. */
    val cursor: Int = 0,
    /** [Fingertip.key]s of the fingers turned off. */
    val disabled: List<String> = emptyList(),
)

/** Why a file couldn't be read as a backup. */
enum class BackupError {
    /** Not a backup, or a damaged one. */
    Unreadable,

    /** Made by a newer version of the app: update first. */
    NewerFormat,
}

class BackupException(val error: BackupError, cause: Throwable? = null) : Exception(error.name, cause)

object BackupCodec {
    const val FORMAT = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(backup: Backup): String = json.encodeToString(backup)

    /** Reads a backup, or throws [BackupException] saying why it can't. */
    fun decode(text: String): Backup {
        val root = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: SerializationException) {
            throw BackupException(BackupError.Unreadable, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(BackupError.Unreadable, e)
        }
        // Not a number (an object, a list) means a damaged file, not a crash.
        val format = (root["format"] as? JsonPrimitive)?.intOrNull ?: throw BackupException(BackupError.Unreadable)
        if (format > FORMAT) throw BackupException(BackupError.NewerFormat)
        if (format < 1) throw BackupException(BackupError.Unreadable)
        return try {
            json.decodeFromJsonElement<Backup>(root)
        } catch (e: SerializationException) {
            throw BackupException(BackupError.Unreadable, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(BackupError.Unreadable, e)
        }
    }
}

/** Backup files: one per day, named like `azucarillo-2026-12-02.json`. */
object BackupFiles {
    const val KEEP = 7
    const val MIME = "application/json"
    const val EXTENSION = ".json"
    private const val PREFIX = "azucarillo-"
    private val DAILY = Regex("""${Regex.escape(PREFIX)}\d{4}-\d{2}-\d{2}${Regex.escape(EXTENSION)}""")

    /** The file for [day]'s backup: the automatic copy's name and the one suggested for an export. */
    fun dailyName(day: LocalDate): String = "$PREFIX$day$EXTENSION"

    /** The daily files to delete so that only the newest [keep] remain; other files are never touched. */
    fun toPrune(names: List<String>, keep: Int = KEEP): List<String> =
        names.filter { DAILY.matches(it) }.sortedDescending().drop(keep)
}
