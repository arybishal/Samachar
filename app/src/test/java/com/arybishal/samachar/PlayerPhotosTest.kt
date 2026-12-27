package com.arybishal.samachar

import com.arybishal.samachar.data.PlayerPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPhotosTest {
    @Test fun acceptsNepalCricketerRejectsWrongPerson() {
        val raw = """{"query":{"pages":{
          "1":{"title":"Sandeep Lamichhane","description":"Nepalese cricketer",
               "thumbnail":{"source":"https://thumb.wikimedia.org/a.jpg?utm=x"}},
          "2":{"title":"Rashid Khan","description":"Afghan cricketer (born 1998)",
               "thumbnail":{"source":"https://thumb.wikimedia.org/b.jpg"}},
          "3":{"title":"Aasif Sheikh","description":"Indian actor",
               "thumbnail":{"source":"https://thumb.wikimedia.org/c.jpg"}},
          "4":{"title":"Aasif Sheikh (cricketer)","description":"Nepalese cricketer (born 2001)"}
        }}}"""
        val out = PlayerPhotos.parseWikiPhotos(raw,
            listOf("Sandeep Lamichhane", "Rashid Khan", "Aasif Sheikh"))
        assertEquals("https://thumb.wikimedia.org/a.jpg", out["Sandeep Lamichhane"])
        assertTrue("Rashid Khan" !in out) // Afghan Rashid rejected
        assertTrue("Aasif Sheikh" !in out) // actor rejected, cricketer has no photo
    }

    @Test fun redirectSpellingVariantMapsBack() {
        val raw = """{"query":{
          "redirects":[{"from":"Gulsan Jha","to":"Gulshan Jha"}],
          "pages":{"9":{"title":"Gulshan Jha","description":"Nepalese cricketer",
            "thumbnail":{"source":"https://thumb.wikimedia.org/g.jpg"}}}}}"""
        val out = PlayerPhotos.parseWikiPhotos(raw, listOf("Gulsan Jha"))
        assertEquals("https://thumb.wikimedia.org/g.jpg", out["Gulsan Jha"])
    }

    @Test fun indexRoundTrip() {
        val idx = PlayerPhotos.parseIndex(
            """{"sandeep":{"url":"https://x/y.jpg","checkedAt":123,"hash":"ab"}}""")
        assertEquals("https://x/y.jpg", idx["sandeep"]?.url)
        assertEquals(123L, idx["sandeep"]?.checkedAt)
    }
}
