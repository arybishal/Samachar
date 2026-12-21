package com.arybishal.samachar.data

/**
 * Emergency + embassy numbers, verified 2026-12-22 from official sources:
 * Nepal numbers via Ncell emergency-services page (corroborated by Nepal
 * Police / National Women Commission references); embassy/consulate numbers
 * from each mission's official contact page (ae/dxb/qa/sa/jed/my
 * .nepalembassy.gov.np / .nepalconsulate.gov.np). Do not edit from memory —
 * re-verify against the mission page first.
 */
object EmergencyData {
    data class Entry(val name: String, val note: String, val number: String)

    val GROUPS: List<Pair<String, List<Entry>>> = listOf(
        "नेपाल — आपत्कालीन" to listOf(
            Entry("प्रहरी", "Nepal Police", "100"),
            Entry("दमकल", "Fire brigade", "101"),
            Entry("एम्बुलेन्स", "Ambulance", "102"),
            Entry("ट्राफिक प्रहरी", "Traffic police", "103"),
            Entry("हराएको बालबालिका", "Missing child", "104"),
            Entry("बाल हेल्पलाइन", "Child helpline", "1098"),
            Entry("सशस्त्र प्रहरी", "Armed Police Force", "1114"),
            Entry("पर्यटक प्रहरी", "Tourist police", "1144"),
            Entry("महिला हेल्पलाइन", "राष्ट्रिय महिला आयोग", "1145"),
            Entry("विपद् (NEOC)", "राष्ट्रिय आपत्कालीन सञ्चालन केन्द्र", "1149"),
        ),
        "UAE — नेपाली दूतावास / महावाणिज्यदूतावास" to listOf(
            Entry("दूतावास, अबुधाबी", "Embassy of Nepal, Abu Dhabi", "+971 2 634 4767"),
            Entry("दूतावास, अबुधाबी (२)", "Embassy of Nepal, Abu Dhabi", "+971 2 634 4385"),
            Entry("महावाणिज्यदूतावास, दुबई", "Consulate General, Dubai — कार्यालय", "+971 4 269 9171"),
            Entry("दुबई — श्रम (WhatsApp मात्र)", "Labour — WhatsApp only", "+971 50 361 2305"),
            Entry("दुबई — राहदानी/सामान्य (WhatsApp)", "Passport / general — WhatsApp only", "+971 50 394 9304"),
        ),
        "कतार — नेपाली दूतावास, दोहा" to listOf(
            Entry("दूतावास, दोहा", "Embassy of Nepal, Doha", "+974 44675681"),
            Entry("दूतावास, दोहा (२)", "Embassy of Nepal, Doha", "+974 44675683"),
            Entry("दूतावास, दोहा (३)", "Embassy of Nepal, Doha", "+974 44171962"),
        ),
        "साउदी अरब — दूतावास / महावाणिज्यदूतावास" to listOf(
            Entry("दूतावास, रियाद", "Embassy of Nepal, Riyadh — reception", "+966 11 4611108"),
            Entry("रियाद — हटलाइन", "Hotline", "0559389600"),
            Entry("रियाद — श्रम", "Labour section", "011 288 3795"),
            Entry("महावाणिज्यदूतावास, जेद्दा", "Consulate General, Jeddah", "+966 12 6226665"),
            Entry("महावाणिज्यदूतावास, जेद्दा (२)", "Consulate General, Jeddah", "+966 12 6226683"),
        ),
        "मलेसिया — नेपाली दूतावास, क्वालालम्पुर" to listOf(
            Entry("दूतावास, क्वालालम्पुर", "Reception / मृत्यु / क्षतिपूर्ति", "+60 3 58873945"),
            Entry("क्वालालम्पुर — जेल/श्रम", "Jail / labour", "+60 3 58877846"),
            Entry("क्वालालम्पुर — राहदानी", "Passport", "+60 3 23881935"),
            Entry("क्वालालम्पुर — हटलाइन मोबाइल", "Hotline mobile", "016-2472777"),
        ),
    )

    const val SOURCE_NOTE =
        "नम्बरहरू आधिकारिक स्रोतबाट २२ डिसेम्बर २०२६ मा जाँचिएका हुन् (नेपाल: Ncell emergency page; " +
        "दूतावास: सम्बन्धित नियोगकै आधिकारिक contact page)। नम्बर परिवर्तन हुन सक्छ — गम्भीर अवस्थामा " +
        "नियोगको website बाट पनि पुष्टि गर्नुहोस्।"
}
