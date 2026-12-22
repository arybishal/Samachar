package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-article reader (v1.2.0, user item 10): when the RSS feed only carries
 * a summary, fetch the original article page on-device and extract its body
 * text for ads-free in-app reading. Content is never republished to any
 * server; source credit + "Original मा पढ्नुहोस्" link stay prominent in UI.
 * Extraction is defensive: scripts/styles/nav/ads removed, only paragraph
 * text kept, length-capped, fails soft to summary + original link.
 */
object ArticleExtract {
    private val cache = mutableMapOf<String, List<String>>()

    suspend fun fetchParagraphs(url: String): List<String> {
        cache[url]?.let { return it }
        if (!isSafePublicUrl(url)) return emptyList()
        val html = withContext(Dispatchers.IO) { Net.get(url, 20000) } ?: return emptyList()
        val paras = withContext(Dispatchers.Default) { extract(html) }
        if (paras.isNotEmpty()) {
            if (cache.size > 40) cache.clear()
            cache[url] = paras
        }
        return paras
    }

    /** Only http(s) public URLs; block localhost/private/link-local hosts. */
    fun isSafePublicUrl(url: String): Boolean {
        val u = try { java.net.URI(url.trim()) } catch (_: Exception) { return false }
        val scheme = u.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = u.host?.lowercase() ?: return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
        // numeric IP hosts: reject private / loopback / link-local ranges
        val parts = host.split(".")
        if (parts.size == 4 && parts.all { it.toIntOrNull() != null }) {
            val a = parts[0].toInt(); val b = parts[1].toInt()
            if (a == 10 || a == 127 || a == 0) return false
            if (a == 172 && b in 16..31) return false
            if (a == 192 && b == 168) return false
            if (a == 169 && b == 254) return false
        }
        if (host == "::1" || host.startsWith("[")) return false
        return true
    }

    private val DROP_BLOCKS = listOf(
        "script", "style", "noscript", "nav", "header", "footer", "aside",
        "form", "iframe", "svg", "button", "select", "textarea",
    )

    /** Extract readable paragraphs from article HTML. Pure, unit-tested. */
    fun extract(html: String): List<String> {
        if (html.isBlank()) return emptyList()
        var s = html.take(2_500_000)
        for (tag in DROP_BLOCKS) {
            s = s.replace(Regex("(?is)<$tag\\b[^>]*>.*?</$tag>"), " ")
        }
        s = s.replace(Regex("(?is)<!--.*?-->"), " ")
        // Prefer the main article container when present.
        val container = findContainer(s)
        val scope = container ?: s
        val paras = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        for (m in Regex("(?is)<p\\b[^>]*>(.*?)</p>").findAll(scope)) {
            val text = Rss.htmlToText(m.groupValues[1]).replace(Regex("\\s+"), " ").trim()
            if (text.length < 40) continue
            if (isBoilerplate(text)) continue
            val key = text.take(80)
            if (!seen.add(key)) continue
            paras.add(text)
            if (paras.size >= 80) break
        }
        // Fallback: some portals put body in divs without <p>
        if (paras.sumOf { it.length } < 400) {
            val text = Rss.htmlToText(scope)
            val lines = text.lines().map { it.trim() }
                .filter { it.length >= 80 && !isBoilerplate(it) }
                .distinctBy { it.take(80) }.take(60)
            if (lines.sumOf { it.length } > paras.sumOf { it.length }) return lines
        }
        return paras
    }

    private fun findContainer(html: String): String? {
        // <article> first
        Regex("(?is)<article\\b[^>]*>(.*)</article>").find(html)?.let {
            if (it.groupValues[1].length > 500) return it.groupValues[1]
        }
        // common WordPress / portal content classes
        val classHints = listOf(
            "entry-content", "post-content", "article-content", "article-body",
            "story-content", "news-content", "content-body", "detail-content",
            "single-content", "the-content", "main-content",
        )
        var best: String? = null
        for (hint in classHints) {
            val re = Regex("(?is)<(div|section|main)\\b[^>]*class=\"[^\"]*$hint[^\"]*\"[^>]*>(.*)")
            val m = re.find(html) ?: continue
            val body = m.groupValues[2]
            if (best == null || body.length > best.length) best = body
        }
        return best
    }

    private fun isBoilerplate(text: String): Boolean {
        val t = text.lowercase()
        val markers = listOf(
            "cookie", "subscribe", "sign up", "newsletter", "advertisement",
            "follow us", "all rights reserved", "privacy policy", "terms of",
            "यो पनि पढ्नुहोस्", "सम्बन्धित समाचार", "थप समाचार", "सेयर गर्नुहोस्",
            "share this", "read more", "also read", "recommended",
        )
        return markers.any { t.contains(it) } && text.length < 220
    }
}
