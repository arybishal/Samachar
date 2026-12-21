package com.arybishal.samachar.data

/**
 * Preeti (legacy Nepali font) -> Unicode Devanagari converter.
 * Standard FOSS Nepal / nep-ttf2utf lineage mapping (s=क, g=न, g]kfn=नेपाल),
 * with visual-order reordering: short-i (l) moves after its cluster,
 * reph ({) moves before its cluster. Pure Kotlin, unit-tested.
 */
object Preeti {
    private const val I_PLACEHOLDER = "\uE001"   // ि
    private const val REPH_PLACEHOLDER = "\uE002" // र्
    private const val II_PLACEHOLDER = "\uE003"   // ई (O{)

    // Preeti glyph classes for cluster matching
    private const val HALF = """(?:[SVURHGAEDNJZ:I¡‰¤ˆ~£0])"""
    private const val FINAL =
        """(?:If|km|em|qm|Qm|if|0f|å|›|Å|Ì|Ë|Í|Î|‹|§|Ý|¶|•|°|´|[svu3r5h6789tybwgkaedojz;xq1>BQ24ß¢?¿Ø¥cOpCP`ª])"""
    private const val CLUSTER = """(?:$HALF*$FINAL[|«»]?)"""
    private const val MATRA = """(?:f\]|f\}|[fL'"\[\]}])"""

    private val MULTI = listOf(
        "8Þ" to "ड़", "9Þ" to "ढ़",
        // consonant glyphs ending in f must win over f]/f} (ो/ौ):
        // If]q = क्षेत्र, not क्ष्ोत्र
        "If" to "क्ष", "if" to "ष", "0f" to "ण",
        "f]" to "ो", "f}" to "ौ",
        "km" to "फ", "em" to "झ", "pm" to "ऊ",
        "qm" to "क्र", "Qm" to "क्त",
        "å" to "द्व", "›" to "द्र", "Å" to "हृ", "Ì" to "न्न",
        "Ë" to "ङ्ग", "Í" to "ङ्क", "Î" to "ङ्ख", "‹" to "ङ्घ",
        "§" to "ट्ट", "Ý" to "ट्ठ", "¶" to "ठ्ठ", "•" to "ड्ड",
        "°" to "ड्ढ", "´" to "झ",
    )

    private val SINGLE: Map<Char, String> = mapOf(
        // full consonants
        's' to "क", 'v' to "ख", 'u' to "ग", '3' to "घ", 'ª' to "ङ",
        'r' to "च", '5' to "छ", 'h' to "ज", '`' to "ञ",
        '6' to "ट", '7' to "ठ", '8' to "ड", '9' to "ढ",
        't' to "त", 'y' to "थ", 'b' to "द", 'w' to "ध", 'g' to "न",
        'k' to "प", 'a' to "ब", 'e' to "भ", 'd' to "म",
        'o' to "य", '/' to "र", 'n' to "ल", 'j' to "व",
        'z' to "श", ';' to "स", 'x' to "ह",
        'q' to "त्र", '1' to "ज्ञ", '>' to "श्र", 'B' to "द्य",
        'Q' to "त्त", '2' to "द्द", '4' to "द्ध", 'ß' to "द्म", '¢' to "द्घ",
        '?' to "रु", '¿' to "रू", 'Ø' to "्य", '¥' to "र्‍",
        // half consonants (consonant + halant)
        'S' to "क्", 'V' to "ख्", 'U' to "ग्", '£' to "घ्",
        'R' to "च्", 'H' to "ज्", '~' to "ञ्",
        'T' to "त्", 'Y' to "थ्", 'W' to "ध्", 'G' to "न्",
        'K' to "प्", 'ˆ' to "फ्", 'A' to "ब्", 'E' to "भ्", 'D' to "म्",
        'N' to "ल्", 'J' to "व्", 'Z' to "श्", 'i' to "ष्", ':' to "स्",
        'X' to "ह्", 'I' to "क्ष्", '¡' to "ज्ञ्", '0' to "ण्",
        '‰' to "झ्", '¤' to "झ्",
        // independent vowels
        'c' to "अ", 'O' to "इ", 'p' to "उ", 'C' to "ऋ", 'P' to "ए", 'ç' to "ॐ",
        // matras / signs
        'f' to "ा", 'L' to "ी", '\'' to "ु", '"' to "ू", '[' to "ृ",
        ']' to "े", '}' to "ै", '+' to "ं", 'F' to "ँ", 'M' to "ः",
        '\\' to "्", '‘' to "ॅ", '˜' to "ऽ",
        '|' to "्र", '«' to "्र", '»' to "्र",
        // digits (shift row)
        ')' to "०", '!' to "१", '@' to "२", '#' to "३", '$' to "४",
        '%' to "५", '^' to "६", '&' to "७", '*' to "८", '(' to "९",
        // punctuation
        '.' to "।", '=' to ".", '<' to "?", '-' to "(", '_' to ")",
        ',' to ",", '÷' to "/", '±' to "+", 'Ö' to "=",
        'Ù' to ";", 'Û' to "!", 'æ' to "“", 'Æ' to "”", '…' to "‘",
    )

    fun toUnicode(input: String): String {
        if (input.isBlank()) return input
        var s = input
        // O{ = ई (not reph)
        s = s.replace("O{", II_PLACEHOLDER)
        // short-i: l + cluster -> cluster + ि
        s = Regex("l($CLUSTER)").replace(s) { m -> m.groupValues[1] + I_PLACEHOLDER }
        // reph: cluster (+matra) + { -> र् + cluster (+matra)
        s = Regex("($CLUSTER$MATRA?)\\{").replace(s) { m -> REPH_PLACEHOLDER + m.groupValues[1] }
        // multi-char glyphs
        for ((from, to) in MULTI) s = s.replace(from, to)
        // single chars
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(SINGLE[ch] ?: ch.toString())
        s = sb.toString()
        // placeholders
        s = s.replace(I_PLACEHOLDER, "ि")
            .replace(REPH_PLACEHOLDER, "र्")
            .replace(II_PLACEHOLDER, "ई")
        // vowel composition + anusvara placement
        s = s.replace("अा", "आ")
            .replace("आंै", "औं").replace("आंे", "ओं")
            .replace("आै", "औ").replace("आे", "ओ")
            .replace("एे", "ऐ")
            .replace("ंौ", "ौं").replace("ंो", "ों")
        return s
    }
}
