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
}
