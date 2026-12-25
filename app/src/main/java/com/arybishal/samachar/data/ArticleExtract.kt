package com.arybishal.samachar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-article reader: when the RSS feed only carries a summary, fetch the
 * original article page on-device and extract its body text for ads-free
 * in-app reading. Content is never republished to any server; source credit
 * + "Original मा पढ्नुहोस्" link stay prominent in UI.
 *
 * v1.7.0 rewrite (user report: "maximum news are not full, only
 * description"). Live diagnosis 2026-12-25 found the old extractor
 * returned ZERO paragraphs for whole portals:
 *  - Setopati: dropping <aside>…</aside> non-greedily swallowed the whole
 *    article (13 <p> -> 0) because an unclosed/nested aside wrapped it.
 *  - NepaliTelecom: same class of block-drop loss (0 paragraphs).
 *  - TechPana: body lives in <div class="paragraph">, not <p> (0 found),
 *    and its feed description is empty, so reader showed title only.
 * New approach, no blind block dropping:
 *  1. JSON-LD "articleBody" when the portal publishes it.
 *  2. Candidate text blocks (<p> and div.paragraph-style blocks) with
 *     boilerplate + link-density filtering.
 *  3. Element scoring: every div/section/article/main span is scored by
 *     the paragraph text inside it (hint classes boosted, related/
 *     sidebar/footer classes penalised); the tightest element keeping
 *     >=85% of the best score wins, so related-news rails stay out.
 *  4. Truncate at related-news headings inside the container.
 * Quality gate [isFullBody] decides "full" vs "description only" so a
 * short stored summary is never again treated as the full article.
 */
object ArticleExtract {
    private val cache = mutableMapOf<String, List<String>>()

    suspend fun fetchParagraphs(url: String, force: Boolean = false): List<String> {
        if (!force) cache[url]?.let { return it }
        if (!isSafePublicUrl(url)) return emptyList()
        val html = withContext(Dispatchers.IO) { Net.get(url, 20000) } ?: return emptyList()
        val paras = withContext(Dispatchers.Default) { extract(html) }
        if (paras.isNotEmpty()) {
            if (cache.size > 40) cache.clear()
            cache[url] = paras
        }
        return paras
    }

    fun chars(paras: List<String>): Int = paras.sumOf { it.length }

    /**
     * Is this text plausibly the FULL article, not just the description?
     * Genuinely short news exists, so a body several times longer than the
     * summary also counts; a stored copy of the summary never does.
     */
    fun isFullBody(paras: List<String>, summary: String = ""): Boolean {
        val c = chars(paras)
        if (c >= 600) return true
        if (paras.size >= 3 && c >= 400) return true
        val s = summary.trim().length
        return s in 1..400 && c >= 200 && c > s * 2
    }

    /** Only http(s) public URLs; block localhost/private/link-local hosts. */
    fun isSafePublicUrl(url: String): Boolean {
        val u = try { java.net.URI(url.trim()) } catch (_: Exception) { return false }
        val scheme = u.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = u.host?.lowercase() ?: return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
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

    // Only inert blocks are dropped. header/footer/nav/aside/form are NOT
    // dropped: portals nest/unclose them around the article (Setopati).
    private val DROP_BLOCKS = listOf("script", "style", "noscript", "svg", "iframe")

    private val HINTS = listOf(
        "entry-content", "post-content", "article-content", "article-body",
        "article__body", "story-content", "story-body", "news-content",
        "content-body", "detail-content", "single-content", "the-content",
        "main-content", "editor-box", "post-body", "article-text",
        "news-detail", "detail-news", "content-detail", "news__details",
        "single-post-content", "jeg_inner_content", "td-post-content",
        "content__desc", "uk-article", "body-content", "text-content",
        "article_details", "news_content",
    )
    private val BAD_CLASS = listOf(
        "related", "sidebar", "footer", "header", "navbar", "menu",
        "comment", "share", "social", "popular", "trending", "recommend",
        "advert", "banner", "widget", "breadcrumb", "newsletter", "popup",
        "modal", "aboutus", "about-us", "author-box", "tag-list",
    )

    private data class Block(val start: Int, val end: Int, val text: String)

    /** Extract readable paragraphs from article HTML. Pure, unit-tested. */
    fun extract(html: String): List<String> {
        if (html.isBlank()) return emptyList()
        val jsonLd = jsonLdBody(html)
        var s = html.take(2_500_000)
        for (tag in DROP_BLOCKS) {
            s = s.replace(Regex("(?is)<$tag\\b[^>]*>.*?</$tag>"), " ")
        }
        s = s.replace(Regex("(?is)<!--.*?-->"), " ")
        // Drop nav/footer only when small: a huge/unclosed one can wrap
        // the whole article (Setopati aside lesson), so never swallow big.
        for (tag in listOf("nav", "footer")) {
            s = Regex("(?is)<$tag\\b[^>]*>(.*?)</$tag>").replace(s) { m ->
                if (m.groupValues[1].length < 3000) " " else m.value
            }
        }
        val blocks = candidateBlocks(s)
        if (blocks.isEmpty()) {
            val fallback = divTextFallback(s)
            return if (chars(jsonLd) >= chars(fallback)) jsonLd else fallback
        }
        val picked = pickContainer(s, blocks)
        val paras = truncateAtRelated(picked.map { it.text }).take(80)
        if (chars(jsonLd) > chars(paras)) return jsonLd.take(80)
        if (chars(paras) < 250) {
            val fallback = divTextFallback(s)
            if (chars(fallback) > chars(paras) * 2) return fallback
        }
        return paras
    }

    /** <p> blocks + div.paragraph-style blocks (TechPana), cleaned. */
    private fun candidateBlocks(s: String): List<Block> {
        val out = mutableListOf<Block>()
        val seen = mutableSetOf<String>()
        fun add(start: Int, end: Int, inner: String) {
            val text = Rss.htmlToText(inner).replace(Regex("\\s+"), " ").trim()
            if (text.length < 40 || isBoilerplate(text)) return
            val linkChars = Regex("(?is)<a\\b[^>]*>(.*?)</a>").findAll(inner)
                .sumOf { Rss.htmlToText(it.groupValues[1]).replace(Regex("\\s+"), " ").trim().length }
            if (linkChars > text.length * 0.6) return
            if (!seen.add(text.take(80))) return
            out.add(Block(start, end, text))
        }
        for (m in Regex("(?is)<p\\b[^>]*>(.*?)</p>").findAll(s)) {
            add(m.range.first, m.range.last + 1, m.groupValues[1])
        }
        // div blocks whose class says paragraph (TechPana detail pages)
        for (m in Regex("(?is)<div\\b[^>]*class=\"[^\"]*paragraph[^\"]*\"[^>]*>(.*?)</div>")
            .findAll(s)) {
            add(m.range.first, m.range.last + 1, m.groupValues[1])
        }
        return out.sortedBy { it.start }
    }

    private data class Element(
        val start: Int, val end: Int, val tag: String, val cls: String,
        val inside: List<Block>, val score: Double,
    )

    /** Score container elements by paragraph text inside; tightest wins. */
    private fun pickContainer(s: String, blocks: List<Block>): List<Block> {
        val containers = setOf("div", "section", "article", "main", "td")
        val voidTags = setOf("br", "img", "hr", "input", "meta", "link",
            "source", "area", "base", "col", "embed", "track", "wbr")
        val stack = mutableListOf<Triple<String, Int, String>>()
        val elements = mutableListOf<Element>()
        val tagRe = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)((?:\\s[^>]*)?)(/?)>")
        for (m in tagRe.findAll(s)) {
            val closing = m.groupValues[1] == "/"
            val tag = m.groupValues[2].lowercase()
            val attrs = m.groupValues[3]
            if (tag in voidTags || m.groupValues[4] == "/") continue
            if (!closing) {
                stack.add(Triple(tag, m.range.first, attrs))
            } else {
                val idx = stack.indexOfLast { it.first == tag }
                if (idx < 0) continue
                val (t0, start, at) = stack[idx]
                while (stack.size > idx) stack.removeAt(stack.size - 1)
                if (t0 !in containers) continue
                val end = m.range.last + 1
                val inside = blocks.filter { it.start >= start && it.end <= end }
                if (inside.isEmpty()) continue
                val c = chars(inside.map { it.text })
                if (c < 300) continue
                val cls = (Regex("class=\"([^\"]*)\"").find(at)?.groupValues?.get(1) ?: "") +
                    " " + (Regex("id=\"([^\"]*)\"").find(at)?.groupValues?.get(1) ?: "")
                val cl = cls.lowercase()
                var score = c + 100.0 * inside.size
                if (HINTS.any { cl.contains(it) }) score *= 1.6
                if (t0 == "article") score *= 1.3
                if (BAD_CLASS.any { cl.contains(it) }) score *= 0.25
                if (c.toDouble() / maxOf(end - start, 1) < 0.02) score *= 0.6
                elements.add(Element(start, end, t0, cls.trim(), inside, score))
            }
        }
        if (elements.isEmpty()) return blocks
        val top = elements.maxByOrNull { it.score } ?: return blocks
        val topChars = chars(top.inside.map { it.text })
        val pick = elements
            .filter { chars(it.inside.map { b -> b.text }) >= topChars * 0.85 }
            .minByOrNull { it.end - it.start } ?: top
        return if (pick.score < top.score * 0.5) top.inside else pick.inside
    }

    private val RELATED_MARKERS = listOf(
        "सम्बन्धित समाचार", "यो पनि पढ्नुहोस्", "थप समाचार", "अन्य समाचार",
        "तपाईंलाई मन पर्न सक्छ", "related news", "also read", "read also",
        "recommended for you", "more news", "you may also like",
    )

    /** Cut a related-news rail that sits inside the article container. */
    private fun truncateAtRelated(paras: List<String>): List<String> {
        for (i in paras.indices) {
            if (i < 2) continue
            val t = paras[i].lowercase()
            if (paras[i].length < 120 && RELATED_MARKERS.any { t.startsWith(it) }) {
                return paras.take(i)
            }
        }
        return paras
    }

    /** JSON-LD articleBody (ICT Frame, NepaliTelecom publish it). */
    private fun jsonLdBody(html: String): List<String> {
        var best: List<String> = emptyList()
        val re = Regex("(?is)\"articleBody\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        for (m in re.findAll(html)) {
            val raw = unescapeJson(m.groupValues[1])
            val paras = raw.split(Regex("\\n{2,}|(?i)</p>"))
                .map { Rss.htmlToText(it).replace(Regex("\\s+"), " ").trim() }
                .filter { it.length >= 40 && !isBoilerplate(it) }
            if (chars(paras) > chars(best)) best = paras
        }
        return best
    }

    private fun unescapeJson(s: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n' -> { out.append('\n'); i += 2 }
                    't' -> { out.append(' '); i += 2 }
                    'r' -> { i += 2 }
                    'u' -> {
                        val hex = s.substring(i + 2, minOf(i + 6, s.length))
                        val code = hex.toIntOrNull(16)
                        if (code != null && hex.length == 4) {
                            out.append(code.toChar()); i += 6
                        } else { out.append(n); i += 2 }
                    }
                    else -> { out.append(n); i += 2 }
                }
            } else {
                out.append(c); i++
            }
        }
        return out.toString()
    }

    /** Last resort: long text lines from the whole page. */
    private fun divTextFallback(s: String): List<String> {
        val text = Rss.htmlToText(s)
        return text.lines().map { it.trim() }
            .filter { it.length >= 80 && !isBoilerplate(it) }
            .distinctBy { it.take(80) }.take(60)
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
