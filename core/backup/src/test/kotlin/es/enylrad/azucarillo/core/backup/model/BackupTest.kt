package es.enylrad.azucarillo.core.backup.model

import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackupTest {

    private val snapshot = RotationSnapshot(
        injections = listOf(
            Injection(7, LocalDateTime.of(2026, 11, 30, 21, 5), Meal.DINNER, Site(Zone.ABDOMEN, Side.RIGHT, 3)),
            Injection(3, LocalDateTime.of(2026, 11, 30, 8, 1), Meal.BREAKFAST, Site(Zone.LEGS, Side.LEFT, 1)),
        ),
        state = RotationState(
            cursors = mapOf(Zone.ABDOMEN to 5, Zone.ARMS to 0, Zone.LEGS to 13),
            disabled = setOf(Site(Zone.ARMS, Side.LEFT, 7)),
            selectedZone = Zone.LEGS,
        ),
        mealPlan = MealPlan(
            times = Meal.entries.associateWith { it.defaultTime } + (Meal.LUNCH to LocalTime.of(14, 35)),
            reminders = Meal.entries.associateWith { it != Meal.MID_MORNING },
            remindersOn = true,
        ),
    )

    @Test
    fun `a backup reads back to the same data`() {
        val backup = Backup.of(snapshot, ThemeMode.Dark, "0.3.0", LocalDateTime.of(2026, 12, 2, 9, 0))
        val read = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(backup, read)
        val restored = read.toSnapshot()
        assertEquals(snapshot.injections.map { it.copy(id = 0) }.sortedBy { it.at }, restored.injections)
        assertEquals(snapshot.state, restored.state)
        assertEquals(snapshot.mealPlan, restored.mealPlan)
        assertEquals(ThemeMode.Dark, read.themeMode())
    }

    @Test
    fun `format 1 as written by 0_3_0 keeps loading`() {
        val text = """
            {"format":1,"appVersion":"0.3.0","exportedAt":"2026-12-02T09:00:00",
             "injections":[{"at":"2026-11-30T21:05:00","meal":"DINNER","site":"ABDOMEN_RIGHT_3"}],
             "rotation":{"cursors":{"ABDOMEN":5},"disabled":["ARMS_LEFT_7"],"selectedZone":"LEGS",
                         "mealTimes":{"LUNCH":"14:35"},"mealReminders":{"MID_MORNING":false},"remindersOn":true},
             "theme":"Dark"}
        """.trimIndent()
        val restored = BackupCodec.decode(text).toSnapshot()

        assertEquals(1, restored.injections.size)
        assertEquals(5, restored.state.cursorOf(Zone.ABDOMEN))
        assertEquals(0, restored.state.cursorOf(Zone.ARMS))
        assertEquals(LocalTime.of(14, 35), restored.mealPlan.timeOf(Meal.LUNCH))
        assertEquals(Meal.BREAKFAST.defaultTime, restored.mealPlan.timeOf(Meal.BREAKFAST))
        assertEquals(false, restored.mealPlan.reminders[Meal.MID_MORNING])
    }

    @Test
    fun `unreadable injections are skipped, not fatal`() {
        val backup = Backup.of(snapshot, ThemeMode.System, "0.3.0", LocalDateTime.of(2026, 12, 2, 9, 0))
        val damaged = backup.copy(injections = backup.injections + BackupInjection("yesterday", "TEA", "NOSE_LEFT_1"))

        assertEquals(2, damaged.toSnapshot().injections.size)
    }

    @Test
    fun `a newer format is refused`() {
        val error = assertFailsWith<BackupException> { BackupCodec.decode("""{"format":2,"appVersion":"9.0.0"}""") }
        assertEquals(BackupError.NewerFormat, error.error)
    }

    @Test
    fun `a file that is not a backup is refused`() {
        val notBackups = listOf(
            "",
            "hello",
            "[]",
            """{"name":"photo"}""",
            """{"format":1}""",
            """{"format":{}}""",
            """{"format":[1]}""",
        )
        notBackups.forEach { text ->
            val error = assertFailsWith<BackupException>(text) { BackupCodec.decode(text) }
            assertEquals(BackupError.Unreadable, error.error)
        }
    }

    @Test
    fun `only the newest seven daily files are kept`() {
        val days = (1..9).map { BackupFiles.dailyName(LocalDate.of(2026, 11, it)) }
        val names = days + "notes.txt" + "azucarillo-export.json"

        val pruned = BackupFiles.toPrune(names)

        assertEquals(listOf(days[1], days[0]), pruned)
        assertTrue("notes.txt" !in pruned)
    }
}
