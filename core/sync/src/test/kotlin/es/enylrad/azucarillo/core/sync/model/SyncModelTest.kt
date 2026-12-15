package es.enylrad.azucarillo.core.sync.model

import es.enylrad.azucarillo.core.rotation.data.FingerSnapshot
import es.enylrad.azucarillo.core.rotation.data.FingerState
import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FamilyCryptoTest {

    private val key = FamilyCrypto.newKey()
    private val plain = "Barriga, derecha, punto 3".toByteArray()

    @Test
    fun `sealed data opens with the same key and place`() {
        val sealed = FamilyCrypto.seal(key, plain, "fam/state")
        assertContentEquals(plain, FamilyCrypto.open(key, sealed, "fam/state"))
    }

    @Test
    fun `the server only sees ciphertext and a fresh nonce each time`() {
        val first = FamilyCrypto.seal(key, plain, "fam/state")
        val second = FamilyCrypto.seal(key, plain, "fam/state")
        assertNotEquals(first.nonce.toList(), second.nonce.toList())
        assertNotEquals(first.data.toList(), second.data.toList())
        assertTrue(String(first.data, Charsets.ISO_8859_1).indexOf("Barriga") < 0)
    }

    @Test
    fun `another key, another place or altered data don't open`() {
        val sealed = FamilyCrypto.seal(key, plain, "fam/state")
        assertNull(FamilyCrypto.open(FamilyCrypto.newKey(), sealed, "fam/state"))
        assertNull(FamilyCrypto.open(key, sealed, "fam/m-2026-12"))
        assertNull(FamilyCrypto.open(key, sealed, "other/state"))
        val altered = sealed.data.copyOf().also { it[0] = (it[0] + 1).toByte() }
        assertNull(FamilyCrypto.open(key, Sealed(sealed.nonce, altered), "fam/state"))
        assertNull(FamilyCrypto.open(key, Sealed(ByteArray(3), sealed.data), "fam/state"))
    }
}

class PairingCodeTest {

    @Test
    fun `a created code reads back`() {
        val code = PairingCode.create()
        assertEquals(code, PairingCode.parse(code.toUri()))
        assertEquals(code, PairingCode.parse("  ${code.toUri()}\n"))
        assertEquals(22, code.familyId.length)
        assertEquals(FamilyCrypto.KEY_BYTES, code.key.size)
    }

    @Test
    fun `codes are random`() {
        val first = PairingCode.create()
        val second = PairingCode.create()
        assertNotEquals(first.familyId, second.familyId)
        assertNotEquals(first.joinSecret, second.joinSecret)
    }

    @Test
    fun `toString hides the secret and the key`() {
        val code = PairingCode.create()
        assertTrue(code.joinSecret !in code.toString())
        assertTrue(code.toUri().substringAfter("&k=") !in code.toString())
    }

    @Test
    fun `anything else is not a code`() {
        val good = PairingCode.create().toUri()
        listOf(
            "",
            "hola",
            "https://example.com/pair?v=1",
            good.replace("v=1", "v=2"),
            good.replace("azucarillo://pair", "azucarillo://join"),
            good.substringBefore("&k="),
            good.replace(Regex("&s=[^&]+"), "&s=short"),
            good.replace(Regex("&k=[^&]+"), "&k=AAAA"),
            good.replace(Regex("&k=[^&]+"), "&k=%%%"),
        ).forEach { assertNull(PairingCode.parse(it), it) }
    }
}

class SyncDocumentsTest {

    private val now = LocalDateTime.of(2026, 12, 2, 9, 15, 30)

    private val snapshot = RotationSnapshot(
        injections = listOf(
            Injection(1, LocalDateTime.of(2026, 11, 30, 21, 5), Meal.DINNER, Site(Zone.ABDOMEN, Side.RIGHT, 3)),
            Injection(2, LocalDateTime.of(2026, 12, 1, 8, 1), Meal.BREAKFAST, Site(Zone.LEGS, Side.LEFT, 1)),
            Injection(3, LocalDateTime.of(2026, 12, 1, 14, 0), Meal.LUNCH, Site(Zone.ARMS, Side.LEFT, 2)),
        ),
        state = RotationState(
            cursors = mapOf(Zone.ABDOMEN to 5, Zone.ARMS to 0, Zone.LEGS to 13),
            disabled = setOf(Site(Zone.ARMS, Side.LEFT, 7)),
            selectedZone = Zone.LEGS,
        ),
        mealPlan = MealPlan(
            times = Meal.entries.associateWith { it.defaultTime } + (Meal.LUNCH to LocalTime.of(14, 30)),
            reminders = Meal.entries.associateWith { it != Meal.MID_MORNING },
            remindersOn = true,
        ),
        fingers = FingerSnapshot(
            measurements = listOf(
                Measurement(4, LocalDateTime.of(2026, 10, 31, 7, 50), Fingertip(Finger.INDEX, Side.LEFT)),
                Measurement(5, LocalDateTime.of(2026, 12, 1, 20, 40), Fingertip(Finger.INDEX, Side.RIGHT)),
            ),
            state = FingerState(cursor = 2, disabled = setOf(Fingertip(Finger.THUMB, Side.RIGHT))),
        ),
    )

    @Test
    fun `the data splits into state and one document per month, with injections or checks`() {
        val docs = SyncDocuments.split(snapshot, now)
        assertEquals(setOf("state", "m-2026-10", "m-2026-11", "m-2026-12"), docs.keys)
        assertTrue(docs.keys.all(SyncDocuments::isDocumentId))
    }

    @Test
    fun `split documents merge back into the same data`() {
        val shared = SyncDocuments.merge(SyncDocuments.split(snapshot, now))
        assertEquals(now, shared.updatedAt)
        assertEquals(snapshot.state, shared.snapshot.state)
        assertEquals(snapshot.mealPlan, shared.snapshot.mealPlan)
        assertEquals(
            snapshot.injections.map { Triple(it.at, it.meal, it.site) }.sortedBy { it.first },
            shared.snapshot.injections.map { Triple(it.at, it.meal, it.site) }.sortedBy { it.first },
        )
        assertEquals(snapshot.fingers?.state, shared.snapshot.fingers?.state)
        assertEquals(
            snapshot.fingers?.measurements?.map { it.copy(id = 0) },
            shared.snapshot.fingers?.measurements?.sortedBy { it.at },
        )
    }

    @Test
    fun `the same data gives the same month documents`() {
        val first = SyncDocuments.split(snapshot, now)
        val later = SyncDocuments.split(snapshot, now.plusMinutes(5))
        assertContentEquals(first.getValue("m-2026-11"), later.getValue("m-2026-11"))
    }

    @Test
    fun `a damaged month is skipped, a missing state is not`() {
        val docs = SyncDocuments.split(snapshot, now).toMutableMap()
        docs["m-2026-11"] = byteArrayOf(1, 2, 3)
        assertEquals(2, SyncDocuments.merge(docs).snapshot.injections.size)
        docs.remove("state")
        val failure = assertFailsWith<SharedDataException> { SyncDocuments.merge(docs) }
        assertEquals(SharedDataError.Unreadable, failure.error)
    }

    @Test
    fun `a newer format asks to update`() {
        val docs = SyncDocuments.split(snapshot, now).toMutableMap()
        docs["state"] = gzip("""{"format":2,"updatedAt":"2026-12-02T09:15:30","rotation":{}}""")
        val failure = assertFailsWith<SharedDataException> { SyncDocuments.merge(docs) }
        assertEquals(SharedDataError.NewerFormat, failure.error)
    }

    @Test
    fun `format 1 keeps loading`() {
        val docs = mapOf(
            "state" to gzip(
                """{"format":1,"updatedAt":"2026-12-02T09:15:30","rotation":{"cursors":{"ABDOMEN":4},""" +
                    """"disabled":["LEGS_RIGHT_7"],"selectedZone":"ARMS","mealTimes":{"DINNER":"21:00"},""" +
                    """"mealReminders":{"DINNER":false},"remindersOn":true}}""",
            ),
            "m-2026-12" to gzip(
                """{"format":1,"month":"2026-12","injections":""" +
                    """[{"at":"2026-12-01T21:03:00","meal":"DINNER","site":"ABDOMEN_LEFT_2"}]}""",
            ),
        )
        val shared = SyncDocuments.merge(docs).snapshot
        assertEquals(4, shared.state.cursorOf(Zone.ABDOMEN))
        assertEquals(Zone.ARMS, shared.state.selectedZone)
        assertEquals(setOf(Site(Zone.LEGS, Side.RIGHT, 7)), shared.state.disabled)
        assertEquals(LocalTime.of(21, 0), shared.mealPlan.timeOf(Meal.DINNER))
        assertEquals(Site(Zone.ABDOMEN, Side.LEFT, 2), shared.injections.single().site)
        assertNull(shared.fingers)
    }

    private fun gzip(text: String): ByteArray = java.io.ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
    }.toByteArray()
}
