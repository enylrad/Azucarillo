package es.enylrad.azucarillo.core.bodymap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzColors
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.FingerRound
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Recency
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone

/** The accent that represents each zone across the app. */
val Zone.accent: AzAccent
    get() = when (this) {
        Zone.ABDOMEN -> AzAccent.Abdomen
        Zone.ARMS -> AzAccent.Arms
        Zone.LEGS -> AzAccent.Legs
    }

/** How one point is drawn on a template, on the body or on a fingertip. */
@Immutable
data class SiteMark(
    val fill: Color,
    val content: Color,
    /** The point that goes next: drawn bigger, with a beating ring. */
    val pulse: Boolean = false,
    /** Turned off in settings: crossed out. */
    val crossed: Boolean = false,
    /** Already used in this round: a tick instead of the number. */
    val check: Boolean = false,
)

/**
 * Marks for the rotation view: the [next] site beats in the zone's color, sites used this round get
 * a tick, the rest show their number and disabled ones are crossed out.
 */
@Composable
fun rotationMarks(next: Site?, disabled: Set<Site>): (Site) -> SiteMark {
    val colors = AzucarilloTheme.colors
    return { site ->
        colors.rotationMark(
            color = site.zoneColor(colors.isDark),
            off = site in disabled,
            next = site == next,
            done = Rotation.isDoneThisRound(site, next),
        )
    }
}

/** [rotationMarks] for the fingertips: the same looks, in the fingers' color. */
@Composable
fun fingerRotationMarks(next: Fingertip?, disabled: Set<Fingertip>): (Fingertip) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val color = accentColors(AzAccent.Fingers, colors.isDark).main
    return { fingertip ->
        colors.rotationMark(
            color = color,
            off = fingertip in disabled,
            next = fingertip == next,
            done = next != null && FingerRound.isDone(fingertip, next),
        )
    }
}

/** Marks for the settings view: on sites in the zone's color, off sites crossed out. */
@Composable
fun enabledMarks(disabled: Set<Site>): (Site) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val dark = colors.isDark
    return { site ->
        if (site in disabled) colors.offMark() else SiteMark(site.zoneColor(dark), colors.onAccent)
    }
}

/** [enabledMarks] for the fingertips: the ones that are on in the fingers' color, the rest crossed out. */
@Composable
fun fingerEnabledMarks(disabled: Set<Fingertip>): (Fingertip) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val accent = accentColors(AzAccent.Fingers, colors.isDark)
    val on = SiteMark(accent.main, accent.onFill)
    return { fingertip -> if (fingertip in disabled) colors.offMark() else on }
}

/** Marks for picking a site: the [selected] one beats in the zone's color, the rest show their number. */
@Composable
fun selectionMarks(selected: Site?): (Site) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val dark = colors.isDark
    return { site ->
        if (site == selected) colors.chosenMark(site.zoneColor(dark)) else colors.plainMark()
    }
}

/** [selectionMarks] for the fingertips: the [selected] one beats in the fingers' color. */
@Composable
fun fingerSelectionMarks(selected: Fingertip?): (Fingertip) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val color = accentColors(AzAccent.Fingers, colors.isDark).main
    return { fingertip -> if (fingertip == selected) colors.chosenMark(color) else colors.plainMark() }
}

/** The color of each [Recency] on the control map, from hot (today) to cold (never). */
@Composable
fun recencyColor(recency: Recency): Color {
    val colors = AzucarilloTheme.colors
    val dark = colors.isDark
    return when (recency) {
        Recency.TODAY -> accentColors(AzAccent.Danger, dark).main
        Recency.THIS_WEEK -> accentColors(AzAccent.Gold, dark).main
        Recency.OLDER -> accentColors(AzAccent.Legs, dark).main
        Recency.NEVER -> colors.glassStrong
    }
}

/** A point of a rotation view, in its own [color]: turned [off], the [next] one, [done] this round or still to come. */
private fun AzColors.rotationMark(color: Color, off: Boolean, next: Boolean, done: Boolean): SiteMark = when {
    off -> offMark()
    next -> chosenMark(color)
    done -> SiteMark(color.copy(alpha = DONE_ALPHA), textPrimary, check = true)
    else -> plainMark()
}

/** A turned-off site: crossed out on plain glass. */
private fun AzColors.offMark() = SiteMark(glass, textMuted, crossed = true)

/** A site that's neither chosen nor off: its number on glass. */
private fun AzColors.plainMark() = SiteMark(glassStrong, textPrimary)

/** The site that goes next, or the one picked: it beats in its zone's [color]. */
private fun AzColors.chosenMark(color: Color) = SiteMark(color, onAccent, pulse = true)

private fun Site.zoneColor(dark: Boolean): Color = accentColors(zone.accent, dark).main

/** A site already used this round is a faded version of its zone's color. */
private const val DONE_ALPHA = 0.35f
