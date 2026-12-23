package com.arybishal.samachar

import com.arybishal.samachar.data.TtsText
import com.arybishal.samachar.data.VoicePack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v1.6.0: Nepali voice text prep + voice-pack extraction guards. */
class VoiceTest {

    @Test fun numberWordsNepali() {
        assertEquals("शून्य", TtsText.numberWords(0))
        assertEquals("चौबीस", TtsText.numberWords(24))
        assertEquals("उनान्सय", TtsText.numberWords(99))
        assertEquals("एक सय", TtsText.numberWords(100))
        assertEquals("दुई हजार त्रियासी", TtsText.numberWords(2083))
        assertEquals("एक लाख पच्चीस हजार", TtsText.numberWords(125000))
        assertEquals("तीन करोड", TtsText.numberWords(30000000))
    }

    @Test fun cleanStripsUrlsMarkupAndSpeaksNumbers() {
        val out = TtsText.clean(
            "<p>काठमाडौंमा तापक्रम २४ डिग्री, https://example.com/news हेर्नुहोस्।</p>")
        assertFalse(out.contains("example.com"))
        assertFalse(out.contains("<"))
        assertTrue(out.contains("चौबीस डिग्री"))
    }

    @Test fun cleanPercentDecimalCurrency() {
        assertTrue(TtsText.clean("वृद्धि ५% भयो").contains("पाँच प्रतिशत"))
        assertTrue(TtsText.clean("दर ३.५ छ").contains("तीन दशमलव पाँच"))
        assertTrue(TtsText.clean("रु. ५००").contains("पाँच सय रुपैयाँ"))
        assertTrue(TtsText.clean("Rs 1,250").contains("एक हजार दुई सय पचास रुपैयाँ"))
    }

    @Test fun sentencesSplitOnDandaAndChunkLong() {
        val s = TtsText.sentences("शीर्षक", listOf(
            "पहिलो वाक्य हो। दोस्रो वाक्य पनि हो! तेस्रो के हो?"))
        assertEquals(4, s.size)
        val long = (1..40).joinToString(", ") { "यो एउटा लामो वाक्यको भाग हो" } + "।"
        val chunks = TtsText.sentences("", listOf(long))
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 220 })
    }

    @Test fun englishWordsKept() {
        val out = TtsText.clean("Nepal ले World Cup खेल्ने छ।")
        assertTrue(out.contains("Nepal"))
        assertTrue(out.contains("World Cup"))
    }

    @Test fun voicePackWhitelist() {
        assertTrue(VoicePack.isAllowedEntry(
            "vits-piper-ne_NP-google-medium/ne_NP-google-medium.onnx"))
        assertTrue(VoicePack.isAllowedEntry(
            "vits-piper-ne_NP-google-medium/espeak-ng-data/ne_dict"))
        assertTrue(VoicePack.isAllowedEntry(
            "vits-piper-ne_NP-google-medium/espeak-ng-data/lang/inc/ne"))
        // huge unrelated dictionaries and anything outside the pack are dropped
        assertFalse(VoicePack.isAllowedEntry(
            "vits-piper-ne_NP-google-medium/espeak-ng-data/ru_dict"))
        assertFalse(VoicePack.isAllowedEntry("evil.sh"))
        assertFalse(VoicePack.isAllowedEntry(
            "vits-piper-ne_NP-google-medium/../../evil"))
    }

    @Test fun voicePackZipSlipGuard() {
        val base = File("/tmp/voice-test-base")
        assertNull(VoicePack.safeChild(base,
            "vits-piper-ne_NP-google-medium/../../etc/passwd"))
        val ok = VoicePack.safeChild(base,
            "vits-piper-ne_NP-google-medium/espeak-ng-data/ne_dict")
        assertTrue(ok!!.path.endsWith("espeak-ng-data/ne_dict"))
    }
}
