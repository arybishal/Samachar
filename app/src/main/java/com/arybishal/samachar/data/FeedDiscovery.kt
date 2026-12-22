package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI

/**
 * RSS auto-discovery from a website link (user request v1.1.0):
 * user pastes only the website URL; the app finds the feed itself.
 * Order: 1) the URL itself is a feed  2) <link rel="alternate" type="application/rss+xml">
 * in the page HTML  3) common paths /feed, /rss, /feed.xml, ...
 * Every candidate is validated by actually parsing items from it.
 */
object FeedDiscovery {

    data class Found(val feedUrl: String, val siteName: String, val itemCount: Int, val homeUrl: String)

    val COMMON_PATHS = listOf(
        "/feed", "/rss", "/feed.xml", "/rss.xml", "/index.xml",
        "/?feed=rss2", "/feed/rss", "/atom.xml", "/news/feed",
    )

    /** Normalise user input: add https:// if missing, trim. Null if not a plausible host. */
    fun normalizeUrl(input: String): String? {
        var s = input.trim().trimEnd('/')
        if (s.isBlank() || s.contains(' ')) return null
        if (!s.startsWith("http://", true) && !s.startsWith("https://", true)) s = "https://$s"
        return try {
            val uri = URI(s)
            // Security: no credentials-in-URL, no localhost/private hosts
            if (uri.userInfo != null) return null
            if (uri.host.isNullOrBlank() || !uri.host.contains('.')) null
            else if (!ArticleExtract.isSafePublicUrl(s)) null
            else s.replaceFirst("http://", "https://")
        } catch (_: Exception) { null }
    }

    fun originOf(url: String): String = try {
        val u = URI(url)
        "${u.scheme}://${u.host}" + if (u.port > 0) ":${u.port}" else ""
    } catch (_: Exception) { url }

    /** Extract feed URLs from HTML <link rel="alternate" type="application/rss+xml|atom+xml" href="...">. Pure, unit-tested. */
    fun extractFeedLinks(html: String, baseUrl: String): List<String> {
        val out = mutableListOf<String>()
        val linkRegex = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
        for (m in linkRegex.findAll(html)) {
            val tag = m.value
            val type = Regex("""type\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(tag)?.groupValues?.get(1)?.lowercase() ?: continue
            if (!type.contains("rss") && !type.contains("atom") && !type.contains("xml")) continue
            val href = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(tag)?.groupValues?.get(1)?.trim() ?: continue
            resolveUrl(baseUrl, href)?.let { if (it !in out) out.add(it) }
        }
        return out
    }

    fun resolveUrl(base: String, href: String): String? = try {
        when {
            href.startsWith("http://", true) || href.startsWith("https://", true) -> href
            href.startsWith("//") -> "https:$href"
            href.startsWith("/") -> originOf(base) + href
            else -> originOf(base) + "/" + href
        }
    } catch (_: Exception) { null }

    /** Site display name from <title> or host. Pure, unit-tested. */
    fun siteNameFrom(html: String?, url: String): String {
        if (!html.isNullOrBlank()) {
            val t = Regex("""<title[^>]*>(.*?)</title>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.get(1)
            val clean = Rss.cleanText(t)?.substringBefore("|")?.substringBefore("–")
                ?.substringBefore("-")?.trim()
            if (!clean.isNullOrBlank() && clean.length in 2..60) return clean
        }
        val host = try { URI(url).host ?: url } catch (_: Exception) { url }
        return host.removePrefix("www.").substringBefore(".")
            .replaceFirstChar { it.uppercase() }
    }

    /** Does this body look like a parseable RSS/Atom feed with items? Returns item count. */
    fun feedItemCount(body: String?): Int {
        if (body.isNullOrBlank()) return 0
        val head = body.take(4000).lowercase()
        if (!head.contains("<rss") && !head.contains("<feed") && !head.contains("<channel")) return 0
        val probe = NewsSource("probe", "probe", "probe", "", "")
        return try { Rss.parse(body, probe).size } catch (_: Exception) { 0 }
    }

    /**
     * Discover + validate a feed for [input]. Returns null with no side effects
     * if nothing parseable is found (UI shows a clear Nepali error).
     */
    suspend fun discover(input: String): Found? = withContext(Dispatchers.IO) {
        val url = normalizeUrl(input) ?: return@withContext null
        val origin = originOf(url)
        val tried = mutableSetOf<String>()

        suspend fun tryFeed(candidate: String, htmlForName: String?): Found? {
            if (!tried.add(candidate)) return null
            val body = Net.get(candidate, 12000) ?: return null
            val count = feedItemCount(body)
            if (count == 0) return null
            val name = siteNameFrom(htmlForName, origin)
            return Found(candidate, name, count, origin)
        }

        // 1) the pasted URL itself might already be a feed
        val first = Net.get(url, 12000)
        if (first != null && feedItemCount(first) > 0) {
            return@withContext Found(url, siteNameFrom(null, origin), feedItemCount(first), origin)
        }
        // 2) feed <link> tags in the page (or homepage if a subpage was pasted)
        val pages = listOfNotNull(first?.let { url to it },
            if (url != origin) Net.get(origin, 12000)?.let { origin to it } else null)
        for ((pageUrl, html) in pages) {
            for (href in extractFeedLinks(html, pageUrl)) {
                tryFeed(href, html)?.let { return@withContext it }
            }
        }
        // 3) common paths
        val htmlForName = pages.firstOrNull()?.second
        for (path in COMMON_PATHS) {
            tryFeed(origin + path, htmlForName)?.let { return@withContext it }
        }
        null
    }
}
