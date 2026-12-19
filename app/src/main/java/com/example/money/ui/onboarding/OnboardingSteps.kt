package com.example.money.ui.onboarding

enum class OnboardingStep {
    NAME,
    SETUP,
    NOTIFICATIONS,
}

internal const val ONBOARDING_STEP_COUNT = 3

internal fun onboardingStepAt(index: Int): OnboardingStep =
    OnboardingStep.entries.getOrElse(index.coerceIn(0, OnboardingStep.entries.lastIndex)) {
        OnboardingStep.NAME
    }
