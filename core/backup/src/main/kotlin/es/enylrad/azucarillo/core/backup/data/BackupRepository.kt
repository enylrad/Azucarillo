package es.enylrad.azucarillo.core.backup.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.backup.model.Backup
import es.enylrad.azucarillo.core.backup.model.BackupCodec
import es.enylrad.azucarillo.core.backup.model.BackupError
import es.enylrad.azucarillo.core.backup.model.BackupException
import es.enylrad.azucarillo.core.common.AppInfo
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Makes, writes, reads and restores backups. Files go wherever the user picks through the system
 * file picker (the phone, Drive, any cloud app): the app itself never talks to a server.
 */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val rotation: RotationRepository,
    private val preferences: UserPreferences,
    private val appInfo: AppInfo,
) {

    suspend fun create(): Backup = Backup.of(
        snapshot = rotation.snapshot(),
        theme = preferences.themeMode.first(),
        appVersion = appInfo.versionName,
        now = LocalDateTime.now(),
    )

    /** Writes a fresh backup to [uri], replacing what was there. Throws [IOException] if it can't. */
    suspend fun export(uri: Uri) = write(create(), uri)

    suspend fun write(backup: Backup, uri: Uri) = withContext(Dispatchers.IO) {
        val bytes = BackupCodec.encode(backup).toByteArray(Charsets.UTF_8)
        // "wt" truncates an existing file; some providers only know "w", which is fine for a new one.
        val stream = try {
            context.contentResolver.openOutputStream(uri, MODE_TRUNCATE)
        } catch (_: FileNotFoundException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } ?: context.contentResolver.openOutputStream(uri, MODE_WRITE) ?: throw IOException("Can't open $uri")
        stream.use { it.write(bytes) }
    }

    /** Reads the backup in [uri], or throws [BackupException] saying why it can't. */
    suspend fun read(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val text = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readNBytesCompat(MAX_BYTES + 1)
                if (bytes.size > MAX_BYTES) throw BackupException(BackupError.Unreadable)
                bytes.toString(Charsets.UTF_8)
            }
        } catch (e: IOException) {
            throw BackupException(BackupError.Unreadable, e)
        } catch (e: SecurityException) {
            throw BackupException(BackupError.Unreadable, e)
        } ?: throw BackupException(BackupError.Unreadable)
        BackupCodec.decode(text)
    }

    /** Replaces the history, rotation, meal plan and theme with [backup]'s. Reminders follow on their own. */
    suspend fun restore(backup: Backup) {
        rotation.restore(backup.toSnapshot())
        preferences.setThemeMode(backup.themeMode())
    }

    private companion object {
        /** Years of injections are well under 1 MB; anything far bigger isn't a backup. */
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}

/** `InputStream.readNBytes` is Android 13+; this reads up to [limit] bytes on every version. */
private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(READ_BUFFER_BYTES)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

private const val READ_BUFFER_BYTES = 16 * 1024

/** [android.content.ContentResolver.openOutputStream] modes: write over the file, or just write. */
private const val MODE_TRUNCATE = "wt"
private const val MODE_WRITE = "w"
