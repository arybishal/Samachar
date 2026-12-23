package com.arybishal.samachar.data

/**
 * v1.6.0: prepare Nepali news text for the local Piper voice.
 * Pure Kotlin (unit-tested): strips URLs/markup, turns digits into Nepali
 * number words (the voice reads "२०८३" poorly as raw digits), expands a few
 * common symbols, and splits into short sentences for sentence-by-sentence
 * synthesis. English words are kept as-is.
 */
object TtsText {

    private val UNDER_100 = arrayOf(
        "शून्य", "एक", "दुई", "तीन", "चार", "पाँच", "छ", "सात", "आठ", "नौ",
        "दश", "एघार", "बाह्र", "तेह्र", "चौध", "पन्ध्र", "सोह्र", "सत्र", "अठार", "उन्नाइस",
        "बीस", "एक्काइस", "बाइस", "तेइस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताइस", "अठ्ठाइस", "उनन्तीस",
        "तीस", "एकतीस", "बत्तीस", "तेत्तीस", "चौंतीस", "पैँतीस", "छत्तीस", "सैँतीस", "अड्तीस", "उनन्चालीस",
        "चालीस", "एकचालीस", "बयालीस", "त्रिचालीस", "चवालीस", "पैँतालीस", "छयालीस", "सच्चालीस", "अठचालीस", "उनन्चास",
        "पचास", "एकाउन्न", "बाउन्न", "त्रिपन्न", "चवन्न", "पचपन्न", "छपन्न", "सन्ताउन्न", "अन्ठाउन्न", "उनन्साठी",
        "साठी", "एकसट्ठी", "बासट्ठी", "त्रिसट्ठी", "चौसट्ठी", "पैँसट्ठी", "छयासट्ठी", "सड्सट्ठी", "अड्सट्ठी", "उनन्सत्तरी",
        "सत्तरी", "एकहत्तर", "बहत्तर", "त्रिहत्तर", "चौहत्तर", "पचहत्तर", "छयहत्तर", "सतहत्तर", "अठहत्तर", "उनासी",
        "असी", "एकासी", "बयासी", "त्रियासी", "चौरासी", "पचासी", "छयासी", "सतासी", "अठासी", "उनान्नब्बे",
        "नब्बे", "एकान्नब्बे", "बयान्नब्बे", "त्रियान्नब्बे", "चौरान्नब्बे", "पन्चान्नब्बे", "छयान्नब्बे", "सन्तान्नब्बे", "अन्ठान्नब्बे", "उनान्सय",
    )

    /** Nepali words for 0 .. 99,99,99,999 (करोड सम्म); larger falls back to digit-by-digit. */
    fun numberWords(n: Long): String {
        if (n < 0) return "ऋण " + numberWords(-n)
        if (n < 100) return UNDER_100[n.toInt()]
        val parts = mutableListOf<String>()
        var rest = n
        val crore = rest / 10_000_000; rest %= 10_000_000
        val lakh = rest / 100_000; rest %= 100_000
        val thousand = rest / 1_000; rest %= 1_000
        val hundred = rest / 100; rest %= 100
        if (crore > 0) parts += numberWords(crore) + " करोड"
        if (lakh > 0) parts += UNDER_100[lakh.toInt()] + " लाख"
        if (thousand > 0) parts += UNDER_100[thousand.toInt()] + " हजार"
        if (hundred > 0) parts += UNDER_100[hundred.toInt()] + " सय"
        if (rest > 0) parts += UNDER_100[rest.toInt()]
        return parts.joinToString(" ")
    }

    private fun asciiDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '०'..'९') '0' + (c - '०') else c)
    }

    /** Clean one paragraph for speech (no sentence splitting). */
    fun clean(raw: String): String {
        var t = raw
        // markup / entities left over from extraction
        t = t.replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", " र ")
            .replace("&quot;", " ").replace("&#39;", " ").replace("&apos;", " ")
        // URLs and emails are not spoken
        t = t.replace(Regex("https?://\\S+"), " ")
            .replace(Regex("www\\.\\S+"), " ")
            .replace(Regex("\\S+@\\S+\\.\\S+"), " ")
        t = asciiDigits(t)
        // grouped numbers: 1,23,456 -> 123456
        t = t.replace(Regex("(?<=\\d),(?=\\d)"), "")
        // decimals: 3.5 -> तीन दशमलव पाँच ; percent and currency words
        t = t.replace(Regex("(\\d+)\\.(\\d+)")) { m ->
            val whole = m.groupValues[1].toLongOrNull() ?: 0L
            val frac = m.groupValues[2].map { UNDER_100[it - '0'] }.joinToString(" ")
            numberWords(whole) + " दशमलव " + frac
        }
        t = t.replace(Regex("(\\d+)\\s*%")) { m ->
            numberWords(m.groupValues[1].toLongOrNull() ?: 0L) + " प्रतिशत"
        }
        t = t.replace(Regex("(?i)\\bRs\\.?\\s*(\\d+)")) { m ->
            numberWords(m.groupValues[1].toLongOrNull() ?: 0L) + " रुपैयाँ"
        }
        t = t.replace(Regex("रु\\.\\s*(\\d+)")) { m ->
            numberWords(m.groupValues[1].toLongOrNull() ?: 0L) + " रुपैयाँ"
        }
        // plain integers (dates/years included: 2083 -> दुई हजार त्रियासी)
        t = t.replace(Regex("\\d+")) { m ->
            val v = m.value.toLongOrNull()
            if (v == null || m.value.length > 10)
                m.value.map { UNDER_100[it - '0'] }.joinToString(" ")
            else numberWords(v)
        }
        // symbols the voice would stumble on
        t = t.replace("&", " र ").replace("/", " ").replace("\\", " ")
            .replace("_", " ").replace("#", " ").replace("*", " ")
            .replace("(", ", ").replace(")", ", ")
            .replace("[", " ").replace("]", " ")
            .replace("“", " ").replace("”", " ").replace("\"", " ")
            .replace("‘", " ").replace("’", " ")
            .replace("–", ", ").replace("—", ", ").replace("…", "।")
        t = t.replace(Regex("\\s+"), " ").trim()
        t = t.replace(Regex("(,\\s*)+"), ", ").replace(Regex("^,\\s*"), "")
        return t
    }

    /**
     * Split cleaned text into speakable sentences (दण्ड ।, ., ?, !, newline).
     * Very long sentences are chunked at commas/spaces so synthesis of the
     * first chunk starts quickly and pause/stop stays responsive.
     */
    fun sentences(title: String, paragraphs: List<String>, maxChars: Int = 220): List<String> {
        val out = mutableListOf<String>()
        val all = (listOf(title) + paragraphs).map { clean(it) }.filter { it.isNotBlank() }
        for (para in all) {
            val parts = para.split(Regex("(?<=[।॥.!?])\\s+|\\n+"))
                .map { it.trim() }.filter { it.length > 1 }
            for (part in parts) {
                if (part.length <= maxChars) out += part
                else out += chunk(part, maxChars)
            }
        }
        return out
    }

    private fun chunk(s: String, maxChars: Int): List<String> {
        val out = mutableListOf<String>()
        var rest = s.trim()
        while (rest.length > maxChars) {
            val window = rest.substring(0, maxChars)
            var cut = window.lastIndexOf(", ")
            if (cut < maxChars / 2) cut = window.lastIndexOf(' ')
            if (cut <= 0) cut = maxChars
            out += rest.substring(0, cut).trim().trimEnd(',')
            rest = rest.substring(cut).trim().trimStart(',')
        }
        if (rest.length > 1) out += rest
        return out
    }
}
