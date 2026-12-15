package es.enylrad.azucarillo.feature.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTimeStepper
import es.enylrad.azucarillo.core.designsystem.component.TimeStepperDescriptions
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import java.time.LocalTime

/** The small heading over each thing that can be corrected. */
@Composable
internal fun Caption(text: String) {
    AzText(text.uppercase(), style = AzucarilloTheme.typography.caption, color = AzucarilloTheme.colors.textMuted)
}

/** The recorded time under its heading. */
@Composable
internal fun TimeChoice(time: LocalTime, onTimeChange: (LocalTime) -> Unit) {
    Caption(stringResource(R.string.editor_time))
    AzTimeStepper(
        time = time,
        onTimeChange = onTimeChange,
        compact = true,
        descriptions = TimeStepperDescriptions(
            hourMinus = stringResource(R.string.editor_hour_minus),
            hourPlus = stringResource(R.string.editor_hour_plus),
            minuteMinus = stringResource(R.string.editor_minute_minus),
            minutePlus = stringResource(R.string.editor_minute_plus),
        ),
    )
}

/** Asks to delete the record; [ConfirmDeleteDialog] comes next. */
@Composable
internal fun DeleteButton(text: String, onClick: () -> Unit) {
    ProvideAccent(AzAccent.Danger) {
        AzButton(
            text = text,
            onClick = onClick,
            icon = Icons.Rounded.Delete,
            style = AzButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth().padding(top = AzSpacing.xLarge),
        )
    }
}

/** Last question before a record is gone for good. */
@Composable
internal fun ConfirmDeleteDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = title,
            actions = {
                AzButton(stringResource(R.string.editor_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.editor_delete_confirm), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(text, color = AzucarilloTheme.colors.textSecondary)
        }
    }
}
