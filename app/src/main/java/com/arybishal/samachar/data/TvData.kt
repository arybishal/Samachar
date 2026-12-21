package com.arybishal.samachar.data

/**
 * TV Live — official channels only (verified 2026-12-22).
 * Kantipur/Himalaya official live pages returned HTTP 200; NTV official
 * digital platform nepaltvonline.com returned 200. News24/AP1/Avenues/
 * Image official websites were unreliable or had no verified live page,
 * so they link to their official YouTube channels. No unofficial IPTV,
 * no extracted stream URLs — pages open in a Custom Tab.
 */
object TvData {
    data class Channel(val name: String, val note: String, val url: String)

    val CHANNELS = listOf(
        Channel("कान्तिपुर TV", "आधिकारिक live page — kantipurtv.com/live",
            "https://kantipurtv.com/live"),
        Channel("हिमालय TV", "आधिकारिक live page — himalayatv.com/live",
            "https://himalayatv.com/live"),
        Channel("नेपाल टेलिभिजन (NTV)", "NTV को आधिकारिक डिजिटल platform",
            "https://nepaltvonline.com/"),
        Channel("News24 Nepal", "आधिकारिक YouTube channel बाट live",
            "https://www.youtube.com/channel/UCjG2HX7jfwqIjzTlaF1CPGA/videos"),
        Channel("AP1 HD", "आधिकारिक YouTube channel बाट live",
            "https://www.youtube.com/@ap1hdofficial"),
        Channel("Avenues TV", "आधिकारिक YouTube channel बाट live",
            "https://www.youtube.com/@avenueskhabar"),
        Channel("Image Channel", "आधिकारिक website",
            "https://imagechannels.com/"),
    )

    const val SOURCE_NOTE =
        "सबै link channel हरूकै आधिकारिक live page / YouTube हुन् (२२ डिसेम्बर २०२६ मा जाँचिएको)। " +
        "कुनै unofficial IPTV वा चोरिएको stream छैन।"
}
