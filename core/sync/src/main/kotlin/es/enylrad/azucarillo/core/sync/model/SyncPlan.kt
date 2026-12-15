package es.enylrad.azucarillo.core.sync.model

/** What the child's phone writes to the family's documents and deletes from them, by id. */
data class UploadPlan(val write: Set<String>, val delete: Set<String>)

/**
 * The phones to warn about on a parent's phone, and the linked phones to remember for next time;
 * [remember] is null when the remembered set is already right.
 */
data class NewPhones(val notify: Set<String>, val remember: Set<String>?)

/** The family's data opened on a parent's phone; [digest] tells one version of it from another. */
class OpenedShared(val shared: SharedData, val digest: Int)

/**
 * The decisions behind sharing, apart from Firestore: what the child's phone uploads, which linked
 * phones a parent's phone warns about, and how a parent's phone opens what it downloads.
 */
internal object SyncPlan {

    /** The associated data sealed with document [id], so a document can't be passed off as another. */
    fun aad(code: PairingCode, id: String): String = "${code.familyId}/$id"

    /**
     * Which [documents] to write and which [remote] ones to delete. A document is written when the
     * server lacks it or it changed since it was [uploaded] (content hashes by id). The state holds
     * when it was made, so it is always rewritten, as a sign of life. Only ids that are ours are
     * deleted.
     */
    fun uploadPlan(
        documents: Map<String, ByteArray>,
        remote: Set<String>,
        uploaded: Map<String, Int>,
    ): UploadPlan {
        val write = documents.filter { (id, plain) -> id !in remote || uploaded[id] != plain.contentHashCode() }.keys
        val delete = (remote - documents.keys).filterTo(mutableSetOf(), SyncDocuments::isDocumentId)
        return UploadPlan(write, delete)
    }

    /**
     * Which of the linked [phones] are new since the [known] ones, leaving out [thisPhone]. The first
     * time ([known] is null), right after linking, every other phone was already there: nothing is new.
     */
    fun newPhones(phones: Set<String>, thisPhone: String, known: Set<String>?): NewPhones {
        val others = phones - thisPhone
        val notify = if (known == null) emptySet() else others - known
        return NewPhones(notify, remember = others.takeIf { it != known })
    }

    /**
     * Opens the family's [sealed] documents, by id; a null one lacks its sealed fields. Returns null
     * when there is nothing to mirror: no state yet (the child's phone hasn't uploaded since it started
     * sharing) or the same data as [mirrored], the digest of the last data mirrored. Ids that aren't
     * ours are ignored and a month that doesn't open is skipped. Throws [SharedDataException] when the
     * state doesn't open or anything is from a newer format.
     */
    fun openShared(code: PairingCode, sealed: Map<String, Sealed?>, mirrored: Int?): OpenedShared? {
        val ours = sealed.filterKeys(SyncDocuments::isDocumentId)
        if (SyncDocuments.STATE !in ours) return null
        val documents = buildMap {
            ours.forEach { (id, document) ->
                document?.let { FamilyCrypto.open(code.key, it, aad(code, id)) }?.let { put(id, it) }
            }
        }
        if (SyncDocuments.STATE !in documents) throw SharedDataException(SharedDataError.Unreadable)
        val digest = documents.toSortedMap().map { (id, plain) -> id to plain.contentHashCode() }.hashCode()
        if (digest == mirrored) return null
        return OpenedShared(SyncDocuments.merge(documents), digest)
    }
}
