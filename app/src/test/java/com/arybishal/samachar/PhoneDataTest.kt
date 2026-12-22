package com.arybishal.samachar

import com.arybishal.samachar.data.Phone
import com.arybishal.samachar.data.PhoneData
import org.junit.Assert.*
import org.junit.Test

class PhoneDataTest {

    // Trimmed fixture in the real structure of
    // gadgetbytenepal.com/category/mobile-price-in-nepal/ (verified
    // 2026-12-22): h2 brand heading, Model|Best Buying Price table,
    // variant in the model cell, struck-through old price, (New) marks,
    // a heading-less Tecno table after ZTE, then the duplicate
    // "Overview" budget tables that must NOT be parsed.
    private val fixture = """
        <h2><a href="https://www.gadgetbytenepal.com/category/mobile-price-in-nepal/samsung/"><strong>Samsung</strong></a></h2>
        <table><tbody>
        <tr><td><strong>Model</strong></td><td><strong>Best Buying Price</strong></td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/samsung-galaxy-a07-price-nepal/">Galaxy A07</a> (4+64GB)</td><td>Rs. 25,499</td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/samsung-galaxy-a27-price-nepal/">Galaxy A27</a> (6+128GB)</td><td>Rs. <del>55,999</del> 61,999</td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/samsung-galaxy-a07s-price-nepal/">Galaxy A07s</a> (4+64GB)</td><td>Rs. 30,499 <mark>(New)</mark></td></tr>
        </tbody></table>
        <h2><strong>Apple iPhone</strong></h2>
        <table><tbody>
        <tr><td><strong>Model</strong></td><td><strong>Best Buying Price</strong></td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/iphone-15-price-nepal/">iPhone 15</a> (128GB)</td><td>Rs. <s>127,499</s> 145,999</td></tr>
        </tbody></table>
        <h2><strong>ZTE</strong></h2>
        <table><tbody>
        <tr><td><strong>Model</strong></td><td><strong>Best Buying Price</strong></td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/zte-a37e-price-nepal/">ZTE A37e</a> (3+64GB)</td><td>NPR 15,999 (New)</td></tr>
        </tbody></table>
        <table><tbody>
        <tr><td><strong>Model</strong></td><td><strong>Best Buying Price</strong></td></tr>
        <tr><td><a href="https://www.gadgetbytenepal.com/tecno-spark-go-3-price-nepal/">Spark Go 3</a> (4/64GB)</td><td>Rs. 21,999</td></tr>
        </tbody></table>
        <h2><strong>Mobile Price in Nepal Overview</strong></h2>
        <table><tbody>
        <tr><td>Product Name</td><td>Price in Nepal (NPR)</td></tr>
        <tr><td>Galaxy A07</td><td>NPR 99,999 (4GB+64GB)</td></tr>
        </tbody></table>
    """.trimIndent()

    @Test fun parseBrandTablesOnly() {
        val phones = PhoneData.parse(fixture)
        assertEquals(6, phones.size)

        val a07 = phones.first { it.model == "Galaxy A07" }
        assertEquals("Samsung", a07.brand)
        assertEquals(25_499L, a07.priceNpr)
        assertEquals("4GB RAM • 64GB storage", a07.specs)
        assertEquals("https://www.gadgetbytenepal.com/samsung-galaxy-a07-price-nepal/", a07.sourceUrl)
        assertNull(a07.imageUrl)

        // struck-through old price dropped, current price kept
        assertEquals(61_999L, phones.first { it.model == "Galaxy A27" }.priceNpr)
        assertEquals(145_999L, phones.first { it.model == "iPhone 15" }.priceNpr)
        assertEquals("Apple", phones.first { it.model == "iPhone 15" }.brand)
        assertEquals("128GB storage", phones.first { it.model == "iPhone 15" }.specs)

        // (New) marker is not part of model/price; Tecno prefix override
        assertEquals(30_499L, phones.first { it.model == "Galaxy A07s" }.priceNpr)
        assertEquals("Tecno", phones.first { it.model == "Spark Go 3" }.brand)

        // duplicate Overview table (conflicting 99,999) not parsed
        assertTrue(phones.none { it.priceNpr == 99_999L })
    }

    @Test fun parseEmptyAndGarbage() {
        assertTrue(PhoneData.parse("").isEmpty())
        assertTrue(PhoneData.parse("<html><body>no tables</body></html>").isEmpty())
    }

    @Test fun brandsAndFilter() {
        val phones = PhoneData.parse(fixture)
        assertEquals(listOf("Apple", "Samsung", "Tecno", "ZTE"), PhoneData.brands(phones))

        assertEquals(3, PhoneData.filter(phones, brand = "Samsung").size)
        assertEquals(6, PhoneData.filter(phones, brand = "सबै").size)
        assertEquals(1, PhoneData.filter(phones, query = "spark").size)
        assertEquals(2, PhoneData.filter(phones, maxPrice = 21_999).size)
        assertEquals(1, PhoneData.filter(phones, minPrice = 100_001).size)
        assertEquals(1, PhoneData.filter(phones, query = "galaxy", brand = "Samsung",
            minPrice = 40_000, maxPrice = 70_000).size)
        assertTrue(PhoneData.filter(phones, query = "nonexistent").isEmpty())
    }

    @Test fun cacheJsonRoundtrip() {
        val phones = listOf(
            Phone("Galaxy A07", "Samsung", 25_499, "4GB RAM • 64GB storage", null,
                "https://www.gadgetbytenepal.com/samsung-galaxy-a07-price-nepal/"),
            Phone("Quote \"Phone\" \\ test", "Tecno", 21_999, "", "https://x/y.jpg",
                PhoneData.SOURCE_URL),
        )
        val back = PhoneData.decodeJson(PhoneData.encodeJson(phones))
        assertEquals(phones, back)
        assertTrue(PhoneData.decodeJson("").isEmpty())
        assertTrue(PhoneData.decodeJson("not json").isEmpty())
    }
}
