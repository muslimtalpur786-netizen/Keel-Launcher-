package dev.keel.launcher.core.search

import org.junit.Assert.assertTrue
import org.junit.Test

class SearchProvidersTest {
    @Test fun buildsEncodedHttpsSearchUrlsAndBlocksUnsafeCustomTemplates() {
        assertTrue(SearchProviders.buildUrl("DUCKDUCKGO", "hello world").startsWith("https://duckduckgo.com/?q=hello+world"))
        assertTrue(SearchProviders.buildUrl("BRAVE", "keel").startsWith("https://search.brave.com/search?q=keel"))
        assertTrue(SearchProviders.buildUrl("CUSTOM", "test", "https://kagi.com/search?q={q}").startsWith("https://kagi.com/search?q=test"))
        assertTrue(SearchProviders.buildUrl("CUSTOM", "test", "http://evil.example/?q={q}").startsWith("https://www.google.com/search?q=test"))
    }
}
