package com.arybishal.samachar

import com.arybishal.samachar.data.*
import com.arybishal.samachar.update.Updater
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class SamacharTest {
    @Test fun bsDateToday() {
        // Verified: 21 Dec 2026 = 6 Poush 2083
        assertEquals(BsDate(2083, 9, 6), adToBs(LocalDate.of(2026, 12, 21)))
        assertEquals(BsDate(2083, 1, 1), adToBs(LocalDate.of(2026, 4, 14)))
        assertEquals(BsDate(2083, 9, 1), adToBs(LocalDate.of(2026, 12, 16)))
        assertEquals(BsDate(2084, 1, 1), adToBs(LocalDate.of(2027, 4, 14)))
    }

    @Test fun rssParseOnlineKhabarStyle() {
        val xml = """<rss><channel><item>
            <title>परीक्षण समाचार शीर्षक</title>
            <link>https://www.onlinekhabar.com/2026/12/1/test</link>
            <pubDate>Mon, 21 Dec 2026 14:00:10 +0000</pubDate>
            <category><![CDATA[राजनीति]]></category>
            <description><![CDATA[छोटो सारांश यहाँ छ।]]></description>
            <content:encoded><![CDATA[<p>पहिलो अनुच्छेद लामो छ, धेरै शब्दहरू छन् यहाँ परीक्षणका लागि।</p><p>दोस्रो अनुच्छेद पनि छ।</p>]]></content:encoded>
            <image>https://www.onlinekhabar.com/img.jpg</image>
        </item></channel></rss>"""
        val items = Rss.parse(xml, SOURCES[0])
        assertEquals(1, items.size)
        assertEquals("https://www.onlinekhabar.com/img.jpg", items[0].imageUrl)
        assertEquals("राजनीति", items[0].category)
        assertTrue(items[0].publishedAt > 0)
        assertTrue(items[0].body.contains("पहिलो अनुच्छेद"))
    }

    @Test fun rssParseMediaThumbnailAndEntities() {
        val xml = """<rss><channel><item>
            <title>&#8216;खेल&#8217; समाचार</title><link>https://www.ratopati.com/story/1</link>
            <category>खेलकुद</category><description><![CDATA[क्रिकेट खेलको विवरण]]></description>
            <pubDate>Mon, 21 Dec 2026 19:43:58 +0545</pubDate>
            <media:thumbnail width="976" height="549" url="https://npcdn.ratopati.com/a.webp"/>
        </item></channel></rss>"""
        val items = Rss.parse(xml, SOURCES[2])
        assertEquals(1, items.size)
        assertEquals("https://npcdn.ratopati.com/a.webp", items[0].imageUrl)
        assertEquals("खेलकुद", items[0].category)
        assertTrue(items[0].title.contains("खेल"))
    }

    @Test fun dedupeSameStory() {
        fun item(id: String, title: String, src: String) = NewsItem(
            id, title, "सारांश", "", null, "https://x/$id", src, src, "राजनीति", 1000)
        val items = listOf(
            item("1", "सरकारले नयाँ बजेट सार्वजनिक गर्‍यो आज", "a"),
            item("2", "सरकारले नयाँ बजेट सार्वजनिक गर्‍यो", "b"),
            item("3", "क्रिकेटमा नेपालको शानदार जित", "c"),
        )
        val out = dedupe(items)
        assertEquals(2, out.size)
        assertEquals(2, out.maxOf { it.dupCount })
    }

    @Test fun rashifalParse() {
        val html = """<html><body><p>काठमाडौँ – २०८३ साल पुस ६ गते सोमबार। मङ्सिर शुक्ल पक्षको द्वादशी तिथि।</p>
        <p>मेष :</p><p>दिन राम्रो छ । हरेक क्षेत्रमा गरेको लगानीबाट फाइदा हुनेछ । साथीभाइ दाहिना भएकाले पहुँच विस्तार हुनेछ ।</p>
        <p>वृष :</p><p>लगानीको क्षेत्रमा सफलता मिल्नेछ । सम्पत्तिको सदुपयोग गर्दा फाइदा हुनेछ । परिवारमा भने खटपटी हुने योग छ ।</p>
        <p>मिथुन :</p><p>एकल निर्णयमा बाधा हुनेछ । साथीसँग सहकार्य गरेमा फाइदा हुनेछ । शिक्षाको क्षेत्रमा प्रयास निरन्तर गर्नुपर्नेछ ।</p>
        <p>कर्कट : अनुत्पादक क्षेत्रको लगानीले घाटा हुनेछ । दाजुभाइको सल्लाहमा अगाडि बढेमा दिन सहज हुनेछ । सचेत बन्नु राम्रो हुनेछ ।</p>
        <p>सिंह :</p><p>भाग्यको उदय हुनेछ । लगानीका क्षेत्रमा सफलता मिल्नेछ । परिवारको साथ र सहयोग मिल्नेछ । दिन सहज बन्नेछ ।</p>
        <p>कन्या :</p><p>दिन राम्रो भए पनि गलत ठाउँमा लगानी भए घाटा हुनेछ । स्वास्थ्यको क्षेत्रमा भने सुधार हुनेछ । प्रेम सम्बन्ध सुमधुर बन्नेछ ।</p>
        <p>तुला :</p><p>दिन राम्रो छ । आज सम्पत्ति आर्जन हुनेछ । शिक्षामा गरेको प्रयास सफल बन्नेछ । दक्षिणको यात्रा नगर्नु राम्रो हुनेछ ।</p>
        <p>वृश्चिक :</p><p>दिन सहज छ । आम्दानीका स्रोत बलिया छन् । सामाजिक क्षेत्रको लगानीबाट फाइदा हुनेछ । बोल्दा सचेत बन्नुपर्नेछ ।</p>
        <p>धनु :</p><p>दिन राम्रो छ । विदेशमा गरेको लगानीबाट फाइदा हुनेछ । स्वास्थ्यमा सुधार हुने दिन छ । सचेत बन्नु राम्रो हुनेछ ।</p>
        <p>मकर :</p><p>सञ्चित धन खर्च हुनेछ । सहकर्मीसँग सहकार्य गरेर मात्र निर्णय गर्नु राम्रो हुनेछ । परिवारबाट घाटा हुने भएकाले सचेत बन्नुपर्नेछ ।</p>
        <p>कुम्भ :</p><p>दिन राम्रो छ । दीर्घकालीन योजना बनाउन सकिन्छ । गुरुसँगको परामर्शले मन हलुका हुनेछ । साथीले सहयोग गर्नेछन् ।</p>
        <p>मीन :</p><p>दैनिकी सहज छ । परिवारको साथ र सहयोग मिल्नेछ । पूर्वको लामो यात्रा नगर्नु राम्रो हुनेछ । बिहान पिपलको दर्शन गरेमा दिन सहज बन्नेछ ।</p>
        </body></html>"""
        val r = Repository.parseRashifalHtml(html, "आजको राशिफल", "https://khabarhub.com/x")
        assertNotNull(r)
        assertEquals(12, r!!.byRashi.size)
        assertTrue(r.tithi.contains("द्वादशी"))
    }

    @Test fun versionCompare() {
        assertTrue(Updater.isNewer("1.0.1", "1.0.0"))
        assertTrue(Updater.isNewer("1.1.0", "1.0.9"))
        assertFalse(Updater.isNewer("1.0.0", "1.0.0"))
        assertFalse(Updater.isNewer("0.9.9", "1.0.0"))
    }

    @Test fun nepaliDigitsAndGrouping() {
        assertEquals("२०८३", npNum(2083))
        assertEquals("२,४८,१००", npGrouped(248100.0))
        assertEquals("३९.४२", npGrouped(39.42, 2))
    }
}
