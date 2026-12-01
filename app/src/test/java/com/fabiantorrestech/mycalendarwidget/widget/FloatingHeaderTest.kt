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
    fun titleBesideButtons_inGcalStyle2FloatingModeWithOneProfile() {
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2, profileCount = 1))
        assertTrue(FloatingHeader.titleBesideButtons(floatingGcal2, profileCount = 0))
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
    fun titleBesideButtons_falseForOtherStyles() {
        WidgetStyle.entries.filter { it != WidgetStyle.GCAL_LEFT }.forEach { style ->
            assertFalse(style.name, FloatingHeader.titleBesideButtons(floatingGcal2.copy(widgetStyle = style), 1))
        }
    }

    @Test
    fun titleEndReserve_coversEveryShownButton() {
        // overlay 4 + pill padding 8 + refresh 28+4 + open 56 + add 4+56 + gap 8
        assertEquals(168, FloatingHeader.titleEndReserveDp(floatingGcal2))
        // open only: 4 + 8 + 56 + 8
        assertEquals(76, FloatingHeader.titleEndReserveDp(
            floatingGcal2.copy(showRefreshButton = false, showQuickAddFab = false)
        ))
    }
}
