package com.example.money.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AutopilotSliderTest {

    @Test
    fun steps_matchAOneUnitCentGrid() {
        assertEquals(98, autopilotSliderSteps(100L, 10_000L, 100L))
    }
}
