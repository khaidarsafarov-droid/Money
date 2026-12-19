package com.example.money.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrPayloadDecoderTest {

    @Test
    fun pairingPayloadAcceptsMoneyPairPrefix() {
        assertEquals("money-pair:1:abc:1234", QrPayloadDecoder.pairingPayload(" money-pair:1:abc:1234 "))
        assertNull(QrPayloadDecoder.pairingPayload("https://example.com"))
        assertNull(QrPayloadDecoder.pairingPayload(null))
    }
}
