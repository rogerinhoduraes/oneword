package com.oneword.rsvp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class IosSliderTest {
    // Trilho de 220 px com 10 px de recuo de cada lado: área útil de 200 px.
    private val range = 0f..100f

    @Test
    fun ltrStartsAtLeft() {
        assertEquals(0f, sliderValueAt(10f, 220f, 10f, range, rtl = false), 0.001f)
        assertEquals(25f, sliderValueAt(60f, 220f, 10f, range, rtl = false), 0.001f)
        assertEquals(100f, sliderValueAt(210f, 220f, 10f, range, rtl = false), 0.001f)
    }

    @Test
    fun rtlStartsAtRight() {
        assertEquals(100f, sliderValueAt(10f, 220f, 10f, range, rtl = true), 0.001f)
        assertEquals(75f, sliderValueAt(60f, 220f, 10f, range, rtl = true), 0.001f)
        assertEquals(0f, sliderValueAt(210f, 220f, 10f, range, rtl = true), 0.001f)
    }

    @Test
    fun clampsOutsideTrack() {
        assertEquals(0f, sliderValueAt(-50f, 220f, 10f, range, rtl = false), 0.001f)
        assertEquals(100f, sliderValueAt(500f, 220f, 10f, range, rtl = false), 0.001f)
    }
}
