package es.enylrad.azucarillo.core.sync.data

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.AppRole
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.sync.model.FamilyCrypto
import es.enylrad.azucarillo.core.sync.model.PairingCode
import es.enylrad.azucarillo.core.sync.model.Sealed
import es.enylrad.azucarillo.core.sync.model.SharedDataError
import es.enylrad.azucarillo.core.sync.model.SharedDataException
import es.enylrad.azucarillo.core.sync.model.SyncDocuments
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What sharing looks like on this phone. */
sealed interface SyncStatus {
    /** This build has no Firebase configuration, so sharing can't be turned on. */
    data object Unavailable : SyncStatus

    data object Off : SyncStatus

    /** The child's phone shares its data with the parents' phones in [viewers]. */
    data class Sharing(
        val code: PairingCode,
        val viewers: List<LinkedPhone>,
        val lastSync: LocalDateTime?,
        val problem: SyncError?,
    ) : SyncStatus

    /**
     * A parent's phone follows the child's; [lastUpdate] is when the child's phone last sent its
     * data. [viewers] are all the phones following it, this one included.
     */
    data class Following(
        val viewers: List<LinkedPhone>,
        val lastUpdate: LocalDateTime?,
        val problem: SyncError?,
    ) : SyncStatus
}

/** A parent's phone that follows the child's, with the [name] it gave when it linked. */
data class LinkedPhone(val id: String, val name: String?, val thisPhone: Boolean)

enum class SyncError {
    /** No connection right now; it will try again. */
    Offline,

    /** The scanned code isn't valid, or that family no longer exists. */
    InvalidCode,

    /** The child's phone stopped sharing or made a new code. */
    Revoked,

    /** The data can't be decrypted: it wasn't sealed with this family's key. */
    Unreadable,

    /** The child's phone has a newer version of the app: update this one. */
    NewerVersion,

    Failed,
}

class SyncException(val error: SyncError, cause: Throwable? = null) : Exception(error.name, cause)

/**
 * Shares the child's data with the parents' phones through Firestore, end-to-end encrypted:
 * documents are sealed with the family key ([FamilyCrypto]) before they leave the child's phone
 * and opened only on the parents' phones, so the server only ever holds ciphertext. Every phone
 * signs in anonymously; nobody needs an account. Access rules: `firebase/firestore.rules`.
 *
 * The child's phone uploads after every change; a parent's phone listens and mirrors the data
 * into its own database, so its screens show it as if it were local.
 */
@Singleton
class SyncRepository @Inject internal constructor(
    /** Null when this build has no Firebase: sharing is then unavailable. */
    private val backend: SyncBackend?,
    private val store: SyncStore,
    private val rotation: RotationRepository,
    private val notifier: LinkedPhoneNotifier,
    private val preferences: UserPreferences,
) {
    private val auth: FirebaseAuth get() = requireNotNull(backend).auth
    private val db: FirebaseFirestore get() = requireNotNull(backend).db

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val viewers = MutableStateFlow<List<LinkedPhone>>(emptyList())
    private val problem = MutableStateFlow<SyncError?>(null)

    /** A digest of the last data mirrored on a parent's phone, to skip rewriting the same data. */
    @Volatile private var mirrored: Int? = null

    /** Whether this build can share at all: it needs the Firebase configuration, kept out of the repository. */
    val available: Boolean get() = backend != null

    val status: Flow<SyncStatus> = combine(
        store.family,
        store.lastSync,
        viewers,
        problem,
    ) { family, last, viewers, problem ->
        when {
            !available -> SyncStatus.Unavailable
            family == null -> SyncStatus.Off
            family.owner -> SyncStatus.Sharing(family.code, viewers, last, problem)
            else -> SyncStatus.Following(viewers, last, problem)
        }
    }

    val family: Flow<Family?> get() = if (available) store.family else flowOf(null)

    /**
     * True on a parent's phone: its data is a mirror of the child's, so screens show it read-only
     * and nothing that belongs to the child (its meal reminders) runs here.
     */
    val parentMode: Flow<Boolean> get() = family.map { it?.owner == false }.distinctUntilChanged()

    /** On a parent's phone, how fresh the mirror is; null on the child's phone. */
    val following: Flow<SyncStatus.Following?> get() = status.map { it as? SyncStatus.Following }.distinctUntilChanged()

    /** Starts uploading (child) or following (parent) for as long as the process lives. */
    fun start() {
        scope.launch { dropRestoredMirror() }
        if (!available) return
        scope.launch {
            store.family.collectLatest { family ->
                viewers.value = emptyList()
                problem.value = null
                mirrored = null
                when {
                    family == null -> Unit
                    family.owner -> share(family.code)
                    else -> follow(family.code)
                }
            }
        }
    }

    /** Child: creates a new family with a new key and starts sharing with it. */
    suspend fun startSharing(): PairingCode = mutex.withLock {
        ensureAvailable()
        val code = PairingCode.create()
        try {
            online {
                val uid = signIn()
                val family = familyRef(code)
                family.set(mapOf(FIELD_OWNER to uid, FIELD_CREATED_AT to FieldValue.serverTimestamp())).await()
                family.collection(PRIVATE).document(JOIN).set(mapOf(FIELD_SECRET to code.joinSecret)).await()
            }
        } catch (e: SyncException) {
            // Don't leave a half-made family behind (best effort, like stop()).
            scope.launch { runCatching { deleteFamily(code) } }
            throw e
        }
        store.save(Family(code, owner = true))
        code
    }

    /**
     * Child: stops sharing and deletes the family from the server, so the parents' phones stop
     * receiving data; its own data stays. Parent: stops following and deletes the mirrored data,
     * which was never this phone's.
     */
    suspend fun stop() = mutex.withLock {
        val family = store.family.first() ?: return@withLock
        store.clear()
        if (!family.owner) {
            clearMirror()
        }
        // Best effort: if there's no connection now, the server copy is only ciphertext anyway.
        scope.launch {
            runCatching { if (family.owner) deleteFamily(family.code) else leaveFamily(family.code) }
        }
    }

    /** Child: a new code and key; phones paired with the old one stop receiving data. */
    suspend fun newCode(): PairingCode {
        stop()
        return startSharing()
    }

    /** Parent: joins the family in [code] and downloads its data. Throws [SyncException]. */
    suspend fun join(code: PairingCode, name: String?) = mutex.withLock {
        ensureAvailable()
        var member = false
        try {
            online {
                val uid = signIn()
                val details = buildMap<String, Any> {
                    put(FIELD_SECRET, code.joinSecret)
                    put(FIELD_JOINED_AT, FieldValue.serverTimestamp())
                    name?.trim()?.take(NAME_MAX)?.takeIf { it.isNotEmpty() }?.let { put(FIELD_NAME, it) }
                }
                try {
                    familyRef(code).collection(MEMBERS).document(uid).set(details).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
                    throw SyncException(SyncError.InvalidCode, e)
                }
                member = true
                mirror(code, familyRef(code).collection(DATA).get(Source.SERVER).await())
            }
        } catch (e: SyncException) {
            // Linked but not following: the child's phone would list a phone that isn't there.
            // Best effort, like stop().
            if (member) scope.launch { runCatching { leaveFamily(code) } }
            throw e
        }
        store.save(Family(code, owner = false))
    }

    /** Parent: fetches the latest data from the server now, as before checking for a missed meal. */
    suspend fun refresh(): Boolean {
        val family = store.family.first()?.takeIf { !it.owner && available } ?: return false
        return try {
            online { mirrorIfCurrent(family.code, familyRef(family.code).collection(DATA).get(Source.SERVER).await()) }
            true
        } catch (_: SyncException) {
            false
        }
    }

    @OptIn(FlowPreview::class)
    private suspend fun share(code: PairingCode) = coroutineScope {
        launch { watchViewers(code, noticeNew = false) }
        val uploaded = mutableMapOf<String, Int>()
        rotation.changes.debounce(DEBOUNCE).collectLatest {
            if (retrying { upload(code, uploaded) }) store.setLastSync(LocalDateTime.now())
        }
    }

    private suspend fun upload(code: PairingCode, uploaded: MutableMap<String, Int>) = online {
        signIn()
        val documents = SyncDocuments.split(rotation.snapshot(), LocalDateTime.now())
        val data = familyRef(code).collection(DATA)
        val remote = data.get().await().documents.map { it.id }.toSet()
        val batch = db.batch()
        documents.forEach { (id, plain) ->
            // Months that didn't change aren't rewritten; the state always is, as a sign of life.
            if (id !in remote || uploaded[id] != plain.contentHashCode()) {
                val sealed = FamilyCrypto.seal(code.key, plain, aad(code, id))
                batch.set(
                    data.document(id),
                    mapOf(
                        FIELD_FORMAT to SyncDocuments.FORMAT,
                        FIELD_NONCE to Blob.fromBytes(sealed.nonce),
                        FIELD_DATA to Blob.fromBytes(sealed.data),
                        FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }
        (remote - documents.keys).filter(SyncDocuments::isDocumentId).forEach { batch.delete(data.document(it)) }
        batch.commit().await()
        uploaded.clear()
        documents.forEach { (id, plain) -> uploaded[id] = plain.contentHashCode() }
    }

    /**
     * Keeps [viewers] current. On a parent's phone ([noticeNew]), also warns about phones linked
     * since it last looked.
     */
    private suspend fun watchViewers(code: PairingCode, noticeNew: Boolean) {
        retrying {
            val thisUid = signIn()
            // With metadata changes, the server confirming what the cache had also arrives: that's
            // the first list to compare with, before any new phone can show up.
            val membersRef = familyRef(code).collection(MEMBERS)
            snapshots { membersRef.addSnapshotListener(MetadataChanges.INCLUDE, it) }.collect { members ->
                val phones = members.documents
                    .sortedBy { it.getTimestamp(FIELD_JOINED_AT) }
                    .map { LinkedPhone(it.id, it.getString(FIELD_NAME), thisPhone = it.id == thisUid) }
                viewers.value = phones
                // The cache may lack phones the server has; comparing with it would report them as new.
                if (noticeNew && !members.metadata.isFromCache) noticeNewPhones(phones)
            }
        }
    }

    private suspend fun noticeNewPhones(phones: List<LinkedPhone>) {
        val others = phones.filterNot { it.thisPhone }
        val ids = others.mapTo(mutableSetOf()) { it.id }
        // The first time, right after linking, every other phone was already there: nothing to warn about.
        val known = store.knownPhones()
        if (known != null) others.filter { it.id !in known }.forEach(notifier::newPhone)
        if (ids != known) store.setKnownPhones(ids)
    }

    private suspend fun follow(code: PairingCode) = coroutineScope {
        launch { watchViewers(code, noticeNew = true) }
        retrying {
            signIn()
            snapshots { familyRef(code).collection(DATA).addSnapshotListener(it) }.collect { snapshot ->
                mirrorIfCurrent(code, snapshot)
                problem.value = null
            }
        }
    }

    /**
     * [mirror] for a phone already following [code]: waits for any unlinking under way and skips the
     * data if it no longer follows that family, so a late reply can't bring back the child's data.
     */
    private suspend fun mirrorIfCurrent(code: PairingCode, snapshot: QuerySnapshot) = mutex.withLock {
        if (store.family.first()?.code == code) mirror(code, snapshot)
    }

    /** Opens the family's documents and writes them into this phone's database. */
    private suspend fun mirror(code: PairingCode, snapshot: QuerySnapshot) {
        val sealed = snapshot.documents.filter { SyncDocuments.isDocumentId(it.id) }
        // Nothing yet: the child's phone hasn't uploaded since it started sharing.
        if (sealed.none { it.id == SyncDocuments.STATE }) return
        val plain = sealed.associate { it.id to open(code, it) }
        if (plain[SyncDocuments.STATE] == null) throw SyncException(SyncError.Unreadable)
        val documents = plain.filterValues { it != null }.mapValues { it.value!! }
        val digest = documents.entries.sortedBy { it.key }.fold(0) { acc, (id, bytes) ->
            31 * (31 * acc + id.hashCode()) + bytes.contentHashCode()
        }
        if (digest == mirrored) return
        val shared = try {
            SyncDocuments.merge(documents)
        } catch (e: SharedDataException) {
            val error = if (e.error == SharedDataError.NewerFormat) SyncError.NewerVersion else SyncError.Unreadable
            throw SyncException(error, e)
        }
        rotation.restore(shared.snapshot)
        shared.updatedAt?.let { store.setLastSync(it) }
        mirrored = digest
    }

    private fun open(code: PairingCode, document: DocumentSnapshot): ByteArray? {
        val nonce = document.getBlob(FIELD_NONCE)?.toBytes() ?: return null
        val data = document.getBlob(FIELD_DATA)?.toBytes() ?: return null
        return FamilyCrypto.open(code.key, Sealed(nonce, data), aad(code, document.id))
    }

    private suspend fun deleteFamily(code: PairingCode) {
        signIn()
        val family = familyRef(code)
        val batch = db.batch()
        family.collection(DATA).get(Source.SERVER).await().documents.forEach { batch.delete(it.reference) }
        family.collection(MEMBERS).get(Source.SERVER).await().documents.forEach { batch.delete(it.reference) }
        batch.delete(family.collection(PRIVATE).document(JOIN))
        // Last: the rules check ownership against the family document as it was before the batch.
        batch.delete(family)
        batch.commit().await()
    }

    /**
     * A parent's phone restored from a backup keeps its role and the child's data, but not the
     * family key (it never leaves the phone), so it's back on the join screen holding a mirror it
     * can no longer follow. Delete it, as unlinking would have. Only a parent's phone gets here:
     * the join screen lets nobody record data of their own.
     */
    private suspend fun dropRestoredMirror() = mutex.withLock {
        val orphan = store.family.first() == null && preferences.role.first() == AppRole.Parent
        if (orphan && rotation.snapshot() != NO_DATA) clearMirror()
    }

    private suspend fun clearMirror() {
        mirrored = null
        rotation.restore(NO_DATA)
    }

    private suspend fun leaveFamily(code: PairingCode) {
        val uid = auth.currentUser?.uid ?: return
        familyRef(code).collection(MEMBERS).document(uid).delete().await()
    }

    /**
     * Runs [block] until it succeeds, waiting longer after each failure; gives up, returning false,
     * if access is gone for good.
     */
    private suspend fun retrying(block: suspend () -> Unit): Boolean {
        var wait = RETRY_FIRST
        while (true) {
            try {
                block()
                problem.value = null
                return true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = e.toSyncError()
                Log.w(TAG, "Sync failed: $error", e)
                problem.value = error
                if (error == SyncError.Revoked || error == SyncError.NewerVersion) return false
            }
            delay(wait)
            wait = (wait * RETRY_BACKOFF).coerceAtMost(RETRY_MAX)
        }
    }

    /** Runs [block], turning a missing connection into [SyncError.Offline] instead of waiting forever. */
    private suspend fun <T> online(block: suspend () -> T): T {
        val result = try {
            withTimeoutOrNull(NETWORK_TIMEOUT) { Result.success(block()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sync step failed", e)
            throw e as? SyncException ?: SyncException(e.toSyncError(), e)
        }
        // The Result wrapper tells a timeout apart from a block that returns null, as Task<Void>.await() does.
        if (result == null) {
            Log.w(TAG, "Sync step timed out")
            throw SyncException(SyncError.Offline)
        }
        return result.getOrThrow()
    }

    private suspend fun signIn(): String =
        auth.currentUser?.uid ?: requireNotNull(auth.signInAnonymously().await().user).uid

    private fun ensureAvailable() {
        if (!available) throw SyncException(SyncError.Failed)
    }

    private fun familyRef(code: PairingCode): DocumentReference = db.collection(FAMILIES).document(code.familyId)

    private fun aad(code: PairingCode, id: String) = "${code.familyId}/$id"

    private fun snapshots(
        listen: (EventListener<QuerySnapshot>) -> ListenerRegistration,
    ): Flow<QuerySnapshot> = callbackFlow {
        val registration = listen { value, error ->
            if (error != null) {
                close(error)
            } else if (value != null) {
                trySend(value)
            }
        }
        awaitClose { registration.remove() }
    }

    private fun Throwable.toSyncError(): SyncError = when (this) {
        is SyncException -> error

        is FirebaseNetworkException -> SyncError.Offline

        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            FirebaseFirestoreException.Code.NOT_FOUND,
            -> SyncError.Revoked

            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            -> SyncError.Offline

            else -> SyncError.Failed
        }

        else -> SyncError.Failed
    }

    private companion object {
        const val TAG = "AzucarilloSync"
        const val FAMILIES = "families"
        const val PRIVATE = "private"
        const val JOIN = "join"
        const val MEMBERS = "members"
        const val DATA = "data"

        // Document fields. The access rules (firebase/firestore.rules) check them by these names.
        const val FIELD_OWNER = "owner"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_SECRET = "secret"
        const val FIELD_JOINED_AT = "joinedAt"
        const val FIELD_NAME = "name"
        const val FIELD_FORMAT = "v"
        const val FIELD_NONCE = "nonce"
        const val FIELD_DATA = "data"
        const val FIELD_UPDATED_AT = "updatedAt"
        const val NAME_MAX = 40
        val DEBOUNCE = 1500.milliseconds
        val NETWORK_TIMEOUT = 20.seconds
        val RETRY_FIRST = 30.seconds
        val RETRY_MAX = 15.minutes

        /** Each failed retry waits this many times longer than the one before, up to [RETRY_MAX]. */
        const val RETRY_BACKOFF = 2

        /** What a parent's phone holds when it follows no family: nothing of the child's. */
        val NO_DATA = RotationSnapshot(injections = emptyList(), state = RotationState(), mealPlan = MealPlan())
    }
}
