package es.enylrad.azucarillo.feature.pairing.join

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTextField
import es.enylrad.azucarillo.core.designsystem.component.Mascot
import es.enylrad.azucarillo.core.designsystem.component.MascotMood
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.ui.permission.rememberNotificationPermission
import es.enylrad.azucarillo.feature.pairing.R

/** A parent's phone pairs with the child's by scanning the QR it shows in its Settings. */
@Composable
internal fun JoinScreen(onBack: () -> Unit) {
    val viewModel: JoinViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // A parent's phone warns when another phone links and when a meal goes by without an injection,
    // so it asks for notifications when linking; linking goes ahead whatever the answer.
    val notificationPermission = rememberNotificationPermission()
    val withNotifications: (() -> Unit) -> Unit = { action -> notificationPermission.request { action() } }
    BackHandler(onBack = onBack)
    JoinContent(
        state = state,
        debug = context.isDebuggable(),
        onNameChange = viewModel::onNameChange,
        onScan = {
            withNotifications { context.scanQr(onCode = viewModel::onCode, onFailed = viewModel::onScanFailed) }
        },
        onTypedCodeChange = viewModel::onTypedCodeChange,
        onTypedCodeSubmit = { withNotifications { viewModel.onCode(state.typedCode) } },
        onBack = onBack,
    )
}

@Composable
private fun JoinContent(
    state: JoinUiState,
    debug: Boolean,
    onNameChange: (String) -> Unit,
    onScan: () -> Unit,
    onTypedCodeChange: (String) -> Unit,
    onTypedCodeSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    AppAccent(AzAccent.Arms)
    AzScreen(
        title = stringResource(R.string.join_title),
        onBack = onBack,
        backDescription = stringResource(R.string.join_back),
    ) {
        Column(
            Modifier.fillMaxWidth().azEntrance(0),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AzSpacing.medium),
        ) {
            Mascot(MascotMood.Cheering)
            AzText(
                stringResource(R.string.join_text),
                style = AzucarilloTheme.typography.body,
                color = AzucarilloTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        ScanCard(state, onNameChange, onScan, Modifier.azEntrance(1))
        if (debug) {
            TypedCodeCard(state, onTypedCodeChange, onTypedCodeSubmit, Modifier.azEntrance(2))
        }
        PrivacyNote(Modifier.azEntrance(3))
    }
}

/** The parent's name and the button that scans the child's code, with what went wrong last time. */
@Composable
private fun ScanCard(
    state: JoinUiState,
    onNameChange: (String) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AzCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.mediumPlus)) {
            AzTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.join_name),
                placeholder = stringResource(R.string.join_name_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                enabled = !state.busy,
            )
            AzText(
                stringResource(R.string.join_name_hint),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
            )
            AzButton(
                text = stringResource(R.string.join_scan),
                onClick = onScan,
                icon = Icons.Rounded.QrCodeScanner,
                loading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(state.problem != null) {
                state.problem?.let {
                    AzText(
                        stringResource(it.textRes()),
                        style = AzucarilloTheme.typography.bodySmall,
                        color = AzucarilloTheme.danger.main,
                    )
                }
            }
        }
    }
}

/** Emulators can't scan another emulator's screen: debug builds also take the code as text. */
@Composable
private fun TypedCodeCard(
    state: JoinUiState,
    onTypedCodeChange: (String) -> Unit,
    onTypedCodeSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AzCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
            AzTextField(
                value = state.typedCode,
                onValueChange = onTypedCodeChange,
                label = stringResource(R.string.join_debug_code),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
                enabled = !state.busy,
            )
            AzButton(
                text = stringResource(R.string.join_debug_submit),
                onClick = onTypedCodeSubmit,
                style = AzButtonStyle.Secondary,
                enabled = !state.busy && state.typedCode.isNotBlank(),
            )
        }
    }
}

@Composable
internal fun PrivacyNote(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = AzSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AzIcon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = AzucarilloTheme.colors.textSecondary,
            size = AzIconSize.xxSmall,
        )
        AzText(
            stringResource(R.string.pairing_privacy),
            style = AzucarilloTheme.typography.bodySmall,
            color = AzucarilloTheme.colors.textSecondary,
        )
    }
}

/** [JoinContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewJoinContent(state: JoinUiState, debug: Boolean = false) {
    AzPreviewScreen {
        JoinContent(
            state = state,
            debug = debug,
            onNameChange = {},
            onScan = {},
            onTypedCodeChange = {},
            onTypedCodeSubmit = {},
            onBack = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun JoinContentPreview() {
    PreviewJoinContent(JoinUiState())
}

@PreviewLightDark
@Composable
private fun JoinContentBusyPreview() {
    PreviewJoinContent(JoinUiState(name = PREVIEW_PARENT_NAME, busy = true))
}

@PreviewLightDark
@Composable
private fun JoinContentProblemPreview() {
    PreviewJoinContent(JoinUiState(name = PREVIEW_PARENT_NAME, problem = JoinProblem.Offline))
}

/** A debug build, which also takes the code as text. */
@PreviewLightDark
@Composable
private fun JoinContentDebugPreview() {
    PreviewJoinContent(JoinUiState(name = PREVIEW_PARENT_NAME, typedCode = PREVIEW_TYPED_CODE), debug = true)
}

private fun JoinProblem.textRes(): Int = when (this) {
    JoinProblem.NotACode -> R.string.join_error_not_code
    JoinProblem.InvalidCode -> R.string.join_error_invalid
    JoinProblem.Offline -> R.string.join_error_offline
    JoinProblem.NewerVersion -> R.string.join_error_newer
    JoinProblem.ScanFailed -> R.string.join_error_scan
    JoinProblem.Failed -> R.string.join_error_failed
}

/** Google's scanner UI (from Play services): no camera permission or camera code here. */
private fun Context.scanQr(onCode: (String) -> Unit, onFailed: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    GmsBarcodeScanning.getClient(this, options).startScan()
        .addOnSuccessListener { barcode -> barcode.rawValue?.let(onCode) ?: onFailed() }
        .addOnFailureListener { onFailed() }
}

private fun Context.isDebuggable(): Boolean = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

private const val PREVIEW_PARENT_NAME = "Mum"
private const val PREVIEW_TYPED_CODE = "azucarillo://pair?v=1&family=preview"
