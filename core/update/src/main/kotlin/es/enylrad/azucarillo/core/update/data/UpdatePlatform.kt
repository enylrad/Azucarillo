package es.enylrad.azucarillo.core.update.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.provider.Settings
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.update.model.AppRelease
import es.enylrad.azucarillo.core.update.model.UPDATE_REPOSITORY
import es.enylrad.azucarillo.core.update.model.UpdateError
import es.enylrad.azucarillo.core.update.model.UpdateException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

private const val UPDATES_DIR = "updates"

/**
 * Talks to GitHub Releases with the user's token and hands the APK to the system PackageInstaller.
 * On Android 12+ an app updating itself can skip the confirmation prompt (USER_ACTION_NOT_REQUIRED);
 * the very first time, and always on older versions, Android asks.
 */
@Singleton
class UpdatePlatform @Inject constructor(@ApplicationContext private val context: Context) {

    /** The raw JSON of the latest release of [UPDATE_REPOSITORY]. */
    suspend fun fetchLatest(token: String): String = withContext(Dispatchers.IO) {
        val connection = open("https://api.github.com/repos/$UPDATE_REPOSITORY/releases/latest", token)
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().use { it.readText() }

                HttpURLConnection.HTTP_UNAUTHORIZED,
                HttpURLConnection.HTTP_FORBIDDEN,
                -> throw UpdateException(UpdateError.BAD_TOKEN)

                HttpURLConnection.HTTP_NOT_FOUND -> throw UpdateException(UpdateError.NOT_FOUND)

                else -> throw UpdateException(UpdateError.NETWORK)
            }
        } catch (e: IOException) {
            throw UpdateException(UpdateError.NETWORK, e)
        } finally {
            connection.disconnect()
        }
    }

    /** Downloads the release's APK into the cache and returns its path. */
    suspend fun download(release: AppRelease, token: String, onProgress: (Float) -> Unit): String {
        val dir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val file = File(dir, "Azucarillo-${release.version}.apk")
        downloadAsset(release.apkUrl, token, file, release.apkSize, onProgress)
        return file.absolutePath
    }

    /**
     * Downloads a release asset of [UPDATE_REPOSITORY] into [file]. The asset endpoint redirects to
     * a signed storage URL that must be requested without the token (it rejects requests carrying
     * two credentials), so redirects are followed by hand. [expectedSize] <= 0 skips the size check.
     */
    suspend fun downloadAsset(
        url: String,
        token: String,
        file: File,
        expectedSize: Long,
        onProgress: (Float) -> Unit,
    ): Unit = withContext(Dispatchers.IO) {
        try {
            val asset = open(url, token).apply {
                setRequestProperty("Accept", "application/octet-stream")
                instanceFollowRedirects = false
            }
            val connection = when (asset.responseCode) {
                HttpURLConnection.HTTP_OK -> asset

                in REDIRECTS -> {
                    val location = asset.getHeaderField("Location") ?: throw UpdateException(UpdateError.DOWNLOAD)
                    asset.disconnect()
                    (URL(location).openConnection() as HttpURLConnection).apply {
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                    }
                }

                HttpURLConnection.HTTP_UNAUTHORIZED,
                HttpURLConnection.HTTP_FORBIDDEN,
                -> throw UpdateException(UpdateError.BAD_TOKEN)

                else -> throw UpdateException(UpdateError.DOWNLOAD)
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) throw UpdateException(UpdateError.DOWNLOAD)
                file.parentFile?.mkdirs()
                val total = expectedSize.takeIf { it > 0 } ?: connection.contentLengthLong
                var copied = 0L
                var reported = -1
                connection.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            // Report whole percentages only, to avoid flooding the UI state.
                            val percent = if (total > 0) (copied * PERCENT / total).toInt() else 0
                            if (percent != reported) {
                                reported = percent
                                onProgress(percent.toFloat() / PERCENT)
                            }
                        }
                    }
                }
                // A truncated download would fail later with a less useful error.
                if (expectedSize > 0 && copied != expectedSize) throw UpdateException(UpdateError.DOWNLOAD)
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            file.delete()
            throw UpdateException(UpdateError.NETWORK, e)
        } catch (e: UpdateException) {
            file.delete()
            throw e
        }
    }

    /**
     * Starts an install session for the APK at [path]. [onResult] receives null on success (the
     * process is usually replaced before it hears) or the reason it failed. Returns false when the
     * app may not install packages yet; the system page to allow it is opened instead.
     */
    fun install(path: String, onResult: (UpdateError?) -> Unit): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return false
        }
        pendingResult = onResult
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            val apk = File(path)
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            // Mutable: the installer adds the status extras to this intent.
            val callback = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, UpdateInstallReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(callback.intentSender)
        }
        return true
    }

    /** Deletes APKs left over from earlier downloads. */
    fun clearDownloads() {
        File(context.cacheDir, UPDATES_DIR).listFiles()?.forEach { it.delete() }
    }

    private fun open(url: String, token: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        return connection.apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
        }
    }

    internal companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE = 64 * 1024
        private const val GITHUB_API_VERSION = "2022-11-28"

        // Only one install session runs at a time; the receiver reports its outcome here.
        @Volatile
        private var pendingResult: ((UpdateError?) -> Unit)? = null

        fun report(error: UpdateError?) {
            pendingResult?.invoke(error)
            if (error != null) pendingResult = null
        }
    }
}

/** Receives the install session's status: a prompt the system wants shown, or the final result. */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val prompt = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                if (prompt == null) {
                    UpdatePlatform.report(UpdateError.INSTALL)
                } else {
                    context.startActivity(prompt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

            PackageInstaller.STATUS_SUCCESS -> UpdatePlatform.report(null)

            PackageInstaller.STATUS_FAILURE_ABORTED -> UpdatePlatform.report(UpdateError.CANCELLED)

            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
            -> UpdatePlatform.report(UpdateError.SIGNATURE)

            else -> UpdatePlatform.report(UpdateError.INSTALL)
        }
    }
}

/** HTTP 3xx: GitHub sends release assets from a redirect to its storage. */
private val REDIRECTS = 300..399
private const val PERCENT = 100
