package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** What the four stepper buttons say to TalkBack. */
data class TimeStepperDescriptions(
    val hourMinus: String,
    val hourPlus: String,
    val minuteMinus: String,
    val minutePlus: String,
)

/**
 * Hour and minute steppers, simpler for a child than a clock face: the hour moves by one, the
 * minutes by five, both wrapping around. [compact] makes it smaller, for use inside a busy dialog.
 */
@Composable
fun AzTimeStepper(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    descriptions: TimeStepperDescriptions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = if (compact) AzucarilloTheme.typography.headline else AzucarilloTheme.typography.display
    val button = if (compact) CompactButtonSize else AzIconButtonDefaults.Size
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Stepper(
            value = time.format(HOUR),
            onMinus = { onTimeChange(time.minusHours(HOUR_STEP)) },
            onPlus = { onTimeChange(time.plusHours(HOUR_STEP)) },
            minusDescription = descriptions.hourMinus,
            plusDescription = descriptions.hourPlus,
            style = style,
            button = button,
        )
        AzText(":", style = style)
        Stepper(
            value = time.format(MINUTE),
            // The minutes wrap within the hour: the hour has its own stepper.
            onMinus = { onTimeChange(time.withMinute(time.minusMinutes(MINUTE_STEP).minute)) },
            onPlus = { onTimeChange(time.withMinute(time.plusMinutes(MINUTE_STEP).minute)) },
            minusDescription = descriptions.minuteMinus,
            plusDescription = descriptions.minutePlus,
            style = style,
            button = button,
        )
    }
}

@Composable
private fun Stepper(
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusDescription: String,
    plusDescription: String,
    style: TextStyle,
    button: Dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall),
    ) {
        AzIconButton(Icons.Rounded.Add, plusDescription, onPlus, size = button)
        AzText(value, style = style, textAlign = TextAlign.Center)
        AzIconButton(Icons.Rounded.Remove, minusDescription, onMinus, size = button)
    }
}

@PreviewLightDark
@Composable
private fun AzTimeStepperPreview() {
    val descriptions = TimeStepperDescriptions(
        hourMinus = "One hour less",
        hourPlus = "One hour more",
        minuteMinus = "Five minutes less",
        minutePlus = "Five minutes more",
    )
    AzPreviewColumn {
        AzTimeStepper(time = LocalTime.of(8, 30), onTimeChange = {}, descriptions = descriptions)
        AzTimeStepper(time = LocalTime.of(21, 0), onTimeChange = {}, descriptions = descriptions, compact = true)
    }
}

private const val HOUR_STEP = 1L
private const val MINUTE_STEP = 5L
private val HOUR = DateTimeFormatter.ofPattern("HH")
private val MINUTE = DateTimeFormatter.ofPattern("mm")
private val CompactButtonSize = 38.dp
