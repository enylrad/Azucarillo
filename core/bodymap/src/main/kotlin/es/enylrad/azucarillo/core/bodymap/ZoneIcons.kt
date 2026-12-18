package es.enylrad.azucarillo.core.bodymap

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.theme.AzIconFill

/*
 * The zone icons, drawn in code because Material has no icon for a tummy, an arm or a thigh.
 * Each is one silhouette, on a 24-unit canvas like Material's, with its details (muscle lines,
 * navel, kneecap) as thin shapes inside it: the even-odd fill turns them into holes, so the
 * icon still takes a single tint.
 */

/** The front of the torso, from the shoulders to the briefs, with the navel. */
internal val TummyIcon: ImageVector by lazy {
    zoneIcon(
        name = "Tummy",
        silhouette = "M5 2C7 1.5 17 1.5 19 2C20.5 4 20 7 18.5 9.5C18 11 18 13 18.6 15L19 16L19 21.5L13.5 21.5" +
            "Q12 19.3 10.5 21.5L5 21.5L5 16L5.4 15C6 13 6 11 5.5 9.5C4 7 3.5 4 5 2Z",
        details = listOf(
            "M7 6.3Q9.5 8.4 12 7.2Q14.5 8.4 17 6.3Q14.5 7.6 12 6.4Q9.5 7.6 7 6.3Z",
            "M11.65 7.6H12.35V11.6H11.65Z",
            "M9.9 8.95H11.45V9.65H9.9Z",
            "M12.55 8.95H14.1V9.65H12.55Z",
            "M10.1 10.95H11.45V11.65H10.1Z",
            "M12.55 10.95H13.9V11.65H12.55Z",
            "M12.65 13.4A0.65 0.65 0 1 1 11.35 13.4A0.65 0.65 0 1 1 12.65 13.4Z",
            "M5.4 15.45H18.6V16.15H5.4Z",
        ),
    )
}

/** An arm from the shoulder, with a wedge of the chest, down to the forearm. */
internal val ArmIcon: ImageVector by lazy {
    zoneIcon(
        name = "Arm",
        silhouette = "M1.5 1.5H8.5C11.5 2.5 12.8 5.5 13.4 9.9C14.8 12.8 17 15.5 19.4 18.4L16.4 20.8" +
            "C13.8 17.8 11 14.8 9.6 12.7C8.6 11 7.6 10 6.6 11.5L3.5 16C2 12 1.5 6 1.5 1.5Z",
        details = listOf(
            "M5.4 4.4Q9.3 3.6 10.8 7.8Q8.6 4.8 5.4 4.4Z",
            "M10.9 12.6Q12.4 13.1 13.1 11.6Q12.2 12.3 10.9 12.6Z",
        ),
    )
}

/** A leg from the hip to just below the knee: the injections go on the upper thigh, so no foot. */
internal val LegIcon: ImageVector by lazy {
    zoneIcon(
        name = "Leg",
        silhouette = "M5.5 1.5H16.5C18 4 17.8 8 16.5 11.5C16 13 15.6 14.5 15.6 15.5C16.6 16.5 16.6 18.5 15.6 19.5" +
            "L15.2 22.5H9.8L9.4 19.5C8.4 18.5 8.4 16.5 9.4 15.5C9 13 7.5 10 6.5 7.5C5.8 5.5 5.5 3.5 5.5 1.5Z",
        details = listOf(
            "M10.6 17.2Q12.5 14.8 14.4 17.2Q12.5 15.9 10.6 17.2Z",
            "M10 4Q9.6 9 12.2 13.4Q10.6 9 10 4Z",
        ),
    )
}

/** A silhouette with its [details] cut out of it; each detail must lie inside it and not overlap another. */
private fun zoneIcon(name: String, silhouette: String, details: List<String>): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = IconSize,
    defaultHeight = IconSize,
    viewportWidth = VIEWPORT_SIZE,
    viewportHeight = VIEWPORT_SIZE,
).addPath(
    pathData = addPathNodes(silhouette + details.joinToString(separator = "")),
    pathFillType = PathFillType.EvenOdd,
    fill = SolidColor(AzIconFill),
).build()

/** Material's icon size, so these sit beside its icons at the same scale. */
private val IconSize = 24.dp
private const val VIEWPORT_SIZE = 24f
