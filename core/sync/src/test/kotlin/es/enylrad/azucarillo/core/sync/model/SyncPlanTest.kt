package es.enylrad.azucarillo.core.sync.model

import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SyncPlanTest {

    private val code = PairingCode.create()
    private val now = LocalDateTime.of(2026, 12, 2, 9, 15, 30)

    private val snapshot = RotationSnapshot(
        injections = listOf(
            Injection(1, LocalDateTime.of(2026, 11, 30, 21, 5), Meal.DINNER, Site(Zone.ABDOMEN, Side.RIGHT, 3)),
            Injection(2, LocalDateTime.of(2026, 12, 1, 8, 1), Meal.BREAKFAST, Site(Zone.LEGS, Side.LEFT, 1)),
        ),
        state = RotationState(selectedZone = Zone.LEGS),
        mealPlan = MealPlan(),
        fingers = null,
    )

    @Test
    fun `unchanged months are skipped and the state is always rewritten`() {
        val first = SyncDocuments.split(snapshot, now)
        val uploaded = first.mapValues { it.value.contentHashCode() }
        val later = SyncDocuments.split(snapshot, now.plusMinutes(5))
        val plan = SyncPlan.uploadPlan(later, remote = first.keys, uploaded = uploaded)
        assertEquals(setOf("state"), plan.write)
        assertEquals(emptySet(), plan.delete)
    }

    @Test
    fun `documents the server lacks or that changed are written`() {
        val documents = SyncDocuments.split(snapshot, now)
        val uploaded = documents.mapValues { it.value.contentHashCode() } + ("m-2026-12" to 0)
        val plan = SyncPlan.uploadPlan(documents, remote = setOf("m-2026-12"), uploaded = uploaded)
        assertEquals(setOf("state", "m-2026-11", "m-2026-12"), plan.write)
    }

    @Test
    fun `removed months are deleted, ids that aren't ours are kept`() {
        val documents = SyncDocuments.split(snapshot, now)
        val remote = documents.keys + setOf("m-2026-10", "notes")
        val plan = SyncPlan.uploadPlan(documents, remote, uploaded = emptyMap())
        assertEquals(setOf("m-2026-10"), plan.delete)
    }

    @Test
    fun `the first look notifies nothing and remembers the others`() {
        val plan = SyncPlan.newPhones(setOf("me", "mum", "dad"), thisPhone = "me", known = null)
        assertEquals(emptySet(), plan.notify)
        assertEquals(setOf("mum", "dad"), plan.remember)
    }

    @Test
    fun `a phone linked later is notified once`() {
        val known = setOf("mum")
        val plan = SyncPlan.newPhones(setOf("me", "mum", "dad"), thisPhone = "me", known = known)
        assertEquals(setOf("dad"), plan.notify)
        val remembered = assertNotNull(plan.remember)
        val again = SyncPlan.newPhones(setOf("me", "mum", "dad"), thisPhone = "me", known = remembered)
        assertEquals(emptySet(), again.notify)
        assertNull(again.remember)
    }

    @Test
    fun `this phone is never new`() {
        val plan = SyncPlan.newPhones(setOf("me", "mum"), thisPhone = "me", known = setOf("mum"))
        assertEquals(emptySet(), plan.notify)
        assertNull(plan.remember)
    }

    @Test
    fun `without a state there is nothing to mirror`() {
        val sealed = seal(SyncDocuments.split(snapshot, now)) - "state"
        assertNull(SyncPlan.openShared(code, sealed, mirrored = null))
    }

    @Test
    fun `shared documents open into the same data`() {
        val sealed = seal(SyncDocuments.split(snapshot, now))
        val opened = assertNotNull(SyncPlan.openShared(code, sealed, mirrored = null))
        assertEquals(now, opened.shared.updatedAt)
        assertEquals(snapshot.state, opened.shared.snapshot.state)
        assertEquals(snapshot.injections.size, opened.shared.snapshot.injections.size)
    }

    @Test
    fun `a state that doesn't open fails`() {
        val sealed = seal(SyncDocuments.split(snapshot, now)) + ("state" to null)
        val failure = assertFailsWith<SharedDataException> { SyncPlan.openShared(code, sealed, mirrored = null) }
        assertEquals(SharedDataError.Unreadable, failure.error)
    }

    @Test
    fun `a state sealed with another family's key fails`() {
        val sealed = seal(SyncDocuments.split(snapshot, now))
        val failure = assertFailsWith<SharedDataException> {
            SyncPlan.openShared(PairingCode.create(), sealed, mirrored = null)
        }
        assertEquals(SharedDataError.Unreadable, failure.error)
    }

    @Test
    fun `a damaged month is skipped`() {
        val sealed = seal(SyncDocuments.split(snapshot, now)) + ("m-2026-11" to null)
        val opened = assertNotNull(SyncPlan.openShared(code, sealed, mirrored = null))
        assertEquals(Zone.LEGS, opened.shared.snapshot.injections.single().site.zone)
    }

    @Test
    fun `a newer format asks to update`() {
        val documents = SyncDocuments.split(snapshot, now) +
            ("state" to gzip("""{"format":2,"updatedAt":"2026-12-02T09:15:30","rotation":{}}"""))
        val failure = assertFailsWith<SharedDataException> {
            SyncPlan.openShared(code, seal(documents), mirrored = null)
        }
        assertEquals(SharedDataError.NewerFormat, failure.error)
    }

    @Test
    fun `the same data as last time is skipped, new data is not`() {
        val sealed = seal(SyncDocuments.split(snapshot, now))
        val first = assertNotNull(SyncPlan.openShared(code, sealed, mirrored = null))
        // Sealing again uses a fresh nonce: the digest follows the data, not the ciphertext.
        assertNull(SyncPlan.openShared(code, seal(SyncDocuments.split(snapshot, now)), first.digest))
        val later = seal(SyncDocuments.split(snapshot, now.plusMinutes(5)))
        assertNotNull(SyncPlan.openShared(code, later, first.digest))
    }

    private fun seal(documents: Map<String, ByteArray>): Map<String, Sealed?> =
        documents.mapValues { (id, plain) -> FamilyCrypto.seal(code.key, plain, SyncPlan.aad(code, id)) }

    private fun gzip(text: String): ByteArray = ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
    }.toByteArray()
}
