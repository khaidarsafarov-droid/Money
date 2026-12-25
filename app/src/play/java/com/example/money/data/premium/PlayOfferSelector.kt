package com.example.money.data.premium

data class PlayPricingPhase(
    val priceAmountMicros: Long,
)

data class PlaySubscriptionOffer(
    val offerToken: String,
    val offerId: String?,
    val pricingPhases: List<PlayPricingPhase>,
)

object PlayOfferSelector {
    fun select(offers: List<PlaySubscriptionOffer>): PlaySubscriptionOffer? {
        val usable = offers.filter { it.offerToken.isNotBlank() }
        if (usable.isEmpty()) return null
        val namedTrial = usable
            .filter { offer ->
                offer.offerId?.equals(YEARLY_TRIAL_OFFER_ID, ignoreCase = true) == true
            }
            .sortedBy { it.offerToken }
        if (namedTrial.isNotEmpty()) return namedTrial.first()
        val trialOffers = usable
            .filter { offer -> offer.pricingPhases.any { it.priceAmountMicros == 0L } }
            .sortedBy { it.offerToken }
        if (trialOffers.isNotEmpty()) return trialOffers.first()
        val baseOffers = usable.filter { it.offerId.isNullOrBlank() }.ifEmpty { usable }
        return baseOffers.minWith(
            compareBy<PlaySubscriptionOffer> { basePriceMicros(it) }.thenBy { it.offerToken },
        )
    }

    private fun basePriceMicros(offer: PlaySubscriptionOffer): Long =
        offer.pricingPhases.lastOrNull { it.priceAmountMicros > 0L }?.priceAmountMicros
            ?: Long.MAX_VALUE

    const val YEARLY_TRIAL_OFFER_ID = "trial-7d"
}
