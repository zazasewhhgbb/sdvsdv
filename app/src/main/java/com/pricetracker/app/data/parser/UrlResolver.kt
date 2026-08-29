package com.pricetracker.app.data.parser

import java.net.URL

/**
 * Resolves an image URL taken from a page's metadata against the page's own URL.
 *
 * Many sites publish `og:image` / `twitter:image` (and occasionally JSON-LD `image`) as a
 * relative path ("/media/product.jpg") or a protocol-relative URL ("//cdn.site.com/x.jpg")
 * rather than a full absolute URL. Coil (the image loader) cannot load either of those as-is -
 * it just silently fails to load, which is why product tiles were showing no picture even
 * though extraction technically "succeeded". Resolving against the source page's URL turns
 * both into a proper absolute URL the same way a browser would.
 */
object UrlResolver {

    fun resolve(possiblyRelativeUrl: String?, baseUrl: String): String? {
        val raw = possiblyRelativeUrl?.trim()
        if (raw.isNullOrBlank()) return null

        return try {
            URL(URL(baseUrl), raw).toString()
        } catch (e: Exception) {
            // If it can't be resolved into a valid URL at all, don't hand Coil something it
            // will just fail to load - drop it rather than pass along garbage.
            raw.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        }
    }
}
