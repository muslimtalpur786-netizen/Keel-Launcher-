package dev.keel.launcher.core.search

import java.net.URLEncoder

/** Real configurable web search provider builder (Google, DuckDuckGo, Brave, Startpage, or Custom). */
object SearchProviders {
    val PROVIDERS = listOf("GOOGLE", "DUCKDUCKGO", "BRAVE", "STARTPAGE", "CUSTOM")

    fun buildUrl(provider: String, query: String, customTemplate: String = ""): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return when (provider.uppercase()) {
            "DUCKDUCKGO" -> "https://duckduckgo.com/?q=$encoded"
            "BRAVE" -> "https://search.brave.com/search?q=$encoded"
            "STARTPAGE" -> "https://www.startpage.com/sp/search?query=$encoded"
            "CUSTOM" -> {
                val tpl = customTemplate.trim()
                if (tpl.startsWith("https://") && tpl.contains("{q}")) tpl.replace("{q}", encoded)
                else "https://www.google.com/search?q=$encoded"
            }
            else -> "https://www.google.com/search?q=$encoded"
        }
    }

    fun label(provider: String): String = when (provider.uppercase()) {
        "DUCKDUCKGO" -> "DuckDuckGo"
        "BRAVE" -> "Brave Search"
        "STARTPAGE" -> "Startpage"
        "CUSTOM" -> "Custom HTTPS"
        else -> "Google"
    }
}
