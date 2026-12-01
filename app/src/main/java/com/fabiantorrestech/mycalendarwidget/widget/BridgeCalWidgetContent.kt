package com.fabiantorrestech.mycalendarwidget.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import com.fabiantorrestech.mycalendarwidget.data.CycleUiStyle
import com.fabiantorrestech.mycalendarwidget.data.FontCategory
import com.fabiantorrestech.mycalendarwidget.data.FontMode
import com.fabiantorrestech.mycalendarwidget.data.HeaderNavStyle
import com.fabiantorrestech.mycalendarwidget.data.WidgetProfileEntry
import com.fabiantorrestech.mycalendarwidget.data.WidgetStyle
import com.fabiantorrestech.mycalendarwidget.data.density.DensitySnapshot
import com.fabiantorrestech.mycalendarwidget.data.density.ColorMath
import com.fabiantorrestech.mycalendarwidget.widget.density.DensitySpecBuilder
import com.fabiantorrestech.mycalendarwidget.widget.density.DensityWidgetContent
import com.fabiantorrestech.mycalendarwidget.widget.peek.PeekOverlay
import com.fabiantorrestech.mycalendarwidget.widget.peek.SetPeekAction
import com.fabiantorrestech.mycalendarwidget.widget.peek.peekOpenKey
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.ColorFilter
import androidx.glance.unit.ColorProvider
import com.fabiantorrestech.mycalendarwidget.R
import com.fabiantorrestech.mycalendarwidget.data.CalendarEvent
import com.fabiantorrestech.mycalendarwidget.data.WidgetConfig
import com.fabiantorrestech.mycalendarwidget.data.WidgetFont
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JvmTextStyle
import java.util.Locale
import com.fabiantorrestech.mycalendarwidget.data.DisplayMode
import android.widget.RemoteViews
import androidx.glance.appwidget.AndroidRemoteViews

internal fun WidgetConfig.glanceFont(category: FontCategory): androidx.glance.text.FontFamily? =
    fontConfig.resolve(category).glanceFamilyName?.let { androidx.glance.text.FontFamily(it) }

private data class DayEventRenderItem(
    val date: LocalDate,
    val event: CalendarEvent
) {
    val itemId: Long = dayEventItemId(date, event.id)
}

@Composable
fun BridgeCalWidgetContent(
    eventsByDay: Map<LocalDate, List<CalendarEvent>>,
    config: WidgetConfig,
    context: Context,
    glanceId: GlanceId,
    profiles: List<WidgetProfileEntry> = emptyList(),
    activeProfileId: String = "",
    cycleUiStyle: CycleUiStyle = CycleUiStyle.PILL,
    densitySnapshot: DensitySnapshot? = null,
    displayMode: DisplayMode = DisplayMode.COLOR,
    use24Hour: Boolean = false,
    peekOpen: Boolean = false,
    /** True while the peek's calendar query has not answered yet (density only). */
    peekEventsLoading: Boolean = false
) {
    // The style dispatch is exhaustive with no `else`: a new WidgetStyle must be given an
    // explicit arm here rather than silently rendering as the agenda list.
    when (config.widgetStyle) {
        WidgetStyle.DENSITY -> {
            // One Box, two layers: the density renderer (which becomes a ghosted strip
            // and nothing else once the peek opens) and, above it, the peek sheet. The
            // sheet lives in `widget/peek/` and the renderer in `widget/density/`; only
            // this dispatcher knows about both, which is what keeps the density pipeline
            // free of event content by construction (G1) — DensityWidgetContent is never
            // handed `eventsByDay` at all.
            // Computed once here rather than separately in DensityWidgetContent and
            // PeekOverlay: both need the identical palette (the sheet's DATED date pill
            // must sit on the exact ground the strip's own pill tint uses), and this is
            // the one place that already knows about both packages.
            val isDark = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val densityPalette = DensitySpecBuilder.palette(
                config = config,
                isDark = isDark,
                background = GlanceTheme.colors.widgetBackground.getColor(context).toArgb(),
                onSurface = GlanceTheme.colors.onSurface.getColor(context).toArgb(),
                primary = GlanceTheme.colors.primary.getColor(context).toArgb(),
                display = displayMode
            )
            if (DensityFlip.flips(config, peekOpen)) {
                // The launcher swaps the two pages on a timer (doc/adr/0004). Every redraw
                // rebuilds the flipper's children, which puts it back on the strip page, so
                // the agenda page's close goes back to the strip simply by redrawing.
                val flipper = RemoteViews(context.packageName, DensityFlip.layoutFor(displayMode)).apply {
                    setInt(R.id.density_flipper, "setFlipInterval", DensityFlip.intervalMillis(config))
                }
                AndroidRemoteViews(flipper, R.id.density_flipper, GlanceModifier.fillMaxSize()) {
                    Box(modifier = GlanceModifier.fillMaxSize()) {
                        DensityWidgetContent(
                            snapshot = densitySnapshot,
                            config = config,
                            context = context,
                            palette = densityPalette,
                            use24Hour = use24Hour,
                            peekOpen = false,
                            stripAction = actionRunCallback<SetPeekAction>(actionParametersOf(peekOpenKey to true))
                        )
                    }
                    Box(modifier = GlanceModifier.fillMaxSize()) {
                        DensityWidgetContent(
                            snapshot = densitySnapshot,
                            config = config,
                            context = context,
                            palette = densityPalette,
                            use24Hour = use24Hour,
                            peekOpen = true
                        )
                        PeekOverlay(
                            eventsByDay = eventsByDay,
                            loading = peekEventsLoading,
                            config = config,
                            context = context,
                            use24Hour = use24Hour,
                            palette = densityPalette,
                            scrolls = false
                        )
                    }
                }
                return
            }
            Box(modifier = GlanceModifier.fillMaxSize()) {
                DensityWidgetContent(
                    snapshot = densitySnapshot,
                    config = config,
                    context = context,
                    palette = densityPalette,
                    use24Hour = use24Hour,
                    peekOpen = peekOpen,
                    // Supplied from here because `widget/density/` may not reference the
                    // peek package; the renderer only knows "the strip runs this". Null
                    // while the peek is open: the sheet layered on top owns every touch,
                    // so the strip underneath must not also carry a click target.
                    stripAction = if (peekOpen) {
                        null
                    } else {
                        actionRunCallback<SetPeekAction>(actionParametersOf(peekOpenKey to true))
                    }
                )
                if (peekOpen) {
                    PeekOverlay(
                        eventsByDay = eventsByDay,
                        loading = peekEventsLoading,
                        config = config,
                        context = context,
                        use24Hour = use24Hour,
                        // The same palette the ghosted strip behind the sheet was drawn
                        // from, so the DATED date pill and the strip agree on their ground.
                        palette = densityPalette
                    )
                }
            }
        }

        WidgetStyle.AGENDA, WidgetStyle.GCAL, WidgetStyle.GCAL_LEFT -> {
            val rootPadding = if (config.strictGridMode) 0.dp else 8.dp
            val rootModifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(24.dp)
                .padding(rootPadding)
            val listContext = ListContext(
                nowMillis = System.currentTimeMillis(),
                today = LocalDate.now(),
                zone = java.time.ZoneId.systemDefault(),
                use24Hour = use24Hour,
                locale = Locale.getDefault(),
                widgetBackground = GlanceTheme.colors.widgetBackground.getColor(context).toArgb()
            )

            // Suppress the first month's inline header only when the month is already
            // visible in the widget header (via static title or nav). When both are off,
            // the list shows all month headers — matching Google Calendar's style.
            val suppressFirstMonth = config.showMonthInHeader || config.headerNavEnabled
            val firstDisplayedMonth = if (suppressFirstMonth) {
                eventsByDay.keys.firstOrNull()?.let { YearMonth.of(it.year, it.month) }
            } else null

            // When neither month text nor nav controls occupy the header, the buttons float
            // as an overlay so the list can use the full widget height.
            val floatingMode = !config.showMonthInHeader && !config.headerNavEnabled
            val floatingContentTopInset = floatingContentTopInset(config, profiles, cycleUiStyle)
            // Floating mode: the first month title shares the buttons' line and
            // scrolls away with the list (FloatingHeader), so it leaves the buttons room.
            val firstTitleEndReserve: Dp? =
                if (FloatingHeader.titleBesideButtons(config, profiles.size)) {
                    FloatingHeader.titleEndReserveDp(config).dp
                } else null

            if (floatingMode) {
                Box(modifier = rootModifier) {
                    if (eventsByDay.isEmpty()) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .padding(top = floatingContentTopInset),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No upcoming events",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = (14 * config.typographyScale.detailScale).sp,
                                    fontFamily = config.glanceFont(FontCategory.DETAIL)
                                )
                            )
                        }
                    } else {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .padding(top = floatingContentTopInset)
                        ) {
                            EventList(eventsByDay, firstDisplayedMonth, config, listContext, firstTitleEndReserve)
                        }
                    }
                    FloatingControlsOverlay(config, profiles, activeProfileId, cycleUiStyle)
                }
            } else {
                Column(modifier = rootModifier) {
                    WidgetHeader(config, context, profiles, activeProfileId, cycleUiStyle)
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    if (eventsByDay.isEmpty()) {
                        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No upcoming events",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = (14 * config.typographyScale.detailScale).sp,
                                    fontFamily = config.glanceFont(FontCategory.DETAIL)
                                )
                            )
                        }
                    } else {
                        EventList(eventsByDay, firstDisplayedMonth, config, listContext)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventList(
    eventsByDay: Map<LocalDate, List<CalendarEvent>>,
    firstDisplayedMonth: YearMonth?,
    config: WidgetConfig,
    lc: ListContext,
    /** Non-null: the first month title sits beside the floating buttons, leaving this much room. */
    firstTitleEndReserve: Dp? = null
) {
    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        when (config.widgetStyle) {
            WidgetStyle.GCAL_LEFT -> {
                val firstDayOfWeek = WeekFields.of(lc.locale).firstDayOfWeek
                var lastMonth: java.time.Month? = null
                var lastDate: LocalDate? = null
                var lastWeekStart: LocalDate? = null
                eventsByDay.forEach { (date, events) ->
                    if (date.month != lastMonth) {
                        val ym = YearMonth.of(date.year, date.month)
                        if (ym != firstDisplayedMonth) {
                            val endReserve = if (lastMonth == null) firstTitleEndReserve else null
                            item(itemId = date.toEpochDay() * 1000 + 999) {
                                MonthTitle(date, config, endReserve)
                            }
                        }
                        lastMonth = date.month
                    }
                    // A week divider wherever a new week starts, after the first one shown.
                    val weekStart = AgendaFormat.weekStart(date, firstDayOfWeek)
                    val previousWeek = lastWeekStart
                    if (previousWeek != null && weekStart != previousWeek) {
                        item(itemId = weekStart.toEpochDay() * 1000 + 997) {
                            WeekLabel(weekStart, config, lc)
                        }
                    }
                    lastWeekStart = weekStart
                    // The month tag marks the first day shown in each new month.
                    val previousDate = lastDate
                    val monthTag = if (previousDate != null && previousDate.month != date.month) {
                        AgendaFormat.monthTag(date, lc.locale)
                    } else null
                    lastDate = date
                    item(itemId = date.toEpochDay()) {
                        DayGroupGcalLeft(date, events, config, lc, monthTag)
                    }
                }
            }

            WidgetStyle.AGENDA, WidgetStyle.GCAL -> {
                var lastMonth: java.time.Month? = null
                eventsByDay.forEach { (date, events) ->
                    if (date.month != lastMonth) {
                        val ym = YearMonth.of(date.year, date.month)
                        if (ym != firstDisplayedMonth) {
                            val endReserve = if (lastMonth == null) firstTitleEndReserve else null
                            item(itemId = date.toEpochDay() * 1000 + 999) {
                                MonthTitle(date, config, endReserve)
                            }
                        }
                        lastMonth = date.month
                    }
                    item(itemId = date.toEpochDay()) {
                        DayHeader(date, config, lc)
                    }
                    // Today's now line sits between its finished and upcoming events.
                    val nowIndex = if (date == lc.today) AgendaFormat.nowLineIndex(events, lc.nowMillis) else null
                    val before = if (nowIndex != null) events.take(nowIndex) else events
                    val after = if (nowIndex != null) events.drop(nowIndex) else emptyList()
                    items(
                        items = before.map { DayEventRenderItem(date, it) },
                        itemId = { it.itemId }
                    ) { renderItem ->
                        EventChip(renderItem.event, config, lc)
                    }
                    if (nowIndex != null) {
                        item(itemId = date.toEpochDay() * 1000 + 998) {
                            NowLine(startPadding = 4.dp)
                        }
                        items(
                            items = after.map { DayEventRenderItem(date, it) },
                            itemId = { it.itemId }
                        ) { renderItem ->
                            EventChip(renderItem.event, config, lc)
                        }
                    }
                }
            }

            // Density never renders an event list: the root dispatch routes it away long
            // before this point, and the fetch that feeds this list is skipped entirely.
            WidgetStyle.DENSITY -> error("DENSITY must not reach EventList")
        }
    }
}

@Composable
private fun WidgetHeader(
    config: WidgetConfig,
    context: Context,
    profiles: List<WidgetProfileEntry> = emptyList(),
    activeProfileId: String = "",
    cycleUiStyle: CycleUiStyle = CycleUiStyle.PILL
) {
    val today = LocalDate.now()
    val displayDate = if (config.monthOffset == 0) today
        else today.plusMonths(config.monthOffset.toLong()).withDayOfMonth(1)
    val monthYear = displayDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    val showCycler = profiles.size >= 2

    Column(modifier = GlanceModifier.fillMaxWidth()) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            config.headerNavEnabled && config.headerNavStyle == HeaderNavStyle.ARROWS -> {
                // Left arrow — hidden (zero-width placeholder) when at offset 0
                if (config.monthOffset > 0) {
                    Box(
                        modifier = GlanceModifier
                            .width(28.dp)
                            .height(28.dp)
                            .background(GlanceTheme.colors.surfaceVariant)
                            .cornerRadius(14.dp)
                            .clickable(actionRunCallback<UpdateMonthOffsetAction>(
                                actionParametersOf(targetOffsetKey to (config.monthOffset - 1))
                            )),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "<",
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = (14 * config.typographyScale.headerScale).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(4.dp))
                } else {
                    Spacer(modifier = GlanceModifier.width(32.dp))
                }

                Text(
                    text = monthYear,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = (18 * config.typographyScale.headerScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
                    ),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(WidgetClickActions.headerIntent(config)))
                )

                Spacer(modifier = GlanceModifier.width(4.dp))
                Box(
                    modifier = GlanceModifier
                        .width(28.dp)
                        .height(28.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(14.dp)
                        .clickable(actionRunCallback<UpdateMonthOffsetAction>(
                            actionParametersOf(targetOffsetKey to (config.monthOffset + 1))
                        )),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ">",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = (14 * config.typographyScale.headerScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
                        )
                    )
                }
            }

            config.headerNavEnabled && config.headerNavStyle == HeaderNavStyle.CHIPS -> {
                Row(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (offset in 0..3) {
                        val chipDate = today.plusMonths(offset.toLong())
                        val shortName = chipDate.month
                            .getDisplayName(JvmTextStyle.SHORT, Locale.getDefault())
                        val isSelected = config.monthOffset == offset
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .height(28.dp)
                                .background(
                                    if (isSelected) GlanceTheme.colors.primaryContainer
                                    else GlanceTheme.colors.surfaceVariant
                                )
                                .cornerRadius(14.dp)
                                .padding(horizontal = 2.dp)
                                .clickable(actionRunCallback<UpdateMonthOffsetAction>(
                                    actionParametersOf(targetOffsetKey to offset)
                                )),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shortName,
                                style = TextStyle(
                                    color = if (isSelected) GlanceTheme.colors.onPrimaryContainer
                                            else GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = (11 * config.typographyScale.headerScale).sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
                                )
                            )
                        }
                        if (offset < 3) Spacer(modifier = GlanceModifier.width(4.dp))
                    }
                }
            }

            config.showMonthInHeader -> {
                Text(
                    text = monthYear,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = (18 * config.typographyScale.headerScale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
                    ),
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity(WidgetClickActions.headerIntent(config)))
                )
            }

            else -> {
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }

        if (showCycler && cycleUiStyle != CycleUiStyle.TABS) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            InlineProfileSwitcher(profiles, activeProfileId, cycleUiStyle)
        }

        if (config.showRefreshButton) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            ListRefreshButton()
        }

        // Show open-calendar button when the month label is hidden (no tappable month text)
        if (!config.showMonthInHeader) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            ListOpenCalendarButton(config)
        }

        if (config.showQuickAddFab) {
            Spacer(modifier = GlanceModifier.width(4.dp))
            ListQuickAddButton()
        }
    }

    if (showCycler && cycleUiStyle == CycleUiStyle.TABS) {
        Spacer(modifier = GlanceModifier.height(2.dp))
        ProfileTabs(profiles, activeProfileId)
    }
    } // end Column
}


@Composable
private fun FloatingControlsOverlay(
    config: WidgetConfig,
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String,
    cycleUiStyle: CycleUiStyle
) {
    val showCycler = profiles.size >= 2
    val floatingCycleUiStyle = floatingProfileUiStyle(config.widgetStyle, cycleUiStyle)
    val showTabs = showCycler && floatingCycleUiStyle == CycleUiStyle.TABS

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        if (showTabs) {
            ProfileTabs(profiles, activeProfileId, transparentBackground = true)
            Spacer(modifier = GlanceModifier.height(2.dp))
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCycler && !showTabs) {
                InlineProfileSwitcher(
                    profiles,
                    activeProfileId,
                    floatingCycleUiStyle,
                    transparentBackground = true
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            // The list scrolls under the buttons, so they sit on a pill of the widget's own
            // background: events passing beneath never crowd them. At rest the pill is the same
            // colour as the widget and cannot be seen.
            Row(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.widgetBackground)
                    .cornerRadius(FloatingHeader.BACKING_CORNER_DP.dp)
                    .padding(FloatingHeader.BACKING_PADDING_DP.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.showRefreshButton) {
                    ListRefreshButton()
                    Spacer(modifier = GlanceModifier.width(4.dp))
                }

                ListOpenCalendarButton(config)

                if (config.showQuickAddFab) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    ListQuickAddButton()
                }
            }
        }
    }
}

@Composable
internal fun InlineProfileSwitcher(
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String,
    cycleUiStyle: CycleUiStyle,
    transparentBackground: Boolean = false
) {
    when (cycleUiStyle) {
        CycleUiStyle.PILL -> ProfilePill(profiles, activeProfileId, transparentBackground)
        CycleUiStyle.DOTS -> ProfileDots(profiles, activeProfileId)
        CycleUiStyle.TABS -> {}
    }
}

internal fun floatingProfileUiStyle(
    widgetStyle: WidgetStyle,
    cycleUiStyle: CycleUiStyle
): CycleUiStyle = when (widgetStyle) {
    // Only the left-rail layout has room for the tab strip; every other style falls back to dots.
    WidgetStyle.GCAL_LEFT -> cycleUiStyle
    WidgetStyle.AGENDA, WidgetStyle.GCAL, WidgetStyle.DENSITY ->
        if (cycleUiStyle == CycleUiStyle.TABS) CycleUiStyle.DOTS else cycleUiStyle
}

private fun floatingContentTopInset(
    config: WidgetConfig,
    profiles: List<WidgetProfileEntry>,
    cycleUiStyle: CycleUiStyle
) = when {
    profiles.size < 2 -> 0.dp
    floatingProfileUiStyle(config.widgetStyle, cycleUiStyle) == CycleUiStyle.TABS -> 64.dp
    else -> 34.dp
}

private fun dayEventItemId(date: LocalDate, eventId: Long): Long {
    var hash = 17L
    hash = 31L * hash + date.toEpochDay()
    hash = 31L * hash + eventId
    return hash
}

/**
 * The 28dp refresh circle every style draws when `showRefreshButton` is on: bumps the
 * active profile's refresh nonce (see [RefreshWidgetAction]) so the widget re-reads the
 * calendar. Deliberately smaller than the two 56dp pills.
 */
@Composable
internal fun RefreshButton(config: WidgetConfig) {
    Box(
        modifier = GlanceModifier
            .size(28.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(14.dp)
            .clickable(actionRunCallback<RefreshWidgetAction>()),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "↺",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (14 * config.typographyScale.headerScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
            )
        )
    }
}

/**
 * The quick-add (+) pill every style draws when `showQuickAddFab` is on: opens the system
 * insert-event screen for a one-hour event starting now. Lives here (not in the density
 * package) because its accessibility label would trip the density package's content-free
 * grep.
 */
@Composable
internal fun QuickAddButton(iconTint: ColorProvider? = null) {
    Box(
        modifier = GlanceModifier
            .width(56.dp)
            .height(36.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(18.dp)
            .clickable(actionStartActivity(WidgetClickActions.quickAddIntent())),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_add),
            contentDescription = "Add event",
            modifier = GlanceModifier.size(20.dp),
            colorFilter = iconTint?.let { ColorFilter.tint(it) }
        )
    }
}

/**
 * The list styles' buttons (Standard, GCal Style 1 and 2): two 36dp circles and a 48×36 add
 * pill, all one height, with a real refresh glyph. Density keeps its own sizes above, which
 * its layout breakpoints are measured against.
 */
@Composable
private fun ListRefreshButton() {
    Box(
        modifier = GlanceModifier
            .size(FloatingHeader.REFRESH_WIDTH_DP.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius((FloatingHeader.BUTTON_HEIGHT_DP / 2).dp)
            .clickable(actionRunCallback<RefreshWidgetAction>()),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_notification_refresh),
            contentDescription = "Refresh",
            modifier = GlanceModifier.size(18.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
        )
    }
}

@Composable
private fun ListOpenCalendarButton(config: WidgetConfig) {
    Box(
        modifier = GlanceModifier
            .size(FloatingHeader.OPEN_WIDTH_DP.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius((FloatingHeader.BUTTON_HEIGHT_DP / 2).dp)
            .clickable(actionStartActivity(WidgetClickActions.headerIntent(config))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_calendar_open),
            contentDescription = "Open calendar",
            modifier = GlanceModifier.size(18.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
        )
    }
}

@Composable
private fun ListQuickAddButton() {
    Box(
        modifier = GlanceModifier
            .width(FloatingHeader.ADD_WIDTH_DP.dp)
            .height(FloatingHeader.BUTTON_HEIGHT_DP.dp)
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius((FloatingHeader.BUTTON_HEIGHT_DP / 2).dp)
            .clickable(actionStartActivity(WidgetClickActions.quickAddIntent())),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_add),
            contentDescription = "Add event",
            modifier = GlanceModifier.size(20.dp)
        )
    }
}

@Composable
internal fun OpenCalendarButton(config: WidgetConfig) {
    Box(
        modifier = GlanceModifier
            .width(56.dp)
            .height(36.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(18.dp)
            .clickable(actionStartActivity(WidgetClickActions.headerIntent(config))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_calendar_open),
            contentDescription = "Open calendar",
            modifier = GlanceModifier.size(20.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant)
        )
    }
}

/**
 * What the list styles need to know about "now" and the widget's look, computed once per
 * draw: the clock for past-event fading and the now line, the 24-hour setting for time
 * ranges, and the widget background so faded chips can be pre-mixed (RemoteViews has no
 * per-view alpha).
 */
internal data class ListContext(
    val nowMillis: Long,
    val today: LocalDate,
    val zone: java.time.ZoneId,
    val use24Hour: Boolean,
    val locale: Locale,
    val widgetBackground: Int
)

/** "2:00 – 3:00 PM · Avondale": an event's one detail line, honouring "Show location". */
private fun eventMeta(event: CalendarEvent, config: WidgetConfig, lc: ListContext): String {
    val time = if (event.allDay) null
        else AgendaFormat.timeRange(event.dtStart, event.dtEnd, false, lc.zone, lc.use24Hour, lc.locale)
    val location = if (config.showLocation) event.location else null
    return AgendaFormat.metaLine(time, location)
}

/**
 * Every list style's month title: "December" in the header's own style with the year beside
 * it. It is a list item, so it scrolls with the events and never names the wrong month. With
 * [endReserve] it is the first item and shares the floating buttons' line (FloatingHeader);
 * otherwise it marks a month change further down the list.
 */
@Composable
private fun MonthTitle(date: LocalDate, config: WidgetConfig, endReserve: Dp?) {
    val locale = Locale.getDefault()
    val modifier = if (endReserve != null) {
        GlanceModifier
            .fillMaxWidth()
            .height(FloatingHeader.ROW_HEIGHT_DP.dp)
            .padding(start = 4.dp, end = endReserve)
    } else {
        GlanceModifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 16.dp, bottom = 4.dp)
    }
    Row(
        modifier = modifier.clickable(actionStartActivity(WidgetClickActions.headerIntent(config))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = date.format(DateTimeFormatter.ofPattern("LLLL", locale)),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = (18 * config.typographyScale.headerScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = date.year.toString(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (14 * config.typographyScale.headerScale).sp,
                fontFamily = config.glanceFont(FontCategory.MONTH_HEADER)
            ),
            maxLines = 1
        )
    }
}

/** "TODAY  Tue, Dec 1": Standard and GCal Style 1's day header always carries its date. */
@Composable
private fun DayHeader(date: LocalDate, config: WidgetConfig, lc: ListContext) {
    val (lead, detail) = AgendaFormat.dayHeader(date, lc.today, lc.locale)
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = lead,
            style = TextStyle(
                color = if (date == lc.today) GlanceTheme.colors.primary else GlanceTheme.colors.onSurface,
                fontSize = (12 * config.typographyScale.subheaderScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = config.glanceFont(FontCategory.WEEKDAY_HEADER)
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = detail,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = (12 * config.typographyScale.subheaderScale).sp,
                fontWeight = FontWeight.Medium,
                fontFamily = config.glanceFont(FontCategory.WEEKDAY_HEADER)
            ),
            maxLines = 1
        )
    }
}

/** GCal Style 2's week divider, e.g. "DEC 27 – JAN 2", lined up with the chips. */
@Composable
private fun WeekLabel(weekStart: LocalDate, config: WidgetConfig, lc: ListContext) {
    Text(
        text = AgendaFormat.weekLabel(weekStart, lc.locale),
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = (12 * config.typographyScale.subheaderScale).sp,
            fontWeight = FontWeight.Medium,
            fontFamily = config.glanceFont(FontCategory.WEEKDAY_HEADER)
        ),
        modifier = GlanceModifier.fillMaxWidth().padding(start = 60.dp, top = 10.dp, bottom = 2.dp)
    )
}

/** Today's "now" marker between past and upcoming events: a dot and a 2dp bar. */
@Composable
private fun NowLine(startPadding: Dp) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(start = startPadding, top = 2.dp, bottom = 2.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(10.dp).background(GlanceTheme.colors.error).cornerRadius(5.dp)
        ) {}
        Box(
            modifier = GlanceModifier.defaultWeight().height(2.dp).background(GlanceTheme.colors.error)
        ) {}
    }
}

/**
 * The small trailing icons every chip shares: a camera for a meeting link (only when there
 * is no place to show) and a map pin that opens Maps, kept on a 32dp touch target.
 */
@Composable
private fun ChipIcons(event: CalendarEvent, tint: ColorProvider) {
    if (event.meetingUrl != null && event.location == null) {
        Spacer(modifier = GlanceModifier.width(6.dp))
        Image(
            provider = ImageProvider(R.drawable.ic_widget_video),
            contentDescription = "Video call",
            modifier = GlanceModifier.size(18.dp),
            colorFilter = ColorFilter.tint(tint)
        )
    }
    if (event.location != null) {
        Spacer(modifier = GlanceModifier.width(2.dp))
        val pinModifier = if (event.mapsQuery != null) {
            GlanceModifier.size(32.dp).clickable(actionStartActivity(WidgetClickActions.mapsIntent(event.mapsQuery)))
        } else {
            GlanceModifier.size(32.dp)
        }
        Box(modifier = pinModifier, contentAlignment = Alignment.Center) {
            Image(
                provider = ImageProvider(R.drawable.ic_map_pin),
                contentDescription = if (event.mapsQuery != null) "Open in Maps" else null,
                modifier = GlanceModifier.size(18.dp),
                colorFilter = ColorFilter.tint(tint)
            )
        }
    }
}

@Composable
private fun EventChip(event: CalendarEvent, config: WidgetConfig, lc: ListContext) {
    when (config.widgetStyle) {
        WidgetStyle.GCAL -> EventChipGcal(event, config, lc)
        WidgetStyle.AGENDA, WidgetStyle.GCAL_LEFT -> EventChipAgenda(event, config, lc)
        WidgetStyle.DENSITY -> error("DENSITY must not reach EventChip")
    }
}

/**
 * Standard's event row: a colour bar that stretches with the row, the title, then one
 * "time · place" line. A finished event keeps its row but fades its bar and title.
 */
@Composable
private fun EventChipAgenda(event: CalendarEvent, config: WidgetConfig, lc: ListContext) {
    val past = AgendaFormat.isPast(event, lc.nowMillis)
    val barColor = if (past) AgendaFormat.mix(event.displayColor, lc.widgetBackground, AgendaFormat.PAST_COLOR_WEIGHT)
        else event.displayColor
    val meta = eventMeta(event, config, lc)

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .clickable(actionStartActivity(WidgetClickActions.eventIntent(event, config))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .width(4.dp)
                .fillMaxHeight()
                .background(ColorProvider(androidx.compose.ui.graphics.Color(barColor)))
                .cornerRadius(2.dp)
        ) {}
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = event.title,
                style = TextStyle(
                    color = if (past) GlanceTheme.colors.onSurfaceVariant else GlanceTheme.colors.onSurface,
                    fontSize = (14 * config.typographyScale.eventNameScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = config.glanceFont(FontCategory.EVENT_NAME)
                ),
                maxLines = config.maxTitleLines
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = (12 * config.typographyScale.eventTimeScale).sp,
                        fontFamily = config.glanceFont(FontCategory.EVENT_TIME)
                    ),
                    maxLines = 1
                )
            }
            if (config.showDescription && event.description != null && config.maxDetailLines > 0) {
                Text(
                    text = event.description,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = (11 * config.typographyScale.detailScale).sp,
                        fontFamily = config.glanceFont(FontCategory.DETAIL)
                    ),
                    maxLines = config.maxDetailLines
                )
            }
        }
        ChipIcons(event, GlanceTheme.colors.onSurfaceVariant)
    }
}

/**
 * A filled event chip (GCal Style 1 and 2): title first, then one "time · place" line, in
 * whichever of near-black or white reads better on the chip. A finished event's chip is
 * pre-mixed into the widget background.
 */
@Composable
private fun FilledChip(event: CalendarEvent, config: WidgetConfig, lc: ListContext, outer: GlanceModifier) {
    val past = AgendaFormat.isPast(event, lc.nowMillis)
    val chipColor = if (past) AgendaFormat.mix(event.displayColor, lc.widgetBackground, AgendaFormat.PAST_COLOR_WEIGHT)
        else event.displayColor
    val ink = ColorProvider(androidx.compose.ui.graphics.Color(AgendaFormat.ink(chipColor)))
    val meta = eventMeta(event, config, lc)

    Row(
        modifier = outer
            .background(ColorProvider(androidx.compose.ui.graphics.Color(chipColor)))
            .cornerRadius(10.dp)
            .clickable(actionStartActivity(WidgetClickActions.eventIntent(event, config)))
            .padding(start = 10.dp, end = if (event.location != null) 2.dp else 10.dp, top = 6.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = event.title,
                style = TextStyle(
                    color = ink,
                    fontSize = (14 * config.typographyScale.eventNameScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = config.glanceFont(FontCategory.EVENT_NAME)
                ),
                maxLines = config.maxTitleLines
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = TextStyle(
                        color = ink,
                        fontSize = (12 * config.typographyScale.eventTimeScale).sp,
                        fontFamily = config.glanceFont(FontCategory.EVENT_TIME)
                    ),
                    maxLines = 1
                )
            }
            if (config.showDescription && event.description != null && config.maxDetailLines > 0) {
                Text(
                    text = event.description,
                    style = TextStyle(
                        color = ink,
                        fontSize = (11 * config.typographyScale.detailScale).sp,
                        fontFamily = config.glanceFont(FontCategory.DETAIL)
                    ),
                    maxLines = config.maxDetailLines
                )
            }
        }
        ChipIcons(event, ink)
    }
}

/** GCal Style 1: full-width filled chips under each day header, 6dp apart. */
@Composable
private fun EventChipGcal(event: CalendarEvent, config: WidgetConfig, lc: ListContext) {
    FilledChip(event, config, lc, GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp))
}

/**
 * GCal Style 2's day: a 48dp date rail (weekday, then the date, today's in a filled circle,
 * and a month tag on the first day shown in a new month) beside that day's chips, with
 * today's now line between its past and upcoming events.
 */
@Composable
private fun DayGroupGcalLeft(
    date: LocalDate,
    events: List<CalendarEvent>,
    config: WidgetConfig,
    lc: ListContext,
    monthTag: String?
) {
    val isToday = date == lc.today
    val dayAbbr = date.dayOfWeek.getDisplayName(JvmTextStyle.SHORT, lc.locale).take(3).uppercase(lc.locale)
    val dateNum = date.dayOfMonth.toString()
    val nowIndex = if (isToday) AgendaFormat.nowLineIndex(events, lc.nowMillis) else null

    val verticalPad = if (events.isEmpty()) 3.dp else 6.dp
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = verticalPad, horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = GlanceModifier.width(48.dp).padding(end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (monthTag != null) {
                Box(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.primaryContainer)
                        .cornerRadius(6.dp)
                        .padding(horizontal = 5.dp)
                ) {
                    Text(
                        text = monthTag,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = (10 * config.typographyScale.subheaderScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = config.glanceFont(FontCategory.WEEKDAY_HEADER)
                        )
                    )
                }
            }
            Text(
                text = dayAbbr,
                style = TextStyle(
                    color = if (isToday) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant,
                    fontSize = (11 * config.typographyScale.subheaderScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = config.glanceFont(FontCategory.WEEKDAY_HEADER)
                )
            )
            if (isToday) {
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(17.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dateNum,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimary,
                            fontSize = (16 * config.typographyScale.dateHeaderScale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = config.glanceFont(FontCategory.DATE_HEADER)
                        )
                    )
                }
            } else {
                Text(
                    text = dateNum,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = (20 * config.typographyScale.dateHeaderScale).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = config.glanceFont(FontCategory.DATE_HEADER)
                    )
                )
            }
        }

        Column(modifier = GlanceModifier.defaultWeight()) {
            events.forEachIndexed { index, event ->
                if (index == nowIndex) NowLine(startPadding = 0.dp)
                FilledChip(event, config, lc, GlanceModifier.fillMaxWidth().padding(bottom = 6.dp))
            }
            if (nowIndex == events.size) NowLine(startPadding = 0.dp)
        }
    }
}

@Composable
private fun ProfilePill(
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String,
    transparentBackground: Boolean = false
) {
    val active = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull() ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = (
                if (transparentBackground) {
                    GlanceModifier.width(24.dp).height(24.dp)
                } else {
                    GlanceModifier
                        .width(24.dp).height(24.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(8.dp)
                }
            )
                .clickable(actionRunCallback<CycleProfileAction>(
                    actionParametersOf(cycleDirectionKey to -1)
                )),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "<",
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(modifier = GlanceModifier.width(4.dp))
        Box(
            modifier = (
                if (transparentBackground) {
                    GlanceModifier.padding(horizontal = 4.dp, vertical = 3.dp)
                } else {
                    GlanceModifier
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(20.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                }
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = active.name.take(10),
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 12.sp),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(4.dp))
        Box(
            modifier = (
                if (transparentBackground) {
                    GlanceModifier.width(24.dp).height(24.dp)
                } else {
                    GlanceModifier
                        .width(24.dp).height(24.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(8.dp)
                }
            )
                .clickable(actionRunCallback<CycleProfileAction>(
                    actionParametersOf(cycleDirectionKey to 1)
                )),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ">",
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun ProfileDots(profiles: List<WidgetProfileEntry>, activeProfileId: String) {
    val resolvedActiveId = resolveActiveProfileId(profiles, activeProfileId)
    val activeIndex = profiles.indexOfFirst { it.id == resolvedActiveId }.takeIf { it >= 0 } ?: 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        profiles.forEachIndexed { index, profile ->
            val isActive = profile.id == resolvedActiveId
            val targetId = if (isActive) profiles[(activeIndex + 1) % profiles.size].id else profile.id
            val dotModifier = if (isActive) {
                GlanceModifier
                    .width(18.dp).height(7.dp)
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(4.dp)
            } else {
                GlanceModifier
                    .width(7.dp).height(7.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .cornerRadius(4.dp)
            }
            Box(
                modifier = dotModifier.clickable(
                    actionRunCallback<JumpToProfileAction>(
                        actionParametersOf(targetProfileIdKey to targetId)
                    )
                )
            ) {}
            if (index < profiles.lastIndex) Spacer(modifier = GlanceModifier.width(5.dp))
        }
    }
}

@Composable
private fun ProfileTabs(
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String,
    transparentBackground: Boolean = false
) {
    val resolvedActiveId = resolveActiveProfileId(profiles, activeProfileId)
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        profiles.forEachIndexed { index, profile ->
            val isActive = profile.id == resolvedActiveId
            Box(
                modifier = (
                    if (transparentBackground) {
                        GlanceModifier
                            .defaultWeight()
                            .height(24.dp)
                            .padding(horizontal = 2.dp)
                    } else {
                        GlanceModifier
                            .defaultWeight()
                            .height(24.dp)
                            .background(
                                if (isActive) GlanceTheme.colors.primaryContainer
                                else GlanceTheme.colors.surfaceVariant
                            )
                            .cornerRadius(6.dp)
                            .padding(horizontal = 2.dp)
                    }
                )
                    .clickable(
                        actionRunCallback<JumpToProfileAction>(
                            actionParametersOf(targetProfileIdKey to profile.id)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.name,
                    style = TextStyle(
                        color = if (transparentBackground) {
                            if (isActive) GlanceTheme.colors.primary else GlanceTheme.colors.onSurfaceVariant
                        } else {
                            if (isActive) GlanceTheme.colors.onPrimaryContainer
                            else GlanceTheme.colors.onSurfaceVariant
                        },
                        fontSize = 10.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                    ),
                    maxLines = 1
                )
            }
            if (index < profiles.lastIndex) Spacer(modifier = GlanceModifier.width(2.dp))
        }
    }
}

private fun resolveActiveProfileId(
    profiles: List<WidgetProfileEntry>,
    activeProfileId: String
): String = profiles.firstOrNull { it.id == activeProfileId }?.id
    ?: profiles.firstOrNull()?.id
    .orEmpty()
