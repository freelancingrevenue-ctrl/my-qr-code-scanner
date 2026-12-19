package com.example.mlkit

import android.net.Uri
import android.util.Patterns

object UrlDetector {

    private val WEB_URL_PATTERN = Regex(
        "(?i)\\b(?:https?://|www\\d{0,3}[.]|[a-z0-9.\\-]+[.][a-z]{2,4}/)(?:[^\\s()<>{}\\[\\]]+|\\([^\\s()]*?\\))+(?:\\([^\\s()]*?\\)|[^\\s`!()\\[\\]{};:'\".,<>?«»“”‘’])"
    )

    /**
     * Checks whether the provided text contains any detectable URL.
     */
    fun containsUrl(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val trimmed = text.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("www.", ignoreCase = true)
        ) {
            return true
        }
        return extractUrls(trimmed).isNotEmpty()
    }

    /**
     * Extracts all distinct valid web URLs found in the text.
     */
    fun extractUrls(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        val trimmed = text.trim()
        val results = mutableListOf<String>()

        // 1. Direct check if whole string is an explicit URL
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("www.", ignoreCase = true)
        ) {
            // Clean any trailing whitespace or punctuation
            val cleaned = cleanUrl(trimmed)
            results.add(cleaned)
        }

        // 2. Android built-in Patterns.WEB_URL matcher
        try {
            val matcher = Patterns.WEB_URL.matcher(trimmed)
            while (matcher.find()) {
                val match = matcher.group()
                val cleaned = cleanUrl(match)
                if (isValidUrlCandidate(cleaned) && !results.contains(cleaned)) {
                    results.add(cleaned)
                }
            }
        } catch (e: Exception) {
            // Fallback to regex
            val matches = WEB_URL_PATTERN.findAll(trimmed)
            for (m in matches) {
                val cleaned = cleanUrl(m.value)
                if (isValidUrlCandidate(cleaned) && !results.contains(cleaned)) {
                    results.add(cleaned)
                }
            }
        }

        return results
    }

    /**
     * Checks if the given text is solely a URL (without other narrative text).
     */
    fun isSolelyUrl(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val trimmed = text.trim()
        val urls = extractUrls(trimmed)
        if (urls.size != 1) return false
        val single = urls.first()
        return trimmed.equals(single, ignoreCase = true) ||
                trimmed.equals(formatUrl(single), ignoreCase = true) ||
                formatUrl(trimmed).equals(formatUrl(single), ignoreCase = true)
    }

    /**
     * Formats URL with https:// scheme if missing.
     */
    fun formatUrl(url: String): String {
        val trimmed = url.trim()
        return if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    /**
     * Extracts the domain name (host) for clean chip preview (e.g. "github.com", "android.com").
     */
    fun extractDomain(url: String): String {
        return try {
            val formatted = formatUrl(url)
            val uri = Uri.parse(formatted)
            val host = uri.host
            if (!host.isNullOrBlank()) {
                host.removePrefix("www.")
            } else {
                fallbackDomain(url)
            }
        } catch (e: Exception) {
            fallbackDomain(url)
        }
    }

    /**
     * Formats path or query preview (e.g. "/android/compose" or "?q=query").
     */
    fun extractPathPreview(url: String): String {
        return try {
            val formatted = formatUrl(url)
            val uri = Uri.parse(formatted)
            val path = uri.path ?: ""
            val query = uri.query
            val pathClean = if (path == "/") "" else path
            when {
                pathClean.isNotBlank() && !query.isNullOrBlank() -> "$pathClean?$query"
                pathClean.isNotBlank() -> pathClean
                !query.isNullOrBlank() -> "?$query"
                else -> ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun cleanUrl(raw: String): String {
        var clean = raw.trim()
        // Strip trailing punctuation often captured when inside prose
        val trailingPunctuation = charArrayOf('.', ',', ';', ':', ')', ']', '}', '"', '\'')
        while (clean.isNotEmpty() && clean.last() in trailingPunctuation) {
            clean = clean.dropLast(1)
        }
        return clean
    }

    private fun isValidUrlCandidate(url: String): Boolean {
        if (url.length < 4) return false
        if (url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true) ||
            url.startsWith("www.", ignoreCase = true)
        ) {
            return true
        }
        // Exclude common numerical decimals like 1.2 or abbreviations like e.g.
        val dot = url.indexOf('.')
        if (dot <= 0 || dot >= url.length - 2) return false
        val afterDot = url.substring(dot + 1).takeWhile { it.isLetter() }
        return afterDot.length in 2..10
    }

    private fun fallbackDomain(url: String): String {
        val stripped = url.removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
        return stripped.takeWhile { it != '/' && it != '?' && it != '#' }
    }
}
