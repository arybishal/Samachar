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

class SamacharV11Test {
    @Test fun bsToAdRoundTrip() {
        assertEquals(LocalDate.of(2026, 12, 21), bsToAd(BsDate(2083, 9, 6)))
        assertEquals(LocalDate.of(2026, 4, 14), bsToAd(BsDate(2083, 1, 1)))
        assertEquals(LocalDate.of(2027, 4, 14), bsToAd(BsDate(2084, 1, 1)))
        // round trip across years/months
        for (bs in listOf(BsDate(2080, 1, 1), BsDate(2081, 5, 15), BsDate(2082, 12, 30),
            BsDate(2083, 9, 7), BsDate(2085, 3, 31), BsDate(2090, 12, 30))) {
            assertEquals(bs, adToBs(bsToAd(bs)))
        }
        assertEquals(30, bsMonthLength(2083, 9)) // Poush 2083
    }

    @Test fun feedDiscoveryParsing() {
        val html = """<html><head><title>Test Portal | News</title>
            <link rel="alternate" type="application/rss+xml" title="RSS" href="/feed" />
            <link rel="stylesheet" href="/style.css" />
            <link rel="alternate" type="application/atom+xml" href="https://cdn.example.com/atom.xml" />
            </head><body>hi</body></html>"""
        val links = FeedDiscovery.extractFeedLinks(html, "https://example.com/news")
        assertEquals(listOf("https://example.com/feed", "https://cdn.example.com/atom.xml"), links)
        assertEquals("Test Portal", FeedDiscovery.siteNameFrom(html, "https://example.com"))
        assertEquals("https://example.com", FeedDiscovery.normalizeUrl("example.com"))
        assertEquals("https://www.example.com", FeedDiscovery.normalizeUrl("www.example.com/"))
        assertNull(FeedDiscovery.normalizeUrl("not a url"))
        assertNull(FeedDiscovery.normalizeUrl("localhost"))
        val feed = """<rss><channel><item><title>क</title><link>https://x/1</link></item></channel></rss>"""
        assertEquals(1, FeedDiscovery.feedItemCount(feed))
        assertEquals(0, FeedDiscovery.feedItemCount("<html>no feed</html>"))
    }

    @Test fun landConverters() {
        assertEquals(5476.0, Tools.hillToSqFt(1.0, 0.0, 0.0, 0.0), 0.001)
        assertEquals(72900.0, Tools.teraiToSqFt(1.0, 0.0, 0.0), 0.001)
        val r = Tools.landFromSqFt(5476.0)
        assertEquals(1.0, r.ropani, 0.0001)
        assertEquals(16.0, r.aana, 0.0001)
        assertEquals(508.737, r.sqM, 0.01)
        val b = Tools.landFromSqFt(72900.0)
        assertEquals(20.0, b.kattha, 0.0001)
        assertEquals(13.3126, b.ropani, 0.001)
    }

    @Test fun emiAndAge() {
        val e = Tools.emi(1000000.0, 10.0, 5.0)!!
        assertEquals(21247.04, e.monthly, 1.0)
        assertTrue(e.totalInterest > 270000)
        assertNull(Tools.emi(0.0, 10.0, 5.0))
        val age = Tools.age(LocalDate.of(2000, 1, 15), LocalDate.of(2026, 12, 22))!!
        assertEquals(26, age.years); assertEquals(11, age.months); assertEquals(7, age.days)
        assertNull(Tools.age(LocalDate.of(2030, 1, 1), LocalDate.of(2026, 1, 1)))
    }

    @Test fun preetiToUnicode() {
        assertEquals("नेपाल", Preeti.toUnicode("g]kfn"))
        assertEquals("काठमाडौं", Preeti.toUnicode("sf7df8f}+"))
        assertEquals("सरकार", Preeti.toUnicode(";/sf/"))
        assertEquals("नेपाल सरकार", Preeti.toUnicode("g]kfn ;/sf/"))
        assertEquals("विद्यार्थी", Preeti.toUnicode("ljBfyL{"))
        assertEquals("शिक्षा", Preeti.toUnicode("lzIff"))
        assertEquals("स्थिति", Preeti.toUnicode("l:ylt"))
        assertEquals("कार्यक्रम", Preeti.toUnicode("sfo{qmd"))
        assertEquals("क्षेत्र", Preeti.toUnicode("If]q"))
        assertEquals("मन्त्रालय", Preeti.toUnicode("dGqfno"))
        assertEquals("राष्ट्र", Preeti.toUnicode("/fi6«"))
        assertEquals("श्रद्धा", Preeti.toUnicode(">4f"))
        assertEquals("परीक्षा", Preeti.toUnicode("k/LIff"))
        assertEquals("गर्ने", Preeti.toUnicode("ug{]"))
        assertEquals("२०८३", Preeti.toUnicode("@)*#"))
        assertEquals("म नेपाली हुँ।", Preeti.toUnicode("d g]kfnL x'F."))
        assertEquals("श्री", Preeti.toUnicode(">L"))
        assertEquals("धन्यवाद", Preeti.toUnicode("wGojfb"))
    }

    @Test fun radioParse() {
        val json = """[{"stationuuid":"a1","name":"Radio Kantipur","url_resolved":"https://stream.example.com/k.mp3","favicon":"","tags":"news","bitrate":128,"votes":100},
        {"stationuuid":"a2","name":"radio kantipur","url_resolved":"https://stream.example.com/k2.mp3","tags":"","bitrate":64,"votes":50},
        {"stationuuid":"a3","name":"Bad","url_resolved":"","tags":"","bitrate":0,"votes":1}]"""
        val stations = RadioData.parseStations(json)
        assertEquals(1, stations.size)
        assertEquals("Radio Kantipur", stations[0].name)
    }

    @Test fun radioParseHttpsOnly() {
        // http streams are blocked by Android cleartext policy — filtered out
        val json = """[{"stationuuid":"h1","name":"Ujyaalo","url_resolved":"http://stream.example.com/u.mp3","votes":9000},
        {"stationuuid":"h2","name":"Kalika FM","url_resolved":"https://stream.example.com/k.mp3","votes":9000}]"""
        val stations = RadioData.parseStations(json)
        assertEquals(1, stations.size)
        assertEquals("Kalika FM", stations[0].name)
    }

    @Test fun shareParse() {
        val indices = """[{"index":"Sensitive Index","close":440.0,"change":1.0,"perChange":0.2},
        {"index":"NEPSE Index","close":2561.23,"change":-10.14,"perChange":-0.39,
        "high":2575.0,"low":2555.0,"previousClose":2571.37,"generatedTime":"2026-12-21 15:00"}]"""
        val summary = """[{"detail":"Total Turnover Rs:","value":"3,143,585,486.05"},
        {"detail":"Total Traded Shares","value":"8,000,000"},
        {"detail":"Total Transactions","value":"45,000"},
        {"detail":"Total Scrips Traded","value":"320"}]"""
        val m = ShareData.parseMarket(indices, summary, """{"is_open":false}""")!!
        assertEquals(2561.23, m.index, 0.01)
        assertEquals(-10.14, m.change, 0.01)
        assertEquals(3143585486.05, m.turnover, 1.0)
        assertEquals(false, m.marketOpen)
        assertNull(ShareData.parseMarket(null, null, null))
        assertNull(ShareData.parseMarket("[]", null, null))

        val top = """{"top_gainer":[{"symbol":"ABC","ltp":500.0,"pointChange":45.0,
        "percentageChange":9.89,"securityName":"ABC Ltd"}],
        "top_loser":[{"symbol":"XYZ","ltp":200.0,"pointChange":-18.0,
        "percentageChange":-8.25,"securityName":"XYZ Ltd"}]}"""
        val (g, l) = ShareData.parseTopStocks(top)
        assertEquals("ABC", g[0].symbol); assertEquals("XYZ", l[0].symbol)

        val div = """{"symbols":["NABIL","HBL"],"records":[[0,10.0,5.0,15.0,"2026-12-01","2026-12-20","2082/83"],
        [1,0.0,12.0,12.0,"2026-11-15",null,"2082/83"]]}"""
        val ds = ShareData.parseDividends(div)
        assertEquals(2, ds.size)
        assertEquals("NABIL", ds[0].symbol) // newest first
        assertEquals("", ds[1].bookClose)
    }

    @Test fun patroHolidaysAndTithi() {
        // MoHA 2083 gazette dates
        assertTrue(PatroData.holidayFor(BsDate(2083, 1, 1))!!.contains("नव वर्ष"))
        assertTrue(PatroData.holidayFor(BsDate(2083, 7, 4))!!.contains("विजया दशमी"))
        assertTrue(PatroData.holidayFor(BsDate(2083, 9, 10))!!.contains("क्रिसमस"))
        assertNull(PatroData.holidayFor(BsDate(2084, 1, 1))) // 2084 not published yet
        assertTrue(PatroData.eventsInMonth(2083, 7).size >= 8)
        // Calculated tithi validated against known 2083 festival tithis
        assertEquals("शुक्ल पक्ष पूर्णिमा", PatroData.tithiFor(LocalDate.of(2026, 5, 1)))  // Buddha Jayanti
        assertEquals("शुक्ल पक्ष प्रतिपदा", PatroData.tithiFor(LocalDate.of(2026, 10, 11))) // Ghatasthapana
        assertEquals("शुक्ल पक्ष सप्तमी", PatroData.tithiFor(LocalDate.of(2026, 10, 17)))   // Fulpati
        assertEquals("शुक्ल पक्ष दशमी", PatroData.tithiFor(LocalDate.of(2026, 10, 21)))    // Vijaya Dashami
        assertEquals("शुक्ल पक्ष द्वितीया", PatroData.tithiFor(LocalDate.of(2026, 11, 11))) // Bhai Tika
    }
}
