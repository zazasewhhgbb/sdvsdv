package com.pricetracker.app.data.parser

import com.pricetracker.app.utils.CurrencyUtils
import org.jsoup.nodes.Document

/**
 * METHOD 5 (last resort): scans the page's own visible text for a number sitting right next to
 * a currency word/symbol ("489 kr", "kr 489", "€49.99", "$49.99"), for sites that show a price
 * on the page but don't publish it through any of the structured channels the other four
 * strategies look for (no JSON-LD Product, no og:price/product:price meta tags, and the price
 * element doesn't match any of the common CSS patterns in [HtmlFallbackParser]).
 *
 * This is deliberately the last thing tried, and deliberately more cautious than the other
 * strategies about what counts as "confident": a page often has more than one currency-tagged
 * number on it (shipping cost, a related/"you might also like" product, a loyalty-points
 * value...), so a single scattered match isn't enough to trust. The one exception is when the
 * SAME number is the only currency-tagged value on the page, or clearly appears more often than
 * any other candidate (the current price is very often shown twice - once prominently, once in
 * a "buy" button or aria-label). If no candidate is a clear winner, this returns null rather
 * than guess, same as every other strategy here.
 *
 * If NO currency-tagged number is found anywhere on the page, this also tries bare Nordic
 * "no-øre" prices (e.g. "1499,-") that have no currency word/symbol attached at all - some
 * Nordic storefronts rely on the site/language context to convey the currency instead of
 * tagging every price. Same "clear winner" safety check applies.
 */
object TextScanParser {

    private val CURRENCY_AMOUNT = Regex(
        "\\b(?:kr|nok|sek|dkk|eur|usd|gbp)\\b\\s?\\d[\\d.,]*" +
            "|\\d[\\d.,]*\\s?\\b(?:kr|nok|sek|dkk|eur|usd|gbp)\\b" +
            "|[$€£]\\s?\\d[\\d.,]*" +
            "|\\d[\\d.,]*\\s?[$€£]",
        RegexOption.IGNORE_CASE
    )
    private val DIGITS = Regex("\\d[\\d.,]*")

    /** Bare Nordic "no-øre" price, e.g. "1499,-" or "1.499,-", with NO currency word or symbol
     *  attached anywhere - common on Nordic storefronts that rely on the site/language itself to
     *  convey the currency rather than tagging every price. Only used as a fallback below, when
     *  the page has no currency-tagged number anywhere (see class doc: this method is already
     *  the last resort, so this is a fallback within a fallback). */
    private val NORDIC_NO_OERE = Regex("(?<![\\d,.])\\d[\\d.,]*[.,]-(?!\\d)")

    fun tryParse(document: Document, sourceUrl: String): ParsedProduct? {
        val bodyText = document.body()?.text().orEmpty()

        val pricesByValue = mutableMapOf<Double, Int>()
        var currency: String? = null

        for (match in CURRENCY_AMOUNT.findAll(bodyText)) {
            val digits = DIGITS.find(match.value)?.value ?: continue
            val price = PriceParser.parse(digits) ?: continue
            if (price <= 0.0) continue
            pricesByValue[price] = (pricesByValue[price] ?: 0) + 1
            if (currency == null) currency = CurrencyUtils.detectCurrency(match.value)
        }

        if (pricesByValue.isEmpty()) {
            for (match in NORDIC_NO_OERE.findAll(bodyText)) {
                val price = PriceParser.parse(match.value) ?: continue
                if (price <= 0.0) continue
                pricesByValue[price] = (pricesByValue[price] ?: 0) + 1
            }
        }

        if (pricesByValue.isEmpty()) return null

        val ranked = pricesByValue.entries.sortedByDescending { it.value }
        val winner = ranked.first()
        val isClearWinner = ranked.size == 1 || winner.value > ranked[1].value
        if (!isClearWinner) return null

        val name = document.selectFirst("meta[property=\"og:title\"]")?.attr("content")?.takeIf { it.isNotBlank() }
            ?: document.selectFirst("title")?.text()?.takeIf { it.isNotBlank() }
        val image = UrlResolver.resolve(
            document.selectFirst("meta[property=\"og:image\"]")?.attr("content"),
            sourceUrl
        )

        return ParsedProduct(
            name = name,
            imageUrl = image,
            price = winner.key,
            currency = currency,
            sourceUrl = sourceUrl,
            extractionMethod = "TextScan"
        )
    }
}
