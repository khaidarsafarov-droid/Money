package com.example.money.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingNameTest {

    @Test
    fun combinePersonName_joinsFirstAndLast() {
        assertEquals("Иван Петров", combinePersonName(" Иван ", "Петров"))
        assertEquals("Анна", combinePersonName("Анна", " "))
    }

    @Test
    fun canContinue_acceptsFirstNameWithoutLastName() {
        assertTrue(onboardingCanContinue(OnboardingDraft(firstName = "Иван")))
        assertFalse(onboardingCanContinue(OnboardingDraft(lastName = "Петров")))
        assertTrue(onboardingCanContinue(OnboardingDraft(firstName = "Иван", lastName = "Петров")))
        assertFalse(onboardingCanContinue(OnboardingDraft(firstName = "Иван", lastName = "П")))
    }

    @Test
    fun continueRequiresARealFirstName() {
        assertTrue(isPersonNamePart("Иван", required = true))
        assertTrue(isPersonNamePart("Петров-Сидоров", required = true))
        assertFalse(isPersonNamePart("", required = true))
        assertFalse(isPersonNamePart("А", required = true))
        assertFalse(isPersonNamePart("Ivan1", required = true))
        assertTrue(isPersonNamePart("", required = false))
    }

    @Test
    fun onboardingHasThreePixelSteps() {
        assertEquals(3, ONBOARDING_STEP_COUNT)
        assertEquals(OnboardingStep.NAME, onboardingStepAt(0))
        assertEquals(OnboardingStep.SETUP, onboardingStepAt(1))
        assertEquals(OnboardingStep.NOTIFICATIONS, onboardingStepAt(2))
    }
}
