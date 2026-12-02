package es.enylrad.azucarillo.feature.pairing.sharing

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import es.enylrad.azucarillo.core.sync.data.SyncError
import es.enylrad.azucarillo.feature.pairing.R
import java.time.LocalDateTime
import java.time.ZoneId

/** "5 minutes ago", in the app's language; "just now" under a minute. */
@Composable
internal fun relative(time: LocalDateTime, now: Long = System.currentTimeMillis()): String {
    val then = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return if (now - then < DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.pairing_just_now)
    } else {
        DateUtils.getRelativeTimeSpanString(then, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }
}

/** What a problem means on a parent's phone. */
internal fun SyncError.followingText(): Int = when (this) {
    SyncError.Offline -> R.string.following_problem_offline
    SyncError.Revoked, SyncError.InvalidCode -> R.string.following_problem_revoked
    SyncError.NewerVersion -> R.string.following_problem_newer
    SyncError.Unreadable, SyncError.Failed -> R.string.following_problem_unreadable
}
