package com.fabiantorrestech.mycalendarwidget.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fabiantorrestech.mycalendarwidget.R
import com.fabiantorrestech.mycalendarwidget.data.AutomationProfile
import com.fabiantorrestech.mycalendarwidget.data.CalendarInfo
import com.fabiantorrestech.mycalendarwidget.data.CycleUiStyle
import com.fabiantorrestech.mycalendarwidget.data.WidgetConfig
import com.fabiantorrestech.mycalendarwidget.data.WidgetStyle
import com.fabiantorrestech.mycalendarwidget.ui.sections.CalendarFilterSection
import com.fabiantorrestech.mycalendarwidget.ui.sections.ClickRoutingSection
import com.fabiantorrestech.mycalendarwidget.ui.sections.DensitySection
import com.fabiantorrestech.mycalendarwidget.ui.sections.DensityStyleControls
import com.fabiantorrestech.mycalendarwidget.ui.sections.EnumSegmentedRow
import com.fabiantorrestech.mycalendarwidget.ui.sections.IntSliderRow
import com.fabiantorrestech.mycalendarwidget.ui.sections.MonthTitleControls
import com.fabiantorrestech.mycalendarwidget.ui.sections.ResetSection
import com.fabiantorrestech.mycalendarwidget.ui.sections.StepSliderRow
import com.fabiantorrestech.mycalendarwidget.ui.sections.StyleSwitch
import com.fabiantorrestech.mycalendarwidget.ui.sections.TextStyleControls
import com.fabiantorrestech.mycalendarwidget.ui.sections.ToggleRow
import com.fabiantorrestech.mycalendarwidget.ui.sections.VisibleSettings

/** The editor's tabs, in order. Every one is shown for every style; each hides what its style ignores. */
enum class EditorTab(val label: String) {
    STYLE("Style"), LAYOUT("Layout"), HEADER("Header"), CALENDARS("Calendars"), BEHAVIOR("Behavior")
}

/** A group title inside a tab: small, in the accent colour. */
@Composable
internal fun TabGroupTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
    )
}

// ---------------------------------------------------------------- Style

@Composable
fun StyleTab(config: WidgetConfig, calendars: List<CalendarInfo>, onConfigChange: (WidgetConfig) -> Unit) {
    val visible = VisibleSettings.forStyle(config.widgetStyle)
    StyleTiles(config, onConfigChange)
    if (visible.densitySection) {
        DensityStyleControls(config = config, calendars = calendars, onConfigChange = onConfigChange)
    }
    // Under Density the Material You switch sits with the busy colour it feeds.
    TextStyleControls(config = config, onConfigChange = onConfigChange, showDynamicColor = !visible.densitySection)
}

/** The four styles as small pictures of themselves. Goes through StyleSwitch like the old dropdown. */
@Composable
private fun StyleTiles(config: WidgetConfig, onConfigChange: (WidgetConfig) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WidgetStyle.entries.forEach { style ->
            val selected = style == config.widgetStyle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .semantics { this.selected = selected }
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.RadioButton) { onConfigChange(StyleSwitch.applyStyle(config, style)) }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StyleSketch(style)
                    Text(
                        text = shortStyleName(style),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

internal fun shortStyleName(style: WidgetStyle): String = when (style) {
    WidgetStyle.AGENDA -> "Standard"
    WidgetStyle.GCAL -> "GCal 1"
    WidgetStyle.GCAL_LEFT -> "GCal 2"
    WidgetStyle.DENSITY -> "Density"
}

private val SketchBlue = Color(0xFF039BE5)
private val SketchGreen = Color(0xFF33B679)
private val SketchOrange = Color(0xFFF4511E)
private val SketchPurple = Color(0xFF8E24AA)
private val SketchYellow = Color(0xFFF6BF26)

/** A 44dp picture of a widget style: bars and chips, no text. Also used on the home screen's cards. */
@Composable
internal fun StyleSketch(style: WidgetStyle, size: Dp = 44.dp) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(MaterialTheme.colorScheme.surface)
            .padding(size / 7),
        contentAlignment = Alignment.Center
    ) {
        val unit = size / 11
        Column(verticalArrangement = Arrangement.spacedBy(unit), modifier = Modifier.fillMaxWidth()) {
            when (style) {
                WidgetStyle.AGENDA -> listOf(SketchBlue, SketchGreen, SketchYellow).forEach { c ->
                    Row(horizontalArrangement = Arrangement.spacedBy(unit / 1.5f)) {
                        Box(Modifier.width(unit / 2).height(unit * 1.8f).background(c))
                        Box(Modifier.weight(1f).height(unit * 1.8f).clip(RoundedCornerShape(2.dp)).background(line))
                    }
                }
                WidgetStyle.GCAL -> listOf(SketchBlue, SketchGreen, SketchOrange).forEach { c ->
                    Box(Modifier.fillMaxWidth().height(unit * 1.9f).clip(RoundedCornerShape(3.dp)).background(c))
                }
                WidgetStyle.GCAL_LEFT -> listOf(SketchPurple, SketchOrange, SketchBlue).forEachIndexed { i, c ->
                    Row(horizontalArrangement = Arrangement.spacedBy(unit / 1.5f), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(unit * 1.5f).clip(CircleShape)
                                .background(if (i == 0) accent else Color.Transparent)
                        )
                        Box(Modifier.weight(1f).height(unit * 1.9f).clip(RoundedCornerShape(3.dp)).background(c))
                    }
                }
                WidgetStyle.DENSITY -> {
                    listOf(listOf(2f, 1f, 3f), listOf(1f, 2f, 2f), listOf(3f, 2f)).forEachIndexed { row, parts ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            parts.forEachIndexed { i, w ->
                                Box(
                                    Modifier.weight(w).height(if (row == 0) unit * 2.2f else unit * 1.2f)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (i % 2 == 0) accent else line)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Layout

@Composable
fun LayoutTab(
    config: WidgetConfig,
    onConfigChange: (WidgetConfig) -> Unit,
    onApplyPreset: (AutomationProfile) -> Unit
) {
    val visible = VisibleSettings.forStyle(config.widgetStyle)

    if (visible.agendaText) {
        TabGroupTitle("Event text")
        StepperRow(
            label = "Title lines",
            description = "Longer titles wrap, then cut off",
            value = config.maxTitleLines,
            range = 1..3,
            onValueChange = { onConfigChange(config.copy(maxTitleLines = it)) }
        )
        StepperRow(
            label = "Detail lines",
            description = "The event description, when shown",
            value = config.maxDetailLines,
            range = 0..2,
            onValueChange = { onConfigChange(config.copy(maxDetailLines = it)) }
        )
        ToggleRow(
            label = "Show location",
            checked = config.showLocation,
            onCheckedChange = { onConfigChange(config.copy(showLocation = it)) }
        )
        ToggleRow(
            label = "Show description",
            checked = config.showDescription,
            onCheckedChange = { onConfigChange(config.copy(showDescription = it)) }
        )
    }

    // For Density the same range is the peek horizon and lives in Behavior.
    if (!visible.peekHorizon || visible.listBehaviour) TabGroupTitle("Days")
    if (!visible.peekHorizon) {
        IntSliderRow(
            label = "Days to look ahead",
            savedValue = config.daysAheadToLoad,
            range = 7..90,
            valueLabel = { "$it days" },
            onValueChangeFinished = { onConfigChange(config.copy(daysAheadToLoad = it)) }
        )
    }
    if (visible.listBehaviour) {
        ToggleRow(
            label = "Show empty days",
            description = "Include days with no events in the list",
            checked = config.showEmptyDays,
            onCheckedChange = { onConfigChange(config.copy(showEmptyDays = it)) }
        )
        ToggleRow(
            label = "Always show today",
            description = "Even when today has no events",
            checked = config.alwaysShowToday,
            onCheckedChange = { onConfigChange(config.copy(alwaysShowToday = it)) }
        )
    }
    if (visible.agendaText) {
        ToggleRow(
            label = "Repeat multi-day events",
            description = "Show them on every day they span",
            checked = config.showSpanningEventsEachDay,
            onCheckedChange = { onConfigChange(config.copy(showSpanningEventsEachDay = it)) }
        )
    }
    if (visible.listBehaviour) {
        TabGroupTitle("Spacing")
        ToggleRow(
            label = "Strict grid",
            description = "No outer padding, lines up with the launcher grid",
            checked = config.strictGridMode,
            onCheckedChange = { onConfigChange(config.copy(strictGridMode = it)) }
        )
    }

    if (visible.layoutProfiles) {
        TabGroupTitle("Quick presets")
        Text(
            text = "Text size and line counts in one tap. Also switchable from Tasker or MacroDroid.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        EnumSegmentedRow(
            options = AutomationProfile.entries,
            selected = config.activeProfile,
            label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
            onSelect = onApplyPreset
        )
        Text(
            text = "Automation intent: com.fabiantorrestech.mycalendarwidget.SET_PROFILE\n" +
                "Extra: profile = \"standard\" | \"dense\" | \"minimal\"",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A setting with − and + buttons around its value, for small whole-number ranges. */
@Composable
private fun StepperRow(
    label: String,
    description: String?,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedIconButton(onClick = { onValueChange(value - 1) }, enabled = value > range.first) {
            Icon(Icons.Filled.Remove, contentDescription = "Fewer ${label.lowercase()}")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(28.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        OutlinedIconButton(onClick = { onValueChange(value + 1) }, enabled = value < range.last) {
            Icon(Icons.Filled.Add, contentDescription = "More ${label.lowercase()}")
        }
    }
}

// ---------------------------------------------------------------- Header

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HeaderTab(
    config: WidgetConfig,
    onConfigChange: (WidgetConfig) -> Unit,
    cycleUiStyle: CycleUiStyle,
    onCycleStyleChange: (CycleUiStyle) -> Unit
) {
    val visible = VisibleSettings.forStyle(config.widgetStyle)
    if (visible.monthChrome) {
        MonthTitleControls(config = config, onConfigChange = onConfigChange)
    }

    TabGroupTitle("Buttons")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ButtonChip("Refresh", config.showRefreshButton) { onConfigChange(config.copy(showRefreshButton = it)) }
        ButtonChip("Quick add", config.showQuickAddFab) { onConfigChange(config.copy(showQuickAddFab = it)) }
    }
    if (visible.monthChrome) {
        Text(
            text = "Open calendar is always shown",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (visible.profilesEditable) {
        TabGroupTitle("Profile switcher")
        EnumSegmentedRow(
            options = CycleUiStyle.entries,
            selected = cycleUiStyle,
            label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
            onSelect = onCycleStyleChange
        )
        Text(
            text = "Shown when this widget has 2 or more profiles",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ButtonChip(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = on,
        onClick = { onChange(!on) },
        label = { Text(label) },
        leadingIcon = if (on) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else null
    )
}

// ---------------------------------------------------------------- Calendars

@Composable
fun CalendarsTab(
    config: WidgetConfig,
    calendars: List<CalendarInfo>,
    onConfigChange: (WidgetConfig) -> Unit,
    onToggleCalendar: (Long, Boolean) -> Unit
) {
    Spacer(modifier = Modifier.height(12.dp))
    CalendarFilterSection(
        config = config,
        calendars = calendars,
        onConfigChange = onConfigChange,
        onToggleCalendar = onToggleCalendar
    )
}

// ---------------------------------------------------------------- Behavior

@Composable
fun BehaviorTab(
    config: WidgetConfig,
    onConfigChange: (WidgetConfig) -> Unit,
    nameField: @Composable () -> Unit,
    profilesSummary: String,
    onOpenProfiles: () -> Unit,
    syncSummary: String?,
    onOpenSync: (() -> Unit)?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit
) {
    val visible = VisibleSettings.forStyle(config.widgetStyle)

    Spacer(modifier = Modifier.height(12.dp))
    ClickRoutingSection(config = config, onConfigChange = onConfigChange)

    TabGroupTitle("Refresh events")
    if (visible.syncInterval) {
        val syncSteps = listOf(0, 2, 5, 10, 15, 30)
        val syncIndex = syncSteps.indexOf(config.syncIntervalMinutes).coerceAtLeast(0)
        StepSliderRow(
            label = "Sync interval",
            steps = syncSteps,
            savedIndex = syncIndex,
            labelForIndex = { idx -> if (syncSteps[idx] == 0) "On change" else "Every ${syncSteps[idx]} min" },
            onIndexChangeFinished = { idx -> onConfigChange(config.copy(syncIntervalMinutes = syncSteps[idx])) }
        )
    } else {
        // The density style's cadence is fixed (WidgetSyncScheduler).
        Text(
            text = stringResource(R.string.advanced_density_sync_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }

    if (visible.densitySection) {
        Spacer(modifier = Modifier.height(12.dp))
        DensitySection(config = config, onConfigChange = onConfigChange)
    }

    TabGroupTitle("This widget")
    nameField()
    if (visible.profilesEditable) {
        NavRow(Icons.Filled.People, "Profiles", profilesSummary, onOpenProfiles)
    }
    if (onOpenSync != null) {
        NavRow(Icons.Filled.Link, "Sync with another widget", syncSummary ?: "Not synced", onOpenSync)
    }

    TabGroupTitle("Backup")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Export") }
        OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Import") }
    }
    ResetSection(onConfirmReset = onReset)
}

/** A tappable row that opens another screen or dialog: icon, title, summary, chevron. */
@Composable
internal fun NavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
