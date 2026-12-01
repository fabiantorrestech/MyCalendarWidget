package com.fabiantorrestech.mycalendarwidget.ui.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabiantorrestech.mycalendarwidget.R
import com.fabiantorrestech.mycalendarwidget.data.CalendarInfo
import com.fabiantorrestech.mycalendarwidget.data.DensityCountMode
import com.fabiantorrestech.mycalendarwidget.data.DensityPeekFormat
import com.fabiantorrestech.mycalendarwidget.data.DensityStripMode
import com.fabiantorrestech.mycalendarwidget.data.DisplayMode
import com.fabiantorrestech.mycalendarwidget.data.FontMode
import com.fabiantorrestech.mycalendarwidget.data.HeaderNavStyle
import com.fabiantorrestech.mycalendarwidget.data.TypographyScale
import com.fabiantorrestech.mycalendarwidget.data.WidgetConfig
import com.fabiantorrestech.mycalendarwidget.data.WidgetFont
import kotlin.math.roundToInt

/**
 * The density style's look, under its style tile: display mode, strip colouring, peek
 * layout and header status, then the busy colour and tones (DensityLookControls).
 */
@Composable
fun DensityStyleControls(
    config: WidgetConfig,
    calendars: List<CalendarInfo>,
    onConfigChange: (WidgetConfig) -> Unit
) {
    Text(
        text = stringResource(R.string.density_profiles_locked),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
    )
    LabeledIntro(
        title = "Display Mode",
        body = "Auto follows the phone's grayscale setting. " +
            "Grayscale uses grays that stay apart in brightness. " +
            "E-ink is black and white with heavier marks, for low-resolution e-paper."
    )
    EnumSegmentedRow(
        options = DisplayMode.entries,
        selected = config.displayMode,
        label = { it.displayName },
        onSelect = { onConfigChange(config.copy(displayMode = it)) }
    )
    LabeledIntro(
        title = "Density Color Scheme",
        body = "Shape is a plain yes/no: is anything happening at those times.\n" +
            "Tonal (default) uses shades of one color, still sliced so events at the same time stay apart.\n" +
            "Detail carves out each event and colors it by its calendar."
    )
    EnumSegmentedRow(
        options = DensityStripMode.entries,
        selected = config.densityStripMode,
        label = { it.displayName },
        onSelect = { onConfigChange(config.copy(densityStripMode = it)) }
    )
    LabeledIntro(
        title = "Peek Layout",
        body = "How the tap-to-peek list groups its rows: headers per day, or a date on every row."
    )
    EnumSegmentedRow(
        options = DensityPeekFormat.entries,
        selected = config.densityPeekFormat,
        label = { it.displayName },
        onSelect = { onConfigChange(config.copy(densityPeekFormat = it)) }
    )
    LabeledIntro(
        title = "Density Header Status",
        body = "A quick-glance large text that shows what your day looks like according to your calendar."
    )
    EnumSegmentedRow(
        options = DensityCountMode.entries,
        selected = config.densityCountMode,
        label = { it.displayName },
        onSelect = { onConfigChange(config.copy(densityCountMode = it)) }
    )
    DensityLookControls(config = config, calendars = calendars, onConfigChange = onConfigChange)
}

/**
 * Where the month name lives in the list styles. "Scrolls with list" is the scroll-safe
 * title (the first list item, FloatingHeader); "Fixed at top" is the classic header, which
 * can name the wrong month once the list scrolls. Month navigation always needs the fixed
 * header, so it is offered under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthTitleControls(config: WidgetConfig, onConfigChange: (WidgetConfig) -> Unit) {
    SettingLabel("Month title", "Scrolling with the list means it never shows the wrong month")
    val options = listOf(false to "Scrolls with list", true to "Fixed at top")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        options.forEachIndexed { index, (fixed, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                selected = config.showMonthInHeader == fixed,
                onClick = { onConfigChange(config.copy(showMonthInHeader = fixed)) }
            ) { Text(label) }
        }
    }

    ToggleRow(
        label = "Month navigation",
        description = "Jump ahead by month; pins a fixed header",
        checked = config.headerNavEnabled,
        onCheckedChange = { onConfigChange(config.copy(headerNavEnabled = it)) }
    )
    val navStyles = listOf(HeaderNavStyle.ARROWS to "Arrows", HeaderNavStyle.CHIPS to "Month chips")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        navStyles.forEachIndexed { index, (style, label) ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = navStyles.size),
                selected = config.headerNavEnabled && config.headerNavStyle == style,
                enabled = config.headerNavEnabled,
                onClick = { onConfigChange(config.copy(headerNavStyle = style)) }
            ) { Text(label) }
        }
    }
    if (!config.headerNavEnabled) {
        Text(
            text = "Turn on Month navigation to choose a style",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Material You, one font for the whole widget and one text size. The size slider moves all
 * six scales together; the font chips set one universal font (Default clears it).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TextStyleControls(config: WidgetConfig, onConfigChange: (WidgetConfig) -> Unit, showDynamicColor: Boolean) {
    if (showDynamicColor) {
        ToggleRow(
            label = "Dynamic color",
            description = "Match your wallpaper (Material You, Android 12+)",
            checked = config.dynamicColor,
            onCheckedChange = { onConfigChange(config.copy(dynamicColor = it)) }
        )
    }

    SettingLabel("Font", null)
    val current = if (config.fontConfig.mode == FontMode.DEFAULT) WidgetFont.DEFAULT else config.fontConfig.universalFont
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WidgetFont.entries.forEach { font ->
            val selected = font == current
            FilterChip(
                selected = selected,
                onClick = {
                    val fontConfig = if (font == WidgetFont.DEFAULT) {
                        config.fontConfig.copy(mode = FontMode.DEFAULT)
                    } else {
                        config.fontConfig.copy(mode = FontMode.UNIVERSAL, universalFont = font)
                    }
                    onConfigChange(config.copy(fontConfig = fontConfig))
                },
                label = {
                    Text(
                        text = font.displayName,
                        fontFamily = when (font) {
                            WidgetFont.SERIF -> FontFamily.Serif
                            WidgetFont.MONOSPACE -> FontFamily.Monospace
                            else -> FontFamily.Default
                        },
                        fontWeight = if (font == WidgetFont.LIGHT) FontWeight.Light else null
                    )
                },
                leadingIcon = if (selected) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null
            )
        }
    }

    TextSizeSlider(config, onConfigChange)
}

@Composable
private fun TextSizeSlider(config: WidgetConfig, onConfigChange: (WidgetConfig) -> Unit) {
    val saved = config.typographyScale.eventNameScale
    var local by remember(saved) { mutableFloatStateOf(saved) }
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Text size", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                text = "${(local * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = {
                val s = local
                onConfigChange(config.copy(typographyScale = TypographyScale(s, s, s, s, s, s)))
            },
            valueRange = 0.7f..1.5f,
            steps = 7,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("Smaller", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Larger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A setting's name with an optional one-line explanation, above the control it labels. */
@Composable
fun SettingLabel(title: String, body: String?) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 12.dp, bottom = if (body == null) 8.dp else 2.dp)
    )
    if (body != null) {
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

/** A small titled paragraph introducing the control under it. */
@Composable
private fun LabeledIntro(title: String, body: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
    Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
