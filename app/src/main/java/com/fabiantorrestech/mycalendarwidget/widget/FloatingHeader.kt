package com.fabiantorrestech.mycalendarwidget.widget

import com.fabiantorrestech.mycalendarwidget.data.WidgetConfig
import com.fabiantorrestech.mycalendarwidget.data.WidgetStyle

/**
 * The list styles' scroll-safe header ("Option 1"): Standard, GCal Style 1 and GCal Style 2.
 *
 * A widget never learns how far the launcher has scrolled its list, so a fixed month label
 * above the list goes stale as soon as the list scrolls into the next month. Instead, with
 * the month header and month navigation both off (the floating mode), the first month's
 * title is the first list item and sits beside the floating buttons: it reads like a header
 * at rest, then scrolls away with the events, so it can never name the wrong month. Every
 * later month change gets the same title row further down the list.
 *
 * Pure numbers only, so the widget and the settings preview share one source of truth.
 */
internal object FloatingHeader {
    /** 36dp buttons + 4dp backing pill padding on each side + 2dp overlay padding on each side. */
    const val ROW_HEIGHT_DP = 48

    /** Corner of the pill behind the buttons: half its 44dp height. */
    const val BACKING_CORNER_DP = 22
    const val BACKING_PADDING_DP = 4

    // The list styles' buttons: two 36dp circles (refresh, open calendar) and a 48×36 add pill.
    const val BUTTON_HEIGHT_DP = 36
    const val REFRESH_WIDTH_DP = 36
    const val OPEN_WIDTH_DP = 36
    const val ADD_WIDTH_DP = 48
    private const val BUTTON_GAP_DP = 4

    // FloatingControlsOverlay's own horizontal padding, and air between the title and the pill.
    private const val OVERLAY_PADDING_DP = 4
    private const val TITLE_GAP_DP = 8

    /**
     * True when the first month title sits on the same line as the floating buttons. Any
     * list style, only in floating mode, and only without a profile switcher: the switcher
     * takes the left of that line (or a tab strip above it), so with 2+ profiles the list
     * keeps its fixed top inset and the title simply starts below it.
     */
    fun titleBesideButtons(config: WidgetConfig, profileCount: Int): Boolean =
        config.widgetStyle != WidgetStyle.DENSITY &&
            !config.showMonthInHeader &&
            !config.headerNavEnabled &&
            profileCount < 2

    /** Room the title leaves free at its end so it never runs under the button pill. */
    fun titleEndReserveDp(config: WidgetConfig): Int {
        var buttons = OPEN_WIDTH_DP
        if (config.showRefreshButton) buttons += REFRESH_WIDTH_DP + BUTTON_GAP_DP
        if (config.showQuickAddFab) buttons += ADD_WIDTH_DP + BUTTON_GAP_DP
        return OVERLAY_PADDING_DP + 2 * BACKING_PADDING_DP + buttons + TITLE_GAP_DP
    }
}
