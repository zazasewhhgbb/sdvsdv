package com.pricetracker.app.data.parser

/**
 * Isolates the price-looking token out of a longer, possibly "polluted" text blob, before
 * handing it to [PriceParser].
 *
 * Motivation: many storefronts render a price inside an element that also contains a label,
 * e.g. `<div class="product-price">1499,-<span>XXL-Pris</span></div>`. jsoup's `Element.text()`
 * concatenates all of that into `"1499,- XXL-Pris"`. [PriceParser] strips whitespace before
 * anything else, which glues the hyphen from "XXL-Pris" onto the end of "1499,-", turning a
 * perfectly good, unambiguous price into something it correctly refuses to guess at.
 *
 * This never invents a price - it only narrows a noisy string down to the first substring that
 * looks like a number (with optional grouping/decimal separators, an optional Nordic "no-øre"
 * suffix of "," or "." + "-", or a leading/trailing currency symbol), stopping at the first
 * character that can't be part of that number (a space, a letter, an unrelated dash). If nothing
 * number-like is present at all, it returns null rather than guess.
 */
object PriceTextExtractor {

    // A digit run that always ends on a digit (never a trailing separator) - critical so that a
    // final "," or "." isn't greedily swallowed here before the Nordic ",-"/".-" suffix pattern
    // below gets a chance to claim it (that separator+dash pairing must stay intact together).
    private val NUMBER = "\\d(?:[\\d.,]*\\d)?"

    private val PRICE_TOKEN = Regex(
        "[$€£]\\s?$NUMBER(?:[.,]-)?" + // currency symbol prefixed, e.g. "€199,-", "$49.99"
            "|$NUMBER(?:[.,]-)?\\s?[$€£]" + // currency symbol suffixed, e.g. "49.99$"
            "|$NUMBER[.,]-" + // Nordic "no-øre" suffix, e.g. "1499,-"
            "|$NUMBER" // plain grouped/decimal number, last resort
    )

    fun extractToken(rawText: String): String? {
        if (!Regex("\\d").containsMatchIn(rawText)) return null
        return PRICE_TOKEN.find(rawText)?.value?.trim()?.takeIf { it.isNotBlank() }
    }
}
