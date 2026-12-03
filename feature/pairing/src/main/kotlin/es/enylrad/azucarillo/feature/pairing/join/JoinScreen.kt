package es.enylrad.azucarillo.feature.pairing.join

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.feature.pairing.R

/** A parent's phone pairs with the child's by scanning the QR it shows in its Settings. */
@Composable
internal fun JoinScreen(onBack: () -> Unit) {
    val viewModel: JoinViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // A parent's phone warns when another phone links (and, later, about missed meals), so it
    // asks for notifications when linking; linking goes ahead whatever the answer.
    var afterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        afterPermission?.invoke()
        afterPermission = null
    }
    val withNotifications: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            afterPermission = action
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }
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
    val colors = AzucarilloTheme.colors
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
            Mascot(MascotMood.Cheering, size = MascotSize)
            AzText(
                stringResource(R.string.join_text),
                style = AzucarilloTheme.typography.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        AzCard(Modifier.azEntrance(1)) {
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
                    color = colors.textSecondary,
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
        if (debug) {
            // Emulators can't scan another emulator's screen: debug builds also take the code as text.
            AzCard(Modifier.azEntrance(2)) {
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
        PrivacyNote(Modifier.azEntrance(3))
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
            size = LockIconSize,
        )
        AzText(
            stringResource(R.string.pairing_privacy),
            style = AzucarilloTheme.typography.bodySmall,
            color = AzucarilloTheme.colors.textSecondary,
        )
    }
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

private val MascotSize = 96.dp
private val LockIconSize = 18.dp
