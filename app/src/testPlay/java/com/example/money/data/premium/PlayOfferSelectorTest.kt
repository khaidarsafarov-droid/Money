package com.example.money.data.premium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayOfferSelectorTest {

    @Test
    fun prefersFreeTrialOfferDeterministically() {
        val selected = PlayOfferSelector.select(
            listOf(
                PlaySubscriptionOffer(
                    offerToken = "base-b",
                    offerId = null,
                    pricingPhases = listOf(PlayPricingPhase(1_990_000L)),
                ),
                PlaySubscriptionOffer(
                    offerToken = "trial-z",
                    offerId = "trial",
                    pricingPhases = listOf(PlayPricingPhase(0L), PlayPricingPhase(1_990_000L)),
                ),
                PlaySubscriptionOffer(
                    offerToken = "trial-a",
                    offerId = "trial",
                    pricingPhases = listOf(PlayPricingPhase(0L), PlayPricingPhase(1_990_000L)),
                ),
            ),
        )
        assertEquals("trial-a", selected?.offerToken)
    }

    @Test
    fun otherwisePicksLowestBasePlanOffer() {
        val selected = PlayOfferSelector.select(
            listOf(
                PlaySubscriptionOffer(
                    offerToken = "promo",
                    offerId = "intro",
                    pricingPhases = listOf(PlayPricingPhase(990_000L)),
                ),
                PlaySubscriptionOffer(
                    offerToken = "base-high",
                    offerId = null,
                    pricingPhases = listOf(PlayPricingPhase(2_990_000L)),
                ),
                PlaySubscriptionOffer(
                    offerToken = "base-low",
                    offerId = null,
                    pricingPhases = listOf(PlayPricingPhase(1_990_000L)),
                ),
            ),
        )
        assertEquals("base-low", selected?.offerToken)
    }

    @Test
    fun emptyOffersReturnNull() {
        assertNull(PlayOfferSelector.select(emptyList()))
    }
}
