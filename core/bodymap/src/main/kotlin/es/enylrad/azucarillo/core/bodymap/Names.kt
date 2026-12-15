package es.enylrad.azucarillo.core.bodymap

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone

@get:StringRes
val Zone.nameRes: Int
    get() = when (this) {
        Zone.ABDOMEN -> R.string.zone_abdomen
        Zone.ARMS -> R.string.zone_arms
        Zone.LEGS -> R.string.zone_legs
    }

val Zone.icon: ImageVector
    get() = when (this) {
        Zone.ABDOMEN -> TummyIcon
        Zone.ARMS -> ArmIcon
        Zone.LEGS -> LegIcon
    }

@get:StringRes
val Side.nameRes: Int
    get() = when (this) {
        Side.LEFT -> R.string.side_left
        Side.RIGHT -> R.string.side_right
    }

/** The side in capitals, for the big "LEFT / RIGHT" label of the next injection. */
@get:StringRes
val Side.loudNameRes: Int
    get() = when (this) {
        Side.LEFT -> R.string.side_left_upper
        Side.RIGHT -> R.string.side_right_upper
    }

@get:StringRes
val Finger.nameRes: Int
    get() = when (this) {
        Finger.INDEX -> R.string.finger_index
        Finger.MIDDLE -> R.string.finger_middle
        Finger.RING -> R.string.finger_ring
        Finger.LITTLE -> R.string.finger_little
        Finger.THUMB -> R.string.finger_thumb
    }

@get:StringRes
val Meal.nameRes: Int
    get() = when (this) {
        Meal.BREAKFAST -> R.string.meal_breakfast
        Meal.MID_MORNING -> R.string.meal_mid_morning
        Meal.LUNCH -> R.string.meal_lunch
        Meal.AFTERNOON_SNACK -> R.string.meal_afternoon_snack
        Meal.DINNER -> R.string.meal_dinner
    }

val Meal.icon: ImageVector
    get() = when (this) {
        Meal.BREAKFAST -> Icons.Rounded.EmojiFoodBeverage
        Meal.MID_MORNING -> Icons.Rounded.BakeryDining
        Meal.LUNCH -> Icons.Rounded.LunchDining
        Meal.AFTERNOON_SNACK -> Icons.Rounded.Cookie
        Meal.DINNER -> Icons.Rounded.DinnerDining
    }

/** "Tummy, left side, point 3", for screen readers and history rows. */
@Composable
fun Site.describe(): String = stringResource(
    R.string.site_description,
    stringResource(zone.nameRes),
    stringResource(side.nameRes).lowercase(),
    number,
)

/** "Index finger, left hand", for screen readers and history rows. */
@Composable
fun Fingertip.describe(): String = stringResource(
    R.string.fingertip_description,
    stringResource(finger.nameRes),
    stringResource(side.nameRes).lowercase(),
)
