package io.github.g4mless.soyo

import io.github.g4mless.soyo.browser.UrlNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class UrlNormalizerTest {

    @Test
    fun `bare host gets https`() {
        assertEquals("https://example.com", UrlNormalizer.normalize("example.com"))
    }

    @Test
    fun `words become a search`() {
        assertEquals(
            "https://duckduckgo.com/?q=soyo+browser",
            UrlNormalizer.normalize("soyo browser")
        )
    }

    @Test
    fun `tracking params are stripped`() {
        assertEquals(
            "https://example.com/page?id=3",
            UrlNormalizer.normalize("https://example.com/page?utm_source=x&id=3&fbclid=abc")
        )
    }
}
