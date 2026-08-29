package com.pricetracker.app.data.parser

import com.pricetracker.app.utils.CurrencyUtils
import org.jsoup.nodes.Document

/**
 * METHOD 3 & 4: standard <title>/meta description, plus a small set of very common ecommerce
 * HTML patterns (itemprop=price, common "price"/"product-price" class names, <meta name=twitter:*>).
 * Intentionally NOT a large per-website selector library (project rule 14 explicitly warns
 * against that) - this is a last-resort, best-effort pass. If it can't find a confident price,
 * it returns null and the caller reports "could not read this website" rather than guessing.
 */
object HtmlFallbackParser {

    private val PRICE_SELECTORS = listOf(
        "[itemprop=price]",
        "meta[itemprop=price]",
        ".price .amount",
        ".product-price",
        ".product__price",
        "[data-price]",
        "[data-testid*=price]",
        "[data-testid*=Price]",
        "[class*=price]",
        "[class*=Price]",
        ".sale-price",
        ".current-price",
        ".price"
    )

    fun tryParse(document: Document, sourceUrl: String): ParsedProduct? {
        val name = document.selectFirst("meta[name=\"twitter:title\"]")?.attr("content")
            ?.takeIf { it.isNotBlank() }
            ?: document.selectFirst("title")?.text()?.takeIf { it.isNotBlank() }

        val rawImage = document.selectFirst("meta[name=\"twitter:image\"]")?.attr("content")
            ?.takeIf { it.isNotBlank() }
            ?: document.selectFirst("meta[itemprop=image]")?.attr("content")
        val image = UrlResolver.resolve(rawImage, sourceUrl)

        val priceRaw = findPriceText(document) ?: return null
        val price = PriceParser.parse(priceRaw) ?: return null
        val currency = CurrencyUtils.detectCurrency(priceRaw)
            ?: document.selectFirst("meta[itemprop=priceCurrency]")?.attr("content")
                ?.takeIf { CurrencyUtils.isKnownCode(it) }

        return ParsedProduct(
            name = name,
            imageUrl = image,
            price = price,
            currency = currency,
            sourceUrl = sourceUrl,
            extractionMethod = "HTML-fallback"
        )
    }

    /**
     * Tries every selector (not just the first one that matches *something*), and for each
     * matched element tries several increasingly-broad text sources, isolating a clean price
     * token from each via [PriceTextExtractor] before checking whether [PriceParser] can make
     * sense of it. A selector whose element text turns out to be unparseable (e.g. a price glued
     * to an adjacent label like "1499,- XXL-Pris") no longer aborts extraction entirely - we just
     * move on to the next selector/candidate instead of giving up on the whole page.
     */
    private fun findPriceText(document: Document): String? {
        for (selector in PRICE_SELECTORS) {
            val el = document.selectFirst(selector) ?: continue
            val rawCandidates = listOfNotNull(
                el.attr("content").takeIf { it.isNotBlank() },
                el.attr("data-price").takeIf { it.isNotBlank() },
                el.ownText().takeIf { it.isNotBlank() }, // this element's own text, no children -
                                                          // avoids concatenating a nearby label
                el.text().takeIf { it.isNotBlank() }
            )
            for (raw in rawCandidates) {
                val token = PriceTextExtractor.extractToken(raw) ?: continue
                if (PriceParser.parse(token) != null) return token
            }
        }
        return null
    }
}
