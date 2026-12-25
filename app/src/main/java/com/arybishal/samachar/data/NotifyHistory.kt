package com.arybishal.samachar.data

import java.security.MessageDigest

/**
 * v1.7.0 notification no-repeat + frequency rules (user report
 * 2026-12-25: "15-20 notifications a day, same notification repeats;
 * once notified, that news must never come again — only different news").
 *
 * Root causes fixed here:
 *  - Breaking / headline / morning digest each kept a SEPARATE seen-set,
 *    so the same story was notified once per type.
 *  - pickHeadlines filled up to 10 with already-seen items (repeats).
 *  - Seen-sets were capped by arbitrary take(200/300) on an unordered
 *    Set, silently forgetting notified stories -> they came back.
 *  - Morning digest had no dedup at all; breaking ran every 30 min.
 *
 * Now ONE persistent history across every news notification type:
 * key = id + normalized-title hash + canonical-link hash, each with the
 * time notified. Same story from another portal (similar title) is also
 * excluded. History keeps 30 days / 4000 keys, oldest evicted first —
 * inside that window a notified story can never repeat.
 */
object NotifyHistory {
    const val MAX_KEYS = 4000
    const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
    /** User order 2026-12-25: digest carries exactly 5 news, not 10. */
    const val DIGEST_COUNT = 5
    const val DEFAULT_DAILY_CAP = 10
    val DAILY_CAP_OPTIONS = listOf(5, 10, 15, 0) // 0 = no cap

    fun validDailyCap(v: Int): Int = if (v in DAILY_CAP_OPTIONS) v else DEFAULT_DAILY_CAP

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }.take(24)

    /** Canonical link: scheme/www/trailing-slash/query stripped. */
    fun canonicalLink(link: String): String {
        var u = link.trim().lowercase()
        u = u.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        u = u.substringBefore("?").substringBefore("#").trimEnd('/')
        return u
    }

    /** All identity keys for one story; any match = already notified. */
    fun keysFor(item: NewsItem): Set<String> = setOf(
        "i:" + item.id,
        "t:" + hash(normalizeTitle(item.title)),
        "u:" + hash(canonicalLink(item.link)),
        // normalized title itself, so a reworded same-story headline
        // from another portal can be similarity-checked against history
        "n:" + normalizeTitle(item.title),
    )

    /** Token similarity for same story with a reworded headline. */
    fun titleTokens(title: String): Set<String> =
        normalizeTitle(title).split(" ").filter { it.length > 2 }.toSet()

    fun similarTitle(a: Set<String>, b: Set<String>): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        val inter = a.intersect(b).size
        return inter.toDouble() / minOf(a.size, b.size) >= 0.72
    }

    /** Serialised history: lines of "key|epochMillis". Pure, tested. */
    fun parse(raw: String): LinkedHashMap<String, Long> {
        val out = LinkedHashMap<String, Long>()
        for (line in raw.split("\n")) {
            val idx = line.lastIndexOf('|')
            if (idx <= 0) continue
            val at = line.substring(idx + 1).toLongOrNull() ?: continue
            out[line.substring(0, idx)] = at
        }
        return out
    }

    fun serialize(history: Map<String, Long>): String =
        history.entries.joinToString("\n") { "${it.key}|${it.value}" }

    /** Drop expired, then oldest-first until under the key cap. */
    fun prune(history: Map<String, Long>, now: Long): LinkedHashMap<String, Long> {
        val fresh = history.entries.filter { now - it.value <= MAX_AGE_MS }
            .sortedBy { it.value }
        val kept = if (fresh.size > MAX_KEYS) fresh.takeLast(MAX_KEYS) else fresh
        return LinkedHashMap<String, Long>().apply { kept.forEach { put(it.key, it.value) } }
    }

    fun wasNotified(item: NewsItem, history: Map<String, Long>): Boolean =
        keysFor(item).any { it in history }

    /**
     * Filter out anything already notified (any type, any portal) and
     * same-story duplicates inside the batch itself.
     */
    fun freshOnly(items: List<NewsItem>, history: Map<String, Long>): List<NewsItem> {
        val out = mutableListOf<NewsItem>()
        val keptTokens = history.keys.filter { it.startsWith("n:") }
            .map { titleTokens(it.removePrefix("n:")) }.toMutableList()
        for (item in items) {
            if (wasNotified(item, history)) continue
            val tokens = titleTokens(item.title)
            if (keptTokens.any { similarTitle(it, tokens) }) continue
            out.add(item); keptTokens.add(tokens)
        }
        return out
    }

    /** Record items as notified now; returns pruned history to persist. */
    fun record(
        history: Map<String, Long>, items: List<NewsItem>, now: Long,
    ): LinkedHashMap<String, Long> {
        val merged = LinkedHashMap(history)
        for (item in items) for (k in keysFor(item)) merged[k] = now
        return prune(merged, now)
    }

    /**
     * Digest selection: exactly [DIGEST_COUNT] fresh news (fewer only when
     * fewer fresh exist; never filled with repeats). Empty when nothing
     * new — the worker then sends nothing at all.
     */
    fun pickDigest(items: List<NewsItem>, history: Map<String, Long>): List<NewsItem> {
        val sorted = items.sortedWith(
            compareByDescending<NewsItem> { it.dupCount }
                .thenByDescending { it.publishedAt })
        return freshOnly(sorted, history).take(DIGEST_COUNT)
    }

    /**
     * Daily cap: [sentToday] counts individual news notifications posted
     * today (digest counts as its 5). Returns how many may still be sent.
     */
    fun remainingToday(cap: Int, sentToday: Int): Int =
        if (cap <= 0) Int.MAX_VALUE else maxOf(0, cap - sentToday)

    /** Nepal-day key for the daily counter, e.g. "2026-12-25". */
    fun dayKey(now: Long): String =
        java.time.Instant.ofEpochMilli(now)
            .atZone(java.time.ZoneId.of("Asia/Kathmandu")).toLocalDate().toString()
}
