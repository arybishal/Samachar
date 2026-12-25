package com.arybishal.samachar

import com.arybishal.samachar.data.ArticleExtract
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.NotifyHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.7.0: full-article extraction (portal shapes that returned zero
 * paragraphs before) + notification no-repeat / cap rules.
 */
class FullNewsNotifyTest {
    private fun item(id: String, title: String, link: String = "https://example.com/$id",
                     at: Long = 1000L) = NewsItem(
        id, title, "विवरण", "", null, link, "src", "स्रोत", "समाज", at)

    private val para1 = "काठमाडौं — यो समाचारको पहिलो अनुच्छेद हो जसमा मुख्य जानकारी " +
        "विस्तारमा दिइएको छ र यो पर्याप्त लामो अनुच्छेद हो।"
    private val para2 = "दोस्रो अनुच्छेदमा थप विवरण छ, अधिकारीले भने अनुसार काम " +
        "अगाडि बढेको छ भन्ने कुरा यसमा स्पष्ट उल्लेख गरिएको छ।"
    private val para3 = "तेस्रो अनुच्छेदमा स्थानीय बासिन्दाको भनाइ र आगामी योजना " +
        "बारे जानकारी दिइएको छ, जसले समाचारलाई पूरा बनाउँछ।"

    @Test fun setopatiAsideDoesNotSwallowArticle() {
        // unclosed aside wrapping the article killed extraction before
        val html = """<html><body><aside class="promo"><div>ad</div>
            <div class="editor-box"><p>$para1</p><p>$para2</p><p>$para3</p></div>
            </body></html>"""
        val paras = ArticleExtract.extract(html)
        assertEquals(3, paras.size)
        assertTrue(ArticleExtract.isFullBody(paras, "विवरण"))
    }

    @Test fun techpanaDivParagraphBody() {
        val html = """<html><body><div class="content__desc">
            <div class="article-body">
            <div class="paragraph">$para1</div>
            <div class="paragraph">$para2</div>
            <div class="paragraph">$para3</div>
            </div></div></body></html>"""
        val paras = ArticleExtract.extract(html)
        assertEquals(3, paras.size)
    }

    @Test fun jsonLdArticleBody() {
        val body = "$para1\\n\\n$para2\\n\\n$para3"
        val html = """<html><head><script type="application/ld+json">
            {"@type":"NewsArticle","articleBody":"$body"}</script></head>
            <body><p>छोटो</p></body></html>"""
        val paras = ArticleExtract.extract(html)
        assertEquals(3, paras.size)
    }

    @Test fun relatedRailTruncatedAndSidebarExcluded() {
        val html = """<html><body>
            <div class="entry-content"><p>$para1</p><p>$para2</p><p>$para3</p>
            <p>सम्बन्धित समाचार</p><p>$para1 अर्को</p></div>
            <div class="sidebar"><p>$para2 साइडबार</p><p>$para3 साइडबार</p></div>
            </body></html>"""
        val paras = ArticleExtract.extract(html)
        assertEquals(3, paras.size)
        assertTrue(paras.none { it.contains("साइडबार") })
    }

    @Test fun fullBodyQualityGate() {
        assertFalse(ArticleExtract.isFullBody(listOf("छोटो विवरण मात्र"), "छोटो विवरण मात्र"))
        assertFalse(ArticleExtract.isFullBody(emptyList(), "विवरण"))
        assertTrue(ArticleExtract.isFullBody(listOf(para1, para2, para3), "विवरण"))
        // genuinely short news: body several times the summary counts
        assertTrue(ArticleExtract.isFullBody(listOf(para1 + para2), "छोटो"))
    }

    @Test fun notifiedNeverRepeatsAcrossPortals() {
        val a = item("onlinekhabar:1", "सरकारले नयाँ बजेट सार्वजनिक गर्‍यो आज",
            "https://www.onlinekhabar.com/2026/12/1/budget")
        // same story, another portal, reworded + tracking query
        val b = item("setopati:9", "सरकारले नयाँ बजेट सार्वजनिक गर्‍यो",
            "https://setopati.com/news/9?utm_source=feed")
        val history = NotifyHistory.record(emptyMap(), listOf(a), 5000L)
        assertTrue(NotifyHistory.wasNotified(a, history))
        assertTrue(NotifyHistory.freshOnly(listOf(b), history).isEmpty())
        // canonical link match even with different title/id
        val c = item("x:1", "बिल्कुल फरक शीर्षक यहाँ छ",
            "http://onlinekhabar.com/2026/12/1/budget/")
        assertTrue(NotifyHistory.wasNotified(c, history))
    }

    @Test fun historyPruneKeepsNewestAndDropsExpired() {
        val now = 100L * 24 * 3600_000L
        var h = NotifyHistory.record(emptyMap(), listOf(item("old", "पुरानो समाचार शीर्षक")), 0L)
        h = NotifyHistory.record(h, listOf(item("new", "नयाँ समाचार शीर्षक यहाँ")), now)
        assertFalse(h.keys.any { it == "i:old" }) // >30 days expired
        assertTrue(h.keys.any { it == "i:new" })
        val roundTrip = NotifyHistory.parse(NotifyHistory.serialize(h))
        assertEquals(h, roundTrip)
    }

    @Test fun dailyCapMath() {
        assertEquals(5, NotifyHistory.remainingToday(10, 5))
        assertEquals(0, NotifyHistory.remainingToday(10, 12))
        assertEquals(Int.MAX_VALUE, NotifyHistory.remainingToday(0, 99))
        assertEquals(10, NotifyHistory.validDailyCap(7))
        assertEquals(5, NotifyHistory.DIGEST_COUNT)
    }

    @Test fun digestExactlyFiveAndNoFill() {
        val words = listOf("Budget passed parliament","Cricket team wins match","Monsoon rain floods valley","School opens new library","Highway expansion begins soon","Hospital adds emergency ward","Election commission announces dates","Trade fair attracts visitors","Film festival screens classics","Farmers harvest paddy crop","Tourists flock mountain trails","Solar plant generates power","Bus service routes expanded","Vaccination drive reaches villages","Students win science award","Smartphone launch draws crowd","Football league final tonight","Cabinet reshuffle expected tomorrow","Stock market index rises","Cultural parade celebrates heritage")
        val items = words.mapIndexed { i, w ->
            item("n$i", w, at = i * 1000L)
        }
        assertEquals(5, NotifyHistory.pickDigest(items, emptyMap()).size)
        val seen = NotifyHistory.record(emptyMap(), items.take(18), 1000L)
        val picked = NotifyHistory.pickDigest(items, seen)
        assertEquals(2, picked.size) // only fresh, never topped up
    }
}
