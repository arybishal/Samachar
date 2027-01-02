package com.arybishal.samachar

import com.arybishal.samachar.data.*
import com.arybishal.samachar.ui.RomanNepali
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
        // v2.0.6 patro anchors: 2 Jan 2027 (Sat) = 18 Poush 2083,
        // month boundary Poush 30 -> Magh 1, year boundary Chaitra 30
        assertEquals(BsDate(2083, 9, 18), adToBs(LocalDate.of(2027, 1, 2)))
        assertEquals(6, weekdayIndex(LocalDate.of(2027, 1, 2))) // Saturday
        assertEquals(BsDate(2083, 9, 30), adToBs(LocalDate.of(2027, 1, 14)))
        assertEquals(BsDate(2083, 10, 1), adToBs(LocalDate.of(2027, 1, 15)))
        assertEquals(BsDate(2083, 12, 30), adToBs(LocalDate.of(2027, 4, 13)))
        assertEquals(LocalDate.of(2027, 1, 2), bsToAd(BsDate(2083, 9, 18)))
        assertEquals(366, bsYearLength(2081)) // leap BS year
        assertEquals(365, bsYearLength(2083))
        assertEquals(30, bsMonthLength(2083, 9))
        assertEquals(29, bsMonthLength(2083, 10))
        // Poush 2083 grid: 1 Poush = Wed 16 Dec 2026 (offset 3),
        // 18 Poush lands in Saturday column
        assertEquals(3, weekdayIndex(bsToAd(BsDate(2083, 9, 1))))
        assertEquals(6, weekdayIndex(bsToAd(BsDate(2083, 9, 18))))
        assertTrue(PatroData.eventFor(BsDate(2083, 9, 15))!!.contains("ल्होछार"))
        assertNull(PatroData.eventFor(BsDate(2084, 1, 1))) // 2084 gazette unpublished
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

    // ---- v1.2.0 regression + new feature tests ----
    @Test fun shareDividendNullDateCrashRegression() {
        // Live bug: null announceDate sorted first + duplicate LazyColumn keys
        // crashed the share page on scroll (user report 2026-12-22).
        val div = """{"symbols":["ZFL","NABIL"],"records":[
            [0,0.0,5.0,5.0,null,null,"2082/83"],
            [0,0.0,5.0,5.0,null,null,"2082/83"],
            [1,10.0,5.0,15.0,"2026-12-01","2026-12-20","2082/83"]]}"""
        val ds = ShareData.parseDividends(div)
        assertEquals("NABIL", ds[0].symbol) // dated record first, not null-date
        assertTrue(ds.none { it.announceDate == "null" })
        val keys = ds.map { it.symbol + it.announceDate }
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test fun articleExtraction() {
        val html = """<html><head><style>x</style><script>bad()</script></head><body>
            <nav><p>Menu menu menu menu menu menu menu menu menu</p></nav>
            <article><p>काठमाडौं — यो समाचारको पहिलो अनुच्छेद हो जसमा मुख्य जानकारी छ र यो पर्याप्त लामो छ।</p>
            <p>दोस्रो अनुच्छेदमा थप विवरण छ, अधिकारीले भने अनुसार काम अगाडि बढेको छ भन्ने उल्लेख छ।</p>
            <p>Subscribe to our newsletter for daily updates and offers now</p></article>
            <footer><p>All rights reserved copyright footer text here ok</p></footer></body></html>"""
        val paras = ArticleExtract.extract(html)
        assertEquals(2, paras.size)
        assertTrue(paras[0].contains("पहिलो अनुच्छेद"))
        assertTrue(ArticleExtract.extract("").isEmpty())
        assertTrue(ArticleExtract.extract("<html><body>hi</body></html>").isEmpty())
    }

    @Test fun safeUrlValidation() {
        assertTrue(ArticleExtract.isSafePublicUrl("https://www.onlinekhabar.com/news/1"))
        assertFalse(ArticleExtract.isSafePublicUrl("https://localhost/admin"))
        assertFalse(ArticleExtract.isSafePublicUrl("http://192.168.1.1/router"))
        assertFalse(ArticleExtract.isSafePublicUrl("http://10.0.0.5/"))
        assertFalse(ArticleExtract.isSafePublicUrl("javascript:alert(1)"))
        assertFalse(ArticleExtract.isSafePublicUrl("file:///etc/passwd"))
        assertNull(FeedDiscovery.normalizeUrl("192.168.1.1"))
        assertNull(FeedDiscovery.normalizeUrl("https://user:pass@example.com"))
    }

    @Test fun abroadCalculators() {
        val r = AbroadTools.remittance(1000.0, 36.0, 15.0)!!
        assertEquals(985.0 * 36.0, r.receiveNpr, 0.01)
        assertNull(AbroadTools.remittance(100.0, 36.0, 100.0))
        assertEquals(1000.0, AbroadTools.remittanceForTarget(985.0 * 36, 36.0, 15.0)!!, 0.01)
        val sal = AbroadTools.salary(2600.0, 26.0, 8.0, 16.0, 1.25)!!
        assertEquals(100.0, sal.daily, 0.01)
        assertEquals(250.0, sal.overtimePay, 0.01)
        assertEquals(300.0, AbroadTools.splitEqually(1200.0, 4)!!, 0.01)
        assertNull(AbroadTools.splitEqually(1200.0, 0))
    }

    @Test fun savingsGoalMath() {
        val s = AbroadTools.savingsGoal(240000.0, 20000.0)!!
        assertEquals(12, s.monthsNeeded)
        val s2 = AbroadTools.savingsGoal(500000.0, 20000.0, alreadySaved = 100000.0,
            deadlineMonths = 20)!!
        assertEquals(20, s2.monthsNeeded)
        assertEquals(20000.0, s2.monthlyNeededForDeadline!!, 0.01)
        assertNull(AbroadTools.savingsGoal(100000.0, 0.0))
        assertEquals(0, AbroadTools.savingsGoal(100.0, 10.0, alreadySaved = 150.0)!!.monthsNeeded)
    }

    @Test fun expiryAndExpense() {
        val today = LocalDate.of(2026, 12, 22)
        assertEquals(30L, AbroadTools.daysUntil(LocalDate.of(2027, 1, 21), today))
        assertEquals(AbroadTools.ExpiryLevel.URGENT, AbroadTools.expiryLevel(30))
        assertEquals(AbroadTools.ExpiryLevel.EXPIRED, AbroadTools.expiryLevel(-1))
        val exps = listOf(
            AbroadTools.Expense(1, "खाना", 500.0, "खाना", today.toEpochDay()),
            AbroadTools.Expense(2, "भाडा", 1000.0, "भाडा/बसाइ", today.toEpochDay()),
            AbroadTools.Expense(3, "पुरानो", 999.0, "खाना", today.minusMonths(1).toEpochDay()),
        )
        assertEquals(1500.0, AbroadTools.monthTotal(exps, 2026, 12), 0.01)
        assertEquals("भाडा/बसाइ", AbroadTools.categoryTotals(exps, 2026, 12)[0].first)
    }

    @Test fun sportsParseAndTyping() {
        val raw = """{"results":[{"idEvent":"1","strHomeTeam":"Nepal","strAwayTeam":"Laos",
            "intHomeScore":"0","intAwayScore":"1","strLeague":"AFC Asian Cup",
            "dateEvent":"2026-03-31","strTime":"12:00:00"},
            {"idEvent":"1","strHomeTeam":"Nepal","strAwayTeam":"Laos",
            "intHomeScore":"0","intAwayScore":"1","strLeague":"AFC Asian Cup",
            "dateEvent":"2026-03-31","strTime":"12:00:00"}]}"""
        val ms = SportsData.parseMatches(raw, played = true)
        assertEquals(1, ms.size) // deduped
        assertEquals("Nepal", ms[0].home)
        assertTrue(SportsData.parseMatches(null, true).isEmpty())
        assertTrue(SportsData.parseMatches("{broken", true).isEmpty())
        assertEquals("नमस्ते", RomanNepali.convert("namaste"))
        assertTrue(RomanNepali.convert("mero naam").contains("मेरो"))
    }

    @Test fun emergencyNeedsMultiPortalConfirmation() {
        fun item(title: String, dup: Int) = NewsItem(
            id = "x", title = title, summary = "", body = "", link = "https://e.com",
            imageUrl = null, sourceId = "s", sourceName = "S", category = "समाज",
            publishedAt = 0L, dupCount = dup)
        assertFalse(isEmergency(item("भूकम्पको धक्का महसुस", 1))) // single portal: no alarm
        assertTrue(isEmergency(item("भूकम्पको धक्का महसुस", 2)))
        assertTrue(isEmergency(item("ठूलो घटना", 4)))
        assertFalse(isEmergency(item("मौसम सफा रहने", 2)))
    }

    @Test fun malformedDataFailsSoft() {
        assertTrue(ShareData.parseCompanies("{broken").isEmpty())
        assertTrue(ShareData.parseIpos("not json").isEmpty())
        assertNull(ShareData.parseMarket("[]", null, null))
        assertTrue(RadioData.parseStations("[]").isEmpty())
        assertTrue(Rss.parse("<rss></rss>", SOURCES[0]).isEmpty())
    }

    @Test fun categorizeRescueNotSports() {
        // v2.0.3 screenshot: helicopter rescue badged खेलकुद
        assertEquals("समाज", categorize(listOf("समाचार"),
            "उद्धारका लागि दुर्घटनास्थलमा अर्को हेलिकप्टर पठाइयो",
            "खेल मैदान नजिकैको क्षेत्रमा उद्धार कार्य जारी छ"))
        assertEquals("खेलकुद", categorize(listOf("खेलकुद"),
            "नेपालले क्रिकेट खेल जित्यो", ""))
        assertEquals("राजनीति", categorize(emptyList(),
            "प्रधानमन्त्रीले संसदमा सम्बोधन गरे", "खेलको प्रसंग पनि उठ्यो"))
    }
}
