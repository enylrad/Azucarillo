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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import java.time.LocalTime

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
    val minutes = time.hour * MINUTES_PER_HOUR + time.minute
    fun set(value: Int) = onTimeChange(LocalTime.of(value / MINUTES_PER_HOUR, value % MINUTES_PER_HOUR))
    val hourStart = time.hour * MINUTES_PER_HOUR
    val minuteOfHour = time.minute
    val style = if (compact) AzucarilloTheme.typography.headline else AzucarilloTheme.typography.display
    val button = if (compact) CompactButtonSize else ButtonSize
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Stepper(
            value = "%02d".format(time.hour),
            onMinus = { set((minutes - MINUTES_PER_HOUR + DAY) % DAY) },
            onPlus = { set((minutes + MINUTES_PER_HOUR) % DAY) },
            minusDescription = descriptions.hourMinus,
            plusDescription = descriptions.hourPlus,
            style = style,
            button = button,
        )
        AzText(":", style = style)
        Stepper(
            value = "%02d".format(time.minute),
            onMinus = { set(hourStart + (minuteOfHour - STEP + MINUTES_PER_HOUR) % MINUTES_PER_HOUR) },
            onPlus = { set(hourStart + (minuteOfHour + STEP) % MINUTES_PER_HOUR) },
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

private const val MINUTES_PER_HOUR = 60
private const val DAY = 24 * MINUTES_PER_HOUR
private val ButtonSize = 46.dp
private val CompactButtonSize = 38.dp
private const val STEP = 5
