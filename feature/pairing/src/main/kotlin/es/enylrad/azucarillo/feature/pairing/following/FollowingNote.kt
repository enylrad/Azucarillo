package es.enylrad.azucarillo.feature.pairing.following

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.sync.data.SyncError
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.sync.data.SyncStatus
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import es.enylrad.azucarillo.feature.pairing.R
import es.enylrad.azucarillo.feature.pairing.sharing.followingText
import es.enylrad.azucarillo.feature.pairing.sharing.relative
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/**
 * On a parent's phone, how fresh the child's data is ("Updated 5 minutes ago") and any problem
 * receiving it; meant to be embedded in the home screen. Shows nothing on the child's phone.
 */
@Composable
fun FollowingNote(modifier: Modifier = Modifier) {
    val viewModel: FollowingNoteViewModel = hiltViewModel()
    val status by viewModel.following.collectAsStateWithLifecycle()
    val following = status ?: return
    // Ticks, so "1 minute ago" keeps counting while the screen stays open.
    val now by produceState(Instant.now()) {
        while (true) {
            delay(TICK)
            value = Instant.now()
        }
    }
    FollowingNoteContent(following, now, modifier)
}

/** How fresh [following]'s data is as of [now], and any problem receiving it. */
@Composable
private fun FollowingNoteContent(following: SyncStatus.Following, now: Instant, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.hairline)) {
        AzText(
            following.lastUpdate?.let { stringResource(R.string.following_updated, relative(it, now)) }
                ?: stringResource(R.string.following_never),
            style = AzucarilloTheme.typography.caption,
            color = AzucarilloTheme.colors.textMuted,
        )
        following.problem?.let {
            AzText(
                stringResource(it.followingText()),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.danger.main,
            )
        }
    }
}

@HiltViewModel
internal class FollowingNoteViewModel @Inject constructor(sync: SyncRepository) : ViewModel() {
    val following: StateFlow<SyncStatus.Following?> = sync.following
        .stateIn(viewModelScope, WhileUiSubscribed, null)
}

/** [FollowingNoteContent] last updated [age] ago, with [problem] if any. */
@Composable
private fun PreviewFollowingNoteContent(age: Duration, problem: SyncError? = null) {
    val now = Instant.now()
    val lastUpdate = LocalDateTime.ofInstant(now.minus(age.toJavaDuration()), ZoneId.systemDefault())
    AzPreviewColumn {
        FollowingNoteContent(SyncStatus.Following(viewers = emptyList(), lastUpdate, problem), now)
    }
}

@PreviewLightDark
@Composable
private fun FollowingNoteContentPreview() {
    PreviewFollowingNoteContent(PreviewUpdateAge)
}

@PreviewLightDark
@Composable
private fun FollowingNoteContentProblemPreview() {
    PreviewFollowingNoteContent(PreviewStaleAge, problem = SyncError.Offline)
}

/** A fresh update, and one old enough to come with a problem. */
private val PreviewUpdateAge = 5.minutes
private val PreviewStaleAge = 3.hours

private val TICK = 30.seconds
