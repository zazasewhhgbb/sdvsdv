package com.pricetracker.app.parser

import com.pricetracker.app.data.parser.PriceTextExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceTextExtractorTest {

    @Test fun `clean number passes through unchanged`() {
        assertEquals("349.90", PriceTextExtractor.extractToken("349.90"))
    }

    @Test fun `price glued to a label via a shared text node is isolated`() {
        assertEquals("1499,-", PriceTextExtractor.extractToken("1499,- XXL-Pris"))
    }

    @Test fun `price glued directly with no space is isolated`() {
        assertEquals("1499,-", PriceTextExtractor.extractToken("1499,-XXL-Pris"))
    }

    @Test fun `currency symbol prefixed price is isolated`() {
        assertEquals("€199,-", PriceTextExtractor.extractToken("Now only €199,- while stocks last"))
    }

    @Test fun `text with no digits returns null`() {
        assertNull(PriceTextExtractor.extractToken("Call for price"))
    }
}
