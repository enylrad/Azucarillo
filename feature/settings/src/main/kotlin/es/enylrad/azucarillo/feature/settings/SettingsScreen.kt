package es.enylrad.azucarillo.feature.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.icon
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzListRow
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzSwitch
import es.enylrad.azucarillo.core.designsystem.component.AzSwitchRow
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTimeStepper
import es.enylrad.azucarillo.core.designsystem.component.SectionHeader
import es.enylrad.azucarillo.core.designsystem.component.TimeStepperDescriptions
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.preferences.model.ParentAlerts
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.permission.rememberNotificationPermission
import es.enylrad.azucarillo.core.ui.text.timeLabel
import es.enylrad.azucarillo.feature.pairing.sharing.SharingSettingsSection
import es.enylrad.azucarillo.feature.settings.backup.BackupSettingsSection
import es.enylrad.azucarillo.feature.update.settings.UpdateSettingsSection
import java.time.LocalTime
import kotlin.time.Duration

@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSites: () -> Unit,
    onOpenFingerSetup: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val mealPlan by viewModel.mealPlan.collectAsStateWithLifecycle()
    val parentMode by viewModel.parentMode.collectAsStateWithLifecycle()
    val parentAlerts by viewModel.parentAlerts.collectAsStateWithLifecycle()
    val parent = parentMode ?: return
    // Turning reminders or alerts on asks for the system permission (Android 13+); refusing leaves
    // them off.
    val notificationPermission = rememberNotificationPermission()
    val withPermission: (Boolean, (Boolean) -> Unit) -> Unit = { enabled, apply ->
        if (enabled) notificationPermission.request(apply) else apply(false)
    }
    SettingsContent(
        parent = parent,
        versionName = viewModel.versionName,
        themeMode = themeMode,
        onThemeModeChange = viewModel::onThemeModeChange,
        mealPlan = mealPlan,
        onRemindersChange = { withPermission(it, viewModel::onRemindersChange) },
        parentAlerts = parentAlerts,
        onParentAlertsChange = { withPermission(it, viewModel::onParentAlertsChange) },
        onParentAlertMarginChange = viewModel::onParentAlertMarginChange,
        onMealReminderChange = viewModel::onMealReminderChange,
        onMealTimeChange = viewModel::onMealTimeChange,
        onOpenSites = onOpenSites,
        onOpenFingerSetup = onOpenFingerSetup,
        onBack = onBack,
        sharingSection = { SharingSettingsSection(it) },
        backupSection = { BackupSettingsSection(it) },
        updateSection = { UpdateSettingsSection(it) },
    )
}

/**
 * The settings, minus the sections that hold their own state: [sharingSection], [backupSection] and
 * [updateSection] come in from the route, each taking the modifier for its place in the list, so a
 * preview can leave them out.
 */
@Composable
private fun SettingsContent(
    parent: Boolean,
    versionName: String,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    mealPlan: MealPlan,
    onRemindersChange: (Boolean) -> Unit,
    parentAlerts: ParentAlerts,
    onParentAlertsChange: (Boolean) -> Unit,
    onParentAlertMarginChange: (Duration) -> Unit,
    onMealReminderChange: (Meal, Boolean) -> Unit,
    onMealTimeChange: (Meal, LocalTime) -> Unit,
    onOpenSites: () -> Unit,
    onOpenFingerSetup: () -> Unit,
    onBack: () -> Unit,
    sharingSection: @Composable (Modifier) -> Unit,
    backupSection: @Composable (Modifier) -> Unit,
    updateSection: @Composable (Modifier) -> Unit,
) {
    AppAccent(AzAccent.Brand)
    // Read through the configuration so the row updates when the language changes.
    val language = LocalConfiguration.current.locales[0].let { it.getDisplayLanguage(it) }
        .replaceFirstChar { it.titlecase() }
    var editingMeal by rememberSaveable { mutableStateOf<Meal?>(null) }
    AzScreen(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        backDescription = stringResource(R.string.settings_back),
    ) {
        if (parent) {
            // A parent's phone: the child comes first; points, reminders and backups are the child's.
            sharingSection(Modifier.azEntrance(0))
            ParentAlertsSection(parentAlerts, onParentAlertsChange, onParentAlertMarginChange, Modifier.azEntrance(1))
            Appearance(themeMode, onThemeModeChange, Modifier.azEntrance(2))
            General(versionName, language, Modifier.azEntrance(3))
            updateSection(Modifier.azEntrance(4))
            return@AzScreen
        }
        SectionHeader(stringResource(R.string.settings_rotation), Modifier.azEntrance(0))
        AzCard(Modifier.azEntrance(1)) {
            AzListRow(
                title = stringResource(R.string.settings_sites),
                subtitle = stringResource(R.string.settings_sites_summary),
                icon = Icons.Rounded.Tune,
                onClick = onOpenSites,
            )
            AzListRow(
                title = stringResource(R.string.settings_fingers),
                subtitle = stringResource(R.string.settings_fingers_summary),
                icon = Icons.Rounded.WaterDrop,
                onClick = onOpenFingerSetup,
            )
        }

        SectionHeader(stringResource(R.string.settings_reminders), Modifier.azEntrance(2))
        Reminders(
            mealPlan = mealPlan,
            onRemindersChange = onRemindersChange,
            onMealReminderChange = onMealReminderChange,
            onEditTime = { editingMeal = it },
            modifier = Modifier.azEntrance(3),
        )

        Appearance(themeMode, onThemeModeChange, Modifier.azEntrance(4))
        General(versionName, language, Modifier.azEntrance(5))

        sharingSection(Modifier.azEntrance(6))

        backupSection(Modifier.azEntrance(7))

        updateSection(Modifier.azEntrance(8))
    }
    editingMeal?.let { meal ->
        TimeDialog(
            meal = meal,
            initial = mealPlan.timeOf(meal),
            onDismiss = { editingMeal = null },
            onConfirm = { time ->
                onMealTimeChange(meal, time)
                editingMeal = null
            },
        )
    }
}

/** The meal reminders switch and, while it is on, each meal's own switch and time. */
@Composable
private fun Reminders(
    mealPlan: MealPlan,
    onRemindersChange: (Boolean) -> Unit,
    onMealReminderChange: (Meal, Boolean) -> Unit,
    onEditTime: (Meal) -> Unit,
    modifier: Modifier = Modifier,
) {
    AzCard(modifier) {
        AzSwitchRow(
            title = stringResource(R.string.settings_reminders_switch),
            subtitle = stringResource(R.string.settings_reminders_summary),
            icon = Icons.Rounded.Notifications,
            checked = mealPlan.remindersOn,
            onCheckedChange = onRemindersChange,
        )
        AnimatedVisibility(mealPlan.remindersOn) {
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall)) {
                Spacer(Modifier.height(AzSpacing.xxSmall))
                Meal.entries.forEach { meal ->
                    MealRow(
                        meal = meal,
                        time = mealPlan.timeOf(meal),
                        enabled = mealPlan.reminderOf(meal),
                        onEnabledChange = { onMealReminderChange(meal, it) },
                        onEditTime = { onEditTime(meal) },
                    )
                }
            }
        }
    }
}

/** A parent's phone: a warning when a meal goes by with no injection marked on the child's phone. */
@Composable
private fun ParentAlertsSection(
    alerts: ParentAlerts,
    onAlertsChange: (Boolean) -> Unit,
    onMarginChange: (Duration) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.settings_parent_alerts))
        AzCard {
            AzSwitchRow(
                title = stringResource(R.string.settings_parent_alerts_switch),
                subtitle = stringResource(R.string.settings_parent_alerts_summary),
                icon = Icons.Rounded.Notifications,
                checked = alerts.on,
                onCheckedChange = onAlertsChange,
            )
            AnimatedVisibility(alerts.on) {
                Column {
                    Spacer(Modifier.height(AzSpacing.large))
                    AzText(
                        stringResource(R.string.settings_parent_alerts_margin),
                        style = AzucarilloTheme.typography.title,
                    )
                    AzText(
                        text = stringResource(R.string.settings_parent_alerts_margin_summary),
                        style = AzucarilloTheme.typography.bodySmall,
                        color = AzucarilloTheme.colors.textSecondary,
                    )
                    Spacer(Modifier.height(AzSpacing.large))
                    AzSegmented(
                        options = ParentAlerts.MARGINS,
                        selected = alerts.margin,
                        onSelect = onMarginChange,
                        label = { marginLabel(it) },
                    )
                }
            }
        }
    }
}

/** "30 min", "1 h" or "1 h 30". */
@Composable
private fun marginLabel(margin: Duration): String = margin.toComponents { hours, minutes, _, _ ->
    when {
        hours == 0L -> stringResource(R.string.settings_parent_alerts_minutes, minutes)
        minutes == 0 -> stringResource(R.string.settings_parent_alerts_hours, hours)
        else -> stringResource(R.string.settings_parent_alerts_hours_minutes, hours, minutes)
    }
}

@Composable
private fun Appearance(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.settings_appearance))
        AzCard {
            AzText(stringResource(R.string.settings_theme), style = AzucarilloTheme.typography.title)
            AzText(
                text = stringResource(R.string.settings_theme_summary),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(AzSpacing.large))
            AzSegmented(
                options = ThemeMode.entries,
                selected = themeMode,
                onSelect = onThemeModeChange,
                label = { stringResource(it.labelRes()) },
            )
        }
    }
}

@Composable
private fun General(versionName: String, language: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.settings_general))
        AzCard {
            // The per-app language page exists from Android 13; before that the app follows the phone.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                AzListRow(
                    title = stringResource(R.string.settings_language),
                    subtitle = stringResource(R.string.settings_language_summary, language),
                    icon = Icons.Rounded.Language,
                    onClick = { context.openAppLanguageSettings() },
                )
            }
            AzListRow(
                title = stringResource(R.string.settings_version),
                subtitle = versionName,
                icon = Icons.Rounded.Info,
            )
        }
    }
}

/** One meal: its icon and name, its time (tap to change) and its own switch. */
@Composable
private fun MealRow(
    meal: Meal,
    time: LocalTime,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onEditTime: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
    ) {
        AzListRow(
            title = stringResource(meal.nameRes),
            subtitle = stringResource(R.string.settings_meal_time, timeLabel(time)),
            icon = meal.icon,
            onClick = onEditTime,
            trailing = {},
            modifier = Modifier.weight(1f),
        )
        val interaction = remember { MutableInteractionSource() }
        AzSwitch(
            checked = enabled,
            modifier = Modifier.toggleable(
                value = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = onEnabledChange,
            ),
        )
    }
}

@Composable
private fun TimeDialog(meal: Meal, initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    var time by rememberSaveable { mutableStateOf(initial) }
    AzDialog(
        onDismissRequest = onDismiss,
        title = stringResource(meal.nameRes),
        actions = {
            AzButton(stringResource(R.string.settings_cancel), onDismiss, style = AzButtonStyle.Ghost)
            AzButton(stringResource(R.string.settings_save), { onConfirm(time) })
        },
    ) {
        AzTimeStepper(
            time = time,
            onTimeChange = { time = it },
            descriptions = TimeStepperDescriptions(
                hourMinus = stringResource(R.string.settings_hour_minus),
                hourPlus = stringResource(R.string.settings_hour_plus),
                minuteMinus = stringResource(R.string.settings_minute_minus),
                minutePlus = stringResource(R.string.settings_minute_plus),
            ),
        )
    }
}

/** [SettingsContent] for a child's or a [parent]'s phone, with no-op callbacks and without the stateful sections. */
@Composable
private fun PreviewSettingsContent(
    parent: Boolean,
    mealPlan: MealPlan = PreviewRotation.mealPlan,
    parentAlerts: ParentAlerts = ParentAlerts(),
) {
    AzPreviewScreen {
        SettingsContent(
            parent = parent,
            versionName = PREVIEW_VERSION,
            themeMode = ThemeMode.System,
            onThemeModeChange = {},
            mealPlan = mealPlan,
            onRemindersChange = {},
            parentAlerts = parentAlerts,
            onParentAlertsChange = {},
            onParentAlertMarginChange = {},
            onMealReminderChange = { _, _ -> },
            onMealTimeChange = { _, _ -> },
            onOpenSites = {},
            onOpenFingerSetup = {},
            onBack = {},
            sharingSection = {},
            backupSection = {},
            updateSection = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsContentPreview() {
    PreviewSettingsContent(parent = false)
}

@PreviewLightDark
@Composable
private fun SettingsContentRemindersPreview() {
    val reminders = PreviewRotation.mealPlan.copy(remindersOn = true, reminders = mapOf(Meal.MID_MORNING to false))
    PreviewSettingsContent(parent = false, mealPlan = reminders)
}

@PreviewLightDark
@Composable
private fun SettingsContentParentPreview() {
    PreviewSettingsContent(parent = true)
}

@PreviewLightDark
@Composable
private fun SettingsContentParentAlertsOffPreview() {
    PreviewSettingsContent(parent = true, parentAlerts = ParentAlerts(on = false))
}

@PreviewLightDark
@Composable
private fun TimeDialogPreview() {
    AzPreviewScreen {
        TimeDialog(Meal.LUNCH, PreviewRotation.mealPlan.timeOf(Meal.LUNCH), onDismiss = {}, onConfirm = {})
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.System -> R.string.settings_theme_system
    ThemeMode.Light -> R.string.settings_theme_light
    ThemeMode.Dark -> R.string.settings_theme_dark
}

/**
 * The language is chosen in the system's per-app language page rather than in an in-app picker,
 * so Android stays the single source of truth (it also drives the locale config generated by AGP).
 */
private fun Context.openAppLanguageSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    startActivity(
        Intent(Settings.ACTION_APP_LOCALE_SETTINGS, "package:$packageName".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/** The version a preview shows; made up, so previews don't change on every release. */
private const val PREVIEW_VERSION = "1.0.0"
