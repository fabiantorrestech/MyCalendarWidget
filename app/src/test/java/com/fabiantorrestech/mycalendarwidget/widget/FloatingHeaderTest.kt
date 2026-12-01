package com.fabiantorrestech.mycalendarwidget.widget

import com.fabiantorrestech.mycalendarwidget.data.WidgetConfig
import com.fabiantorrestech.mycalendarwidget.data.WidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingHeaderTest {

    private val floatingGcal2 = WidgetConfig(
        widgetStyle = WidgetStyle.GCAL_LEFT,
        showMonthInHeader = false,
        headerNavEnabled = false
    )

    @Test
    fun titleBesideButtons_inEveryListStyleFloatingModeWithOneProfile() {
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2, profileCount = 1))
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2, profileCount = 0))
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2.copy(widgetStyle = WidgetStyle.AGENDA), 1))
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2.copy(widgetStyle = WidgetStyle.GCAL), 1))
    }

    @Test
    fun titleBesideButtons_falseWhenAProfileSwitcherTakesTheLine() {
        assertFalse(FloatingHeader.titleBesideButtons(floatingGcal2, profileCount = 2))
    }

    @Test
    fun titleBesideButtons_falseOutsideFloatingMode() {
        assertFalse(FloatingHeader.titleBesideButtons(floatingGcal2.copy(showMonthInHeader = true), 1))
        assertFalse(FloatingHeader.titleBesideButtons(floatingGcal2.copy(headerNavEnabled = true), 1))
    }

    @Test
    fun titleBesideButtons_falseForDensity() {
        assertFalse(FloatingHeader.titleBesideButtons(floatingGcal2.copy(widgetStyle = WidgetStyle.DENSITY), 1))
    }

    @Test
    fun titleEndReserve_coversEveryShownButton() {
        // overlay 4 + pill padding 8 + refresh 36+4 + open 36 + add 4+48 + gap 8
        assertEquals(148, FloatingHeader.titleEndReserveDp(floatingGcal2))
        // open only: 4 + 8 + 36 + 8
        assertEquals(56, FloatingHeader.titleEndReserveDp(
            floatingGcal2.copy(showRefreshButton = false, showQuickAddFab = false)
        ))
    }
}
