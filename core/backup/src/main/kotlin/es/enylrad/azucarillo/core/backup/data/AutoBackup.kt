package es.enylrad.azucarillo.core.backup.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.backup.model.BackupFiles
import es.enylrad.azucarillo.core.common.time.toStoredDateTime
import es.enylrad.azucarillo.core.common.time.toStoredText
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

private val Context.backupDataStore: DataStore<Preferences> by preferencesDataStore(name = AutoBackup.FILE_NAME)

/** The automatic backup's settings and how it went last time. */
data class AutoBackupState(
    /** The folder chosen for the daily copies, or null when the automatic backup is off. */
    val folder: Uri? = null,
    val folderName: String? = null,
    val lastBackup: LocalDateTime? = null,
    /** The last copy couldn't be written: the folder is gone or the app lost access to it. */
    val failed: Boolean = false,
)

/**
 * Keeps a copy of the data in a folder the user chose once (on the phone, or synced by a cloud
 * app): one file per day, rewritten after every change, keeping the newest [BackupFiles.KEEP].
 * The data only changes inside the app, so it backs up when something changes and on start.
 */
@Singleton
class AutoBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BackupRepository,
    private val rotation: RotationRepository,
) {
    private val dataStore = context.backupDataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    val state: Flow<AutoBackupState> = dataStore.data
        .map { prefs ->
            val folder = prefs[FOLDER]?.let(Uri::parse)
            AutoBackupState(
                folder = folder,
                folderName = folder?.let { runCatching { DocumentFile.fromTreeUri(context, it)?.name }.getOrNull() },
                lastBackup = prefs[LAST]?.toStoredDateTime(),
                failed = prefs[FAILED] ?: false,
            )
        }
        .distinctUntilChanged()
        // Naming the folder asks its document provider: never on the main thread.
        .flowOn(Dispatchers.IO)

    /** Starts backing up after each change; called once from the Application. */
    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            rotation.changes.debounce(DEBOUNCE).collect { backupNow() }
        }
    }

    /**
     * Turns the automatic backup on in [folder] (from the system folder picker) and backs up now;
     * returns whether that first copy worked.
     */
    suspend fun enable(folder: Uri): Boolean {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(folder, flags)
        val previous = dataStore.data.first()[FOLDER]?.let(Uri::parse)
        if (previous != null && previous != folder) release(previous)
        dataStore.edit {
            it[FOLDER] = folder.toString()
            it[FAILED] = false
        }
        return backupNow()
    }

    /** Turns the automatic backup off. The copies already made stay in the folder. */
    suspend fun disable() {
        dataStore.data.first()[FOLDER]?.let(Uri::parse)?.let(::release)
        dataStore.edit {
            it.remove(FOLDER)
            it.remove(FAILED)
        }
    }

    /** Writes today's copy if the automatic backup is on; returns whether it worked. */
    suspend fun backupNow(): Boolean = mutex.withLock {
        val folder = dataStore.data.first()[FOLDER]?.let(Uri::parse) ?: return@withLock false
        val ok = runCatching { writeDaily(folder) }.isSuccess
        dataStore.edit {
            it[FAILED] = !ok
            if (ok) it[LAST] = LocalDateTime.now().toStoredText()
        }
        ok
    }

    private suspend fun writeDaily(folder: Uri) {
        val dir = DocumentFile.fromTreeUri(context, folder)
        check(dir != null && dir.canWrite()) { "No access to $folder" }
        val name = BackupFiles.dailyName(LocalDate.now())
        val file = dir.findFile(name)
            ?: dir.createFile(MIME, name.removeSuffix(".json"))
            ?: error("Can't create $name")
        repository.write(repository.create(), file.uri)
        val files = dir.listFiles()
        BackupFiles.toPrune(files.mapNotNull { it.name }).forEach { old ->
            files.firstOrNull { it.name == old }?.delete()
        }
    }

    private fun release(folder: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { context.contentResolver.releasePersistableUriPermission(folder, flags) }
    }

    companion object {
        /** Holds a folder permission that doesn't survive a reinstall: kept out of Android backups. */
        const val FILE_NAME = "backup"
        private const val MIME = "application/json"
        private val DEBOUNCE = 2.seconds
        private val FOLDER = stringPreferencesKey("folder")
        private val LAST = stringPreferencesKey("last_backup")
        private val FAILED = booleanPreferencesKey("failed")
    }
}
