package com.arybishal.samachar.data

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Lightweight RSS 2.0 parser tuned to the verified Nepali portal feeds. Pure Kotlin (unit-testable). */
object Rss {
    private val itemRegex = Regex("<item[ >](.*?)</item>", RegexOption.DOT_MATCHES_ALL)

    fun parse(xml: String, source: NewsSource): List<NewsItem> {
        val out = mutableListOf<NewsItem>()
        for (m in itemRegex.findAll(xml)) {
            val block = m.groupValues[1]
            val title = cleanText(tag(block, "title")) ?: continue
            if (title.isBlank()) continue
            val link = cleanText(tag(block, "link"))?.trim() ?: continue
            val descRaw = tag(block, "description") ?: ""
            val contentRaw = tag(block, "content:encoded") ?: ""
            val body = htmlToText(contentRaw)
            // feeds with empty description (TechPana): summary from body
            val summary = htmlToText(descRaw).take(600)
                .ifBlank { body.replace(Regex("\\s+"), " ").take(300) }
            val categories = Regex("<category[^>]*>(.*?)</category>", RegexOption.DOT_MATCHES_ALL)
                .findAll(block).map { cleanText(it.groupValues[1]) ?: "" }.filter { it.isNotBlank() }.toList()
            val image = extractImage(block, descRaw, contentRaw)
            val pub = parseDate(cleanText(tag(block, "pubDate")) ?: cleanText(tag(block, "dc:date")))
            out.add(
                NewsItem(
                    id = source.id + ":" + link.hashCode().toString(),
                    title = title.trim(),
                    summary = summary,
                    body = if (body.isNotBlank() && body.length > summary.length) body else "",
                    imageUrl = image,
                    link = link,
                    sourceId = source.id,
                    sourceName = source.nameNp,
                    category = categorize(categories, title, summary),
                    publishedAt = pub,
                )
            )
        }
        return out
    }

    private fun tag(block: String, name: String): String? {
        val r = Regex("<$name(?:\\s[^>]*)?>(.*?)</$name>", RegexOption.DOT_MATCHES_ALL)
        return r.find(block)?.groupValues?.get(1)
    }

    private fun extractImage(block: String, desc: String, content: String): String? {
        // <image>URL</image> (OnlineKhabar)
        tag(block, "image")?.let { val u = cleanText(it)?.trim(); if (!u.isNullOrBlank() && u.startsWith("http")) return u }
        // media:thumbnail / media:content url attr (Ratopati, BBC)
        Regex("<media:(?:thumbnail|content)[^>]*url=\"([^\"]+)\"").find(block)?.let { return it.groupValues[1] }
        // enclosure
        Regex("<enclosure[^>]*url=\"([^\"]+)\"[^>]*type=\"image").find(block)?.let { return it.groupValues[1] }
        Regex("<enclosure[^>]*type=\"image[^\"]*\"[^>]*url=\"([^\"]+)\"").find(block)?.let { return it.groupValues[1] }
        // first <img src> in description/content (Khabarhub, DeshSanchar)
        for (html in listOf(desc, content)) {
            Regex("<img[^>]*src=\"([^\"]+)\"").find(html)?.let {
                val u = it.groupValues[1]
                if (u.startsWith("http") && !u.contains("emoji") && !u.contains("gravatar")) return u
            }
        }
        return null
    }

    fun cleanText(raw: String?): String? {
        if (raw == null) return null
        var s = raw.trim()
        s = s.replace(Regex("^<!\\[CDATA\\["), "").replace(Regex("\\]\\]>$"), "")
        return decodeEntities(s).trim()
    }

    fun htmlToText(html: String): String {
        var s = html
        s = s.replace(Regex("^<!\\[CDATA\\["), "").replace(Regex("\\]\\]>$"), "")
        s = s.replace(Regex("(?i)<(script|style)[^>]*>.*?</\\1>", RegexOption.DOT_MATCHES_ALL), " ")
        s = s.replace(Regex("(?i)</p>|<br\\s*/?>|</div>|</li>"), "\n\n")
        s = s.replace(Regex("<[^>]+>"), " ")
        s = decodeEntities(s)
        s = s.replace(Regex("[ \\t\\u00A0]+"), " ")
        s = s.replace(Regex("\\n{3,}"), "\n\n")
        return s.lines().joinToString("\n") { it.trim() }.trim()
    }

    fun decodeEntities(s: String): String {
        // Repeat until stable: feeds double-encode entities
        // (&amp;nbsp; -> &nbsp; -> space), which v1.6.0 showed literally.
        var out = s
        repeat(3) {
            val before = out
            out = out
                .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&apos;", "'").replace("&#039;", "'").replace("&rsquo;", "’")
                .replace("&lsquo;", "‘").replace("&rdquo;", "”").replace("&ldquo;", "“")
                .replace("&hellip;", "…").replace("&mdash;", "—").replace("&ndash;", "–")
                .replace("&zwnj;", "").replace("&zwj;", "")
            out = Regex("&#(\\d+);").replace(out) { m ->
                val code = m.groupValues[1].toIntOrNull()
                if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else ""
            }
            out = Regex("&#x([0-9a-fA-F]+);").replace(out) { m ->
                val code = m.groupValues[1].toIntOrNull(16)
                if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else ""
            }
            if (out == before) return out
        }
        return out
    }

    private val DATE_FORMATS = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "EEE, dd MMM yyyy HH:mm Z",
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd HH:mm:ss",
    )

    fun parseDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0
        val s = raw.trim().replace(Regex("\\s+"), " ")
        for (pattern in DATE_FORMATS) {
            try {
                val f = SimpleDateFormat(pattern, Locale.ENGLISH)
                if (pattern.endsWith("'Z'")) f.timeZone = TimeZone.getTimeZone("UTC")
                val d = f.parse(s)
                if (d != null) return d.time
            } catch (_: Exception) { }
        }
        return 0
    }
}
