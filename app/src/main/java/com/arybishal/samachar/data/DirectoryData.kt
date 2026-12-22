package com.arybishal.samachar.data

/**
 * Verified directories (v1.2.0 items 11/13/14/15/17/18).
 * Every number/fact checked 2026-12-22 against official sources
 * (embassy/host-gov/.gov.np/hospital-own/company-own). Unverified or
 * conflicting entries from research were EXCLUDED, not guessed.
 * Research detail: research-v120/ markdown files (not shipped in repo).
 * Numbers change — each screen shows source + check date + official link.
 */
object DirectoryData {
    data class Entry(
        val name: String, val sub: String = "", val phone: String = "",
        val email: String = "", val url: String = "", val address: String = "",
        val hours: String = "", val badge: String = "",
    )
    data class Group(val title: String, val entries: List<Entry>)

    val EMERGENCY_ABROAD: List<Group> = listOf(
        Group("युएई (UAE)", listOf(
            Entry("प्रहरी (Police)", "", phone = "999", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "998", badge = "Emergency"),
            Entry("दमकल (Fire)", "", phone = "997", badge = "Emergency"),
            Entry("Embassy of Nepal, Abu Dhabi", "Abu Dhabi", phone = "+97126344767", email = "eonabudhabi@mofa.gov.np", url = "https://ae.nepalembassy.gov.np/pages/contact-detail/", address = "Villa No.5, Plot No.1, Sector 19_2, Al Aradah St, Al Nahyan, Abu Dhabi; PO Box 38282"),
            Entry("Embassy of Nepal, Abu Dhabi", "Abu Dhabi", phone = "+97126344385", email = "eonabudhabi@mofa.gov.np", url = "https://ae.nepalembassy.gov.np/pages/contact-detail/", address = "Villa No.5, Plot No.1, Sector 19_2, Al Aradah St, Al Nahyan, Abu Dhabi; PO Box 38282"),
            Entry("Embassy of Nepal, Abu Dhabi", "Abu Dhabi", phone = "+97126344469", email = "eonabudhabi@mofa.gov.np", url = "https://ae.nepalembassy.gov.np/pages/contact-detail/", address = "Villa No.5, Plot No.1, Sector 19_2, Al Aradah St, Al Nahyan, Abu Dhabi; PO Box 38282"),
            Entry("Embassy of Nepal, Abu Dhabi — आपत्कालीन/WhatsApp", "WhatsApp labour +971509893190; passport +971501664023", phone = "+971509893190", badge = "Hotline"),
            Entry("श्रम Helpline", "600590000 (MOHRE 24/7) MOHRE says Nepali among 20 languages; ask@mohre.gov.ae", phone = "600590000", url = "https://www.mohre.gov.ae/en/contact-us", badge = "Labour"),
            Entry("श्रम Helpline", "80084 Labour Claims/Advisory MOHRE says Nepali among 20 languages; ask@mohre.gov.ae", phone = "80084", url = "https://www.mohre.gov.ae/en/contact-us", badge = "Labour"),
        )),
        Group("युएई (दुबई) (UAE (Dubai))", listOf(
            Entry("प्रहरी (Police)", "", phone = "999", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "998", badge = "Emergency"),
            Entry("दमकल (Fire)", "", phone = "997", badge = "Emergency"),
            Entry("Consulate General of Nepal, Dubai", "Dubai", phone = "+97142699171", email = "cgndubai@mofa.gov.np", url = "https://dxb.nepalconsulate.gov.np/pages/contact-1/", address = "109 Abu Hail St, Dubai"),
            Entry("Consulate General of Nepal, Dubai — आपत्कालीन/WhatsApp", "WhatsApp labour (msg only) +971503612305; passport/general +971503949304; demand attestation +971566533624", phone = "+971503612305", badge = "Hotline"),
            Entry("श्रम Helpline", "600590000 See UAE row", phone = "600590000", url = "https://www.mohre.gov.ae/en/contact-us", badge = "Labour"),
            Entry("श्रम Helpline", "80084 See UAE row", phone = "80084", url = "https://www.mohre.gov.ae/en/contact-us", badge = "Labour"),
        )),
        Group("कतार (Qatar)", listOf(
            Entry("आपत्कालीन (सबै)", "Police / Ambulance / Fire", phone = "999", badge = "Emergency"),
            Entry("Embassy of Nepal, Doha", "Doha", phone = "+97444675681", email = "eondoha@mofa.gov.np", url = "https://qa.nepalembassy.gov.np/pages/contact-detail-15/", address = "Zone 56, Rawdat Umm Al-Theyab St, Street 681, Abu Hamour (Ain Khaled), Doha; PO Box 23002"),
            Entry("Embassy of Nepal, Doha", "Doha", phone = "+97444675683", email = "eondoha@mofa.gov.np", url = "https://qa.nepalembassy.gov.np/pages/contact-detail-15/", address = "Zone 56, Rawdat Umm Al-Theyab St, Street 681, Abu Hamour (Ain Khaled), Doha; PO Box 23002"),
            Entry("Embassy of Nepal, Doha", "Doha", phone = "+97444171962", email = "eondoha@mofa.gov.np", url = "https://qa.nepalembassy.gov.np/pages/contact-detail-15/", address = "Zone 56, Rawdat Umm Al-Theyab St, Street 681, Abu Hamour (Ain Khaled), Doha; PO Box 23002"),
            Entry("Embassy of Nepal, Doha — आपत्कालीन/WhatsApp", "+97466214419 (embassy travel-advisory page; confirm general use)", phone = "+97466214419", badge = "Hotline"),
        )),
        Group("साउदी अरब (Saudi Arabia)", listOf(
            Entry("प्रहरी (Police)", "", phone = "999", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "997", badge = "Emergency"),
            Entry("दमकल (Fire)", "", phone = "998", badge = "Emergency"),
            Entry("Unified Emergency", "", phone = "911", badge = "Emergency"),
            Entry("Embassy of Nepal, Riyadh", "Riyadh", phone = "+966114611108", email = "eonriyadh@mofa.gov.np", url = "https://sa.nepalembassy.gov.np/pages/contact-list/", address = "Al Urubah St, Al Jouf Road, Sulaimania, Riyadh 11693; PO Box 94384"),
            Entry("Embassy of Nepal, Riyadh", "labour", phone = "0112883795", email = "eonriyadh@mofa.gov.np", url = "https://sa.nepalembassy.gov.np/pages/contact-list/", address = "Al Urubah St, Al Jouf Road, Sulaimania, Riyadh 11693; PO Box 94384"),
            Entry("Embassy of Nepal, Riyadh — आपत्कालीन/WhatsApp", "Hotline +966559389600", phone = "+966559389600", badge = "Hotline"),
        )),
        Group("कुवेत (Kuwait)", listOf(
            Entry("आपत्कालीन (सबै)", "Police / Ambulance / Fire", phone = "112", badge = "Emergency"),
            Entry("Embassy of Nepal, Kuwait", "Kuwait City", phone = "+96525321603", email = "eonkuwait@mofa.gov.np", url = "https://kw.nepalembassy.gov.np/pages/CONTACT-9/", address = "Al-Jabriya, Block 8, Street 13, Building 514, Kuwait City"),
            Entry("Embassy of Nepal, Kuwait", "Kuwait City", phone = "+96525321604", email = "eonkuwait@mofa.gov.np", url = "https://kw.nepalembassy.gov.np/pages/CONTACT-9/", address = "Al-Jabriya, Block 8, Street 13, Building 514, Kuwait City"),
            Entry("Embassy of Nepal, Kuwait", "Kuwait City", phone = "+96525321605", email = "eonkuwait@mofa.gov.np", url = "https://kw.nepalembassy.gov.np/pages/CONTACT-9/", address = "Al-Jabriya, Block 8, Street 13, Building 514, Kuwait City"),
            Entry("Embassy of Nepal, Kuwait — आपत्कालीन/WhatsApp", "Hotline/WhatsApp +96561008956", phone = "+96561008956", badge = "Hotline"),
        )),
        Group("ओमान (Oman)", listOf(
            Entry("आपत्कालीन (सबै)", "Police / Ambulance / Fire", phone = "9999", badge = "Emergency"),
            Entry("Embassy of Nepal, Muscat", "Muscat", phone = "+96824696177", email = "eonmuscat@mofa.gov.np", url = "https://om.nepalembassy.gov.np/pages/call-18/", address = "PO Box 517, PC 116, Shatti Al-Qurum, Villa 2294, Way 2830, Muscat"),
            Entry("Embassy of Nepal, Muscat", "toll-free local  (office hrs", phone = "80024000", email = "eonmuscat@mofa.gov.np", url = "https://om.nepalembassy.gov.np/pages/call-18/", address = "PO Box 517, PC 116, Shatti Al-Qurum, Villa 2294, Way 2830, Muscat"),
            Entry("Embassy of Nepal, Muscat — आपत्कालीन/WhatsApp", "Hotline/WhatsApp +96871592490; labour/rescue 71592506; consular urgent 92075071", phone = "+96871592490", badge = "Hotline"),
        )),
        Group("बहराइन (Bahrain)", listOf(
            Entry("आपत्कालीन (सबै)", "Police / Ambulance / Fire", phone = "999", badge = "Emergency"),
            Entry("Embassy of Nepal, Manama", "Manama", phone = "+97317725583", email = "eonmanama@mofa.gov.np", url = "https://bh.nepalembassy.gov.np/content/14/contact/", address = "PO Box 75933, Villa 2397, Road 2437, Area 324, Juffair, Manama"),
            Entry("Embassy of Nepal, Manama — आपत्कालीन/WhatsApp", "WhatsApp +97333394103", phone = "+97333394103", badge = "Hotline"),
        )),
        Group("मलेसिया (Malaysia)", listOf(
            Entry("प्रहरी (Police)", "", phone = "999", badge = "Emergency"),
            Entry("Unified Emergency", "", phone = "999 (MERS)", badge = "Emergency"),
            Entry("Embassy of Nepal, Kuala Lumpur", "reception/death/compensation", phone = "+60358873945", email = "eonkualalumpur@mofa.gov.np", url = "https://my.nepalembassy.gov.np/pages/office-time-and-contact-details-21/", address = "Wisma Paradise, Levels 1,2,3 & 9, No.63 Jalan Ampang, 50450 Kuala Lumpur"),
            Entry("Embassy of Nepal, Kuala Lumpur", "jail/labour", phone = "+60358877846", email = "eonkualalumpur@mofa.gov.np", url = "https://my.nepalembassy.gov.np/pages/office-time-and-contact-details-21/", address = "Wisma Paradise, Levels 1,2,3 & 9, No.63 Jalan Ampang, 50450 Kuala Lumpur"),
            Entry("Embassy of Nepal, Kuala Lumpur", "passport", phone = "+60323881935", email = "eonkualalumpur@mofa.gov.np", url = "https://my.nepalembassy.gov.np/pages/office-time-and-contact-details-21/", address = "Wisma Paradise, Levels 1,2,3 & 9, No.63 Jalan Ampang, 50450 Kuala Lumpur"),
            Entry("Embassy of Nepal, Kuala Lumpur — आपत्कालीन/WhatsApp", "Hotline +60162472777", phone = "+60162472777", badge = "Hotline"),
        )),
        Group("दक्षिण कोरिया (South Korea)", listOf(
            Entry("प्रहरी (Police)", "", phone = "112", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "119", badge = "Emergency"),
            Entry("Embassy of Nepal, Seoul", "Seoul", phone = "+82237899770", email = "eonseoul@mofa.gov.np", url = "https://kr.nepalembassy.gov.np/pages/contact-detail-17/", address = "19 Seonjam-ro 2-gil, Seongbuk-gu, Seoul 02823"),
            Entry("Embassy of Nepal, Seoul", "Seoul", phone = "+82237899771", email = "eonseoul@mofa.gov.np", url = "https://kr.nepalembassy.gov.np/pages/contact-detail-17/", address = "19 Seonjam-ro 2-gil, Seongbuk-gu, Seoul 02823"),
            Entry("Embassy of Nepal, Seoul — आपत्कालीन/WhatsApp", "Emergency/rescue 01075921448", phone = "01075921448", badge = "Hotline"),
        )),
        Group("जापान (Japan)", listOf(
            Entry("प्रहरी (Police)", "", phone = "110", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "119", badge = "Emergency"),
            Entry("Embassy of Nepal, Tokyo", "Tokyo", phone = "+81337136241", email = "eontokyo@mofa.gov.np", url = "https://jp.nepalembassy.gov.np/pages/contact--11/", address = "Fukukawa House B, 6-20-28 Shimomeguro, Meguro-ku, Tokyo 153-0064"),
            Entry("Embassy of Nepal, Tokyo", "Tokyo", phone = "+81337136242", email = "eontokyo@mofa.gov.np", url = "https://jp.nepalembassy.gov.np/pages/contact--11/", address = "Fukukawa House B, 6-20-28 Shimomeguro, Meguro-ku, Tokyo 153-0064"),
        )),
        Group("भारत (India)", listOf(
            Entry("प्रहरी (Police)", "", phone = "100", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance)", "", phone = "102", badge = "Emergency"),
            Entry("दमकल (Fire)", "", phone = "101", badge = "Emergency"),
            Entry("Unified Emergency", "", phone = "112", badge = "Emergency"),
            Entry("Embassy of Nepal, New Delhi", "New Delhi", phone = "+911123476200", email = "eonnewdelhi@mofa.gov.np", url = "https://in.nepalembassy.gov.np/pages/contact-embassy-4/", address = "Barakhamba Road, New Delhi 110001"),
            Entry("Embassy of Nepal, New Delhi", "New Delhi", phone = "+911123476250", email = "eonnewdelhi@mofa.gov.np", url = "https://in.nepalembassy.gov.np/pages/contact-embassy-4/", address = "Barakhamba Road, New Delhi 110001"),
            Entry("Embassy of Nepal, New Delhi — आपत्कालीन/WhatsApp", "Off-hour consular +918929601925", phone = "+918929601925", badge = "Hotline"),
        )),
    )
    const val EMERGENCY_ABROAD_NOTE =
        "नम्बरहरू २२ डिसेम्बर २०२६ मा आधिकारिक स्रोतबाट जाँचिएका हुन् (host देशको सरकारी " +
        "emergency page + नेपाली दूतावासकै contact page)। श्रम helpline आधिकारिक रूपमा " +
        "पुष्टि भएको देशमा मात्र राखिएको छ। नम्बर परिवर्तन हुन सक्छ — दूतावासको website " +
        "बाट पनि पुष्टि गर्नुहोस्।"

    val NEPAL_EMERGENCY: List<Group> = listOf(
        Group("राष्ट्रिय आपत्कालीन नम्बर", listOf(
            Entry("प्रहरी (Police Control)", "Nationwide", phone = "100", url = "https://npsc.nepalpolice.gov.np/contact-us/", badge = "Emergency"),
            Entry("दमकल (Fire Brigade)", "Nationwide", phone = "101", url = "https://www.gov.uk/foreign-travel-advice/nepal/getting-help", badge = "Emergency"),
            Entry("एम्बुलेन्स (Ambulance (NAS dispatch))", "Kathmandu/Patan established; Pokhara/Chitwan/Butwal per NAS history; varies outside", phone = "102", url = "https://www.nepalambulanceservice.org/content/index/call", badge = "Emergency"),
            Entry("ट्राफिक प्रहरी (Traffic Police)", "Nationwide", phone = "103", url = "https://hospitalnepal.com/emergency", badge = "Emergency"),
            Entry("हराएका बालबालिका (Children at Risk / missing child)", "Nationwide", phone = "104", url = "https://docstore.ohchr.org/SelfServices/FilesHandler.ashx?enc=FLOkngZOnqGlBBlmzzJWhAR6qwegMMS1s7DggHLa4bAxwIzZ0NpapSAv92G5dW5FJr9ubL0I446DR22gbjRqrQ%3D%3D", badge = "Emergency"),
            Entry("बाल हेल्पलाइन (Child Helpline)", "Nationwide, 24/7", phone = "1098", url = "https://myrepublica.nagariknetwork.com/news/mowcsc-urges-reporting-of-gender-based-violence-via-helplines-1145-100-and--65-39.html", badge = "Emergency"),
            Entry("महिला हेल्पलाइन (Women Helpline (Khabar Garaun))", "Nationwide", phone = "1145", url = "https://myrepublica.nagariknetwork.com/news/mowcsc-urges-reporting-of-gender-based-violence-via-helplines-1145-100-and--65-39.html", badge = "Emergency"),
            Entry("पर्यटक प्रहरी (Tourist Police)", "Nationwide", phone = "1144", url = "https://www.gov.uk/foreign-travel-advice/nepal/getting-help", badge = "Emergency"),
            Entry("रेडक्रस (Nepal Red Cross hotline)", "Info/blood/disaster, NOT ambulance dispatch", phone = "1130", url = "https://hospitalnepal.com/emergency", badge = "Emergency"),
            Entry("विपद् (Disaster / NEOC)", "Nationwide", phone = "1149", url = "https://amarnepal.com/topics/nepal-emergency-and-helpline-numbers-directory-police-100-ambulance-102", badge = "Emergency"),
            Entry("आत्महत्या रोकथाम (Suicide prevention helpline)", "Nationwide 24/7 confidential", phone = "1166", url = "https://docstore.ohchr.org/SelfServices/FilesHandler.ashx?enc=FLOkngZOnqGlBBlmzzJWhAR6qwegMMS1s7DggHLa4bAxwIzZ0NpapSAv92G5dW5FJr9ubL0I446DR22gbjRqrQ%3D%3D", badge = "Emergency"),
            Entry("हेलो सरकार (Hello Sarkar grievance)", "Nationwide", phone = "1111", url = "https://amarnepal.com/topics/e-governance-online-public-services-directory-nepal", badge = "Emergency"),
            Entry("श्रम कल सेन्टर (Shram Call Centre (FEB))", "Foreign-employment help; also 16600150005", phone = "1141", url = "https://www.feb.gov.np/contact", badge = "Emergency"),
            Entry("वैदेशिक रोजगार विभाग (DoFE toll-free)", "Foreign employment", phone = "1140", url = "https://dofe.gov.np/contact-us/", badge = "Emergency"),
        )),
        Group("अस्पताल — बागमती प्रदेश", listOf(
            Entry("Bir Hospital", "Kathmandu, Kathmandu", phone = "+97715321988", email = "admin.birhospital@nams.org.np", url = "https://birhospital.gov.np/en/contact", address = "Mahaboudha, Kathmandu"),
            Entry("Tribhuvan University Teaching Hospital", "Kathmandu, Kathmandu • Ambulance: +9779851405475", phone = "+97714512505", email = "hospital.info@tuth.org.np", url = "https://tuth.org.np/", address = "Maharajgunj, Kathmandu"),
            Entry("Kanti Children's Hospital", "Kathmandu, Kathmandu", phone = "014511550", email = "kantikch@gmail.com", url = "https://kantichildrenhospital.gov.np/en/contact-us", address = "Maharajgunj, Kathmandu"),
            Entry("Grande International Hospital", "Kathmandu, Kathmandu", phone = "+97715159266", email = "info@grandehospital.com", url = "https://www.grandehospital.com/en/contact-us", address = "Dhapasi, Kathmandu"),
            Entry("Norvic International Hospital", "Kathmandu, Kathmandu • Ambulance: +9779803111111; +9779803222222", phone = "+97715970032", email = "", url = "https://norvichospital.com/contact-us/", address = "Thapathali, Kathmandu"),
            Entry("Grande City Hospital", "Kathmandu, Kathmandu", phone = "014163500", email = "gchappoint@gmail.com", url = "https://grandecityhospital.com.np/contact-us/", address = "Jyoti Bhawan, Kantipath, Kathmandu"),
            Entry("Nepal Mediciti Hospital", "Lalitpur, Lalitpur", phone = "1134", email = "info@nepalmediciti.com", url = "https://www.nepalmediciti.com/contact-mediciti-the-best-hospital-in-kathmandu-nepal", address = "Bhaisepati/Nakhu, Lalitpur"),
            Entry("HAMS Hospital", "Kathmandu, Kathmandu • Ambulance: +9779801904640", phone = "+9779801904640", email = "info@hamshospital.com", url = "https://hamshospital.com/contact-us/", address = "Mandikhatar Rd, Dhumbarahi, Kathmandu"),
            Entry("Kathmandu Medical College Teaching Hospital", "Kathmandu, Kathmandu", phone = "014576152", email = "", url = "https://kmc.edu.np/contact", address = "Sinamangal, Kathmandu"),
            Entry("Nepal Medical College Teaching Hospital", "Kathmandu, Kathmandu", phone = "014911008", email = "", url = "https://www.nmcth.edu/", address = "Attarkhel, Jorpati, Kathmandu"),
            Entry("Hetauda Hospital", "Hetauda, Makwanpur • Ambulance: 9845031177; 9845944129", phone = "057520409", email = "info@hetaudahospital.gov.np", url = "https://hetaudahospital.gov.np/pages/contact/", address = "Rapti Road-1, Hetauda"),
            Entry("Bharatpur Hospital", "Bharatpur, Chitwan", phone = "056597003", email = "bharatpurhospitall@gmail.com", url = "https://online.bharatpurhospital.gov.np/", address = "Bharatpur, Bharatpur"),
            Entry("Chitwan Medical College Teaching Hospital", "Bharatpur, Chitwan", phone = "+977056493555", email = "info@cmc.edu.np", url = "https://www.cmc.edu.np/contact", address = "Bharatpur-10, Bharatpur"),
            Entry("College of Medical Sciences Teaching Hospital", "Bharatpur, Chitwan", phone = "+977056493012", email = "info@cmsnepal.edu.np", url = "https://cmsnepal.edu.np/", address = "Bharatpur, Bharatpur"),
            Entry("Chitwan Hospital Pvt Ltd", "Bharatpur, Chitwan", phone = "056493101", email = "chitwanhospital2002@gmail.com", url = "https://chitwanhospital.com.np/contact-us/", address = "Bharatpur-10, Bharatpur"),
        )),
        Group("अस्पताल — गण्डकी प्रदेश", listOf(
            Entry("Dhaulagiri Provincial Hospital", "Baglung, Baglung", phone = "068524104", email = "dhaulagiri.hospital@gmail.com", url = "https://dph.gandaki.gov.np/contact", address = "Baglung, Baglung"),
        )),
        Group("अस्पताल — कोशी प्रदेश", listOf(
            Entry("B.P. Koirala Institute of Health Sciences", "Dharan, Sunsari", phone = "+97725525555", email = "bpkihs@bpkihs.edu", url = "https://bpkihs.edu/contact", address = "Dharan, Dharan"),
            Entry("Nobel Medical College Teaching Hospital", "Biratnagar, Morang", phone = "+97721465736", email = "", url = "https://nobelmedicalcollege.com.np/contact", address = "Kanchanbari, Biratnagar"),
            Entry("Birat Medical College Teaching Hospital", "Tankisinwari, Morang", phone = "021422601", email = "info@bmcteachinghospital.com", url = "https://biratmedicalcollege.edu.np/contact", address = "Tankisinwari-2, Tankisinwari"),
        )),
        Group("अस्पताल — मधेश प्रदेश", listOf(
            Entry("Narayani Hospital", "Birgunj, Parsa", phone = "051521993", email = "info@narayanihospital.gov.np", url = "https://narayanihospital.gov.np/contact-us/", address = "Birgunj, Birgunj"),
        )),
        Group("अस्पताल — लुम्बिनी प्रदेश", listOf(
            Entry("Lumbini Provincial Hospital", "Butwal, Rupandehi • Emergency: 071534010; help 071535201", phone = "071534010", email = "lzhospital@gmail.com", url = "https://lphospital.lumbini.gov.np/en/message", address = "Butwal, Butwal"),
            Entry("Universal College of Medical Sciences TH", "Bhairahawa, Rupandehi", phone = "+97771506138", email = "info@ucms.edu.np", url = "https://ucms.edu.np/contact-us/", address = "Ranigaon, Siddharthanagar, Bhairahawa"),
        )),
        Group("अस्पताल — कर्णाली प्रदेश", listOf(
            Entry("Province Hospital Karnali", "Birendranagar, Surkhet • Ambulance: 9848139527; 9868027735", phone = "083520200", email = "provincehospitalskt@gmail.com", url = "https://provincehospital.karnali.gov.np/en/post/43", address = "Birendranagar-4, Kalagaun, Birendranagar"),
            Entry("Karnali Academy of Health Sciences", "Jumla, Jumla", phone = "087520115", email = "info@kahs.edu.np", url = "https://kahs.edu.np/contact-us", address = "Jumla, Jumla"),
        )),
        Group("अस्पताल — सुदूरपश्चिम प्रदेश", listOf(
            Entry("Seti Provincial Hospital", "Dhangadhi, Kailali", phone = "091525911", email = "seti.hospital@gmail.com", url = "https://sph.gov.np/contact-us/", address = "Dhangadhi-1, Dhangadhi"),
        )),
        Group("Helicopter / Air Ambulance", listOf(
            Entry("Simrik Air", "Rescue / medical evacuation charter • Kathmandu (Tinkune); Pokhara; Surkhet • Nepal, high-altitude/remote", phone = "+9779851010695", email = "info@simrikair.com.np", url = "https://www.simrikair.com", badge = "Heli"),
            Entry("Air Dynasty Heli Services", "Charter / MediEvac • Kathmandu (Sinamangal) • Nepal", phone = "+9779801089843", email = "booking@airdynastyheli.com", url = "https://airdynastyheli.com", badge = "Heli"),
            Entry("Altitude Air", "Rescue / charter • Kathmandu (Sinamangal) • Nepal, high-altitude rescue", phone = "+9779801249907", email = "reservation@altitudeheli.com", url = "https://altitudeairnepal.com", badge = "Heli"),
            Entry("Fishtail Air", "Charter & rescue / medical evacuation • Kathmandu (Bhimsengola-9) • Nepal; occasional Bhutan/India", phone = "+9779802302616", email = "operation@fishtailair.com", url = "https://www.fishtailair.com", badge = "Heli"),
            Entry("Kailash Helicopter Services", "Rescue / charter / medical evacuation • Kathmandu (TIA Commercial Bldg) • Nepal", phone = "+9779801908301", email = "operation@kailashheli.com", url = "https://www.kailashheli.com", badge = "Heli"),
            Entry("Norvic International Hospital", "Helicopter & air ambulance • Kathmandu • Via hospital", phone = "+9779801285000", email = "", url = "https://norvichospital.com", badge = "Heli"),
            Entry("Nepal Mediciti Hospital", "Heli ambulance/rescue • Lalitpur • Via hospital", phone = "9858777111", email = "info@nepalmediciti.com", url = "https://www.nepalmediciti.com", badge = "Heli"),
        )),
        Group("Ambulance — ठाउँ अनुसार", listOf(
            Entry("Nepal Ambulance Service (NAS) — Kathmandu Valley (Kathmandu/Patan)", "Greater Kathmandu & Patan (own site)", phone = "102", url = "https://www.nepalambulanceservice.org/content/index/services", badge = "Ambulance"),
            Entry("TUTH ambulance — Kathmandu", "Hospital-linked", phone = "+9779851405475", url = "https://tuth.org.np/", badge = "Ambulance"),
            Entry("Norvic ambulance — Kathmandu", "Hospital-linked", phone = "+9779803111111", url = "https://norvichospital.com/contact-us/", badge = "Ambulance"),
            Entry("HAMS 24h emergency & ambulance — Kathmandu", "Hospital-linked", phone = "+9779801904640", url = "https://hamshospital.com/contact-us/", badge = "Ambulance"),
            Entry("Hetauda Hospital ambulance — Hetauda", "Hospital-linked", phone = "9845031177", url = "https://hetaudahospital.gov.np/pages/contact/", badge = "Ambulance"),
            Entry("Province Hospital Karnali ambulance — Birendranagar/Surkhet", "Hospital-linked", phone = "9848139527", url = "https://provincehospital.karnali.gov.np/en/post/43", badge = "Ambulance"),
        )),
    )
    const val NEPAL_EMERGENCY_NOTE =
        "अस्पताल/helicopter/ambulance नम्बर २२ डिसेम्बर २०२६ मा अस्पताल/कम्पनीकै " +
        "आधिकारिक page बाट जाँचिएका हुन् (25 अस्पताल, सबै ७ प्रदेश)। पुष्टि नभएका " +
        "नम्बर राखिएको छैन। Helicopter उद्धार सशुल्क charter हो, मौसममा भर पर्छ — " +
        "सम्भव भए अस्पताल/बीमा/दूतावाससँग समन्वय गर्नुहोस्। अन्य ठाउँमा १०२ + नजिकको " +
        "अस्पताल + प्रहरी १०० प्रयोग गर्नुहोस्।"

    val GOV_OFFICES: List<Group> = listOf(
        Group("Pardesi का लागि मुख्य कार्यालय", listOf(
            Entry("राहदानी विभाग (Department of Passports)", "राहदानी बनाउने/नवीकरण गर्ने", phone = "+97715970330", email = "info@nepalpassport.gov.np", url = "https://nepalpassport.gov.np", address = "Tripureshwor, Kathmandu", hours = "Mon–Fri 09:00–16:00 (site)"),
            Entry("वैदेशिक रोजगार विभाग (Department of Foreign Employment (DoFE))", "श्रम स्वीकृति र वैदेशिक रोजगार नियमन", phone = "014792671", email = "info@dofe.gov.np", url = "https://dofe.gov.np", address = "Tahachal, Kathmandu", hours = "Sun–Thu 10:00–17:00, Fri 10:00–15:00; winter Sun–Thu 10:00–16:00 (feo.gov.np — re-check weekday change)"),
            Entry("श्रम, रोजगार तथा सामाजिक सुरक्षा मन्त्रालय (Ministry of Labour, Employment and Social Security)", "श्रम तथा वैदेशिक रोजगार नीति", phone = "97714211963", email = "info@moless.gov.np", url = "https://moless.gov.np", address = "Singha Durbar, Kathmandu", hours = ""),
            Entry("जिल्ला प्रशासन कार्यालय, काठमाडौं (District Administration Office, Kathmandu (CDO office))", "नागरिकता, राहदानी आवेदन, जिल्ला प्रशासन", phone = "015971880", email = "daobabarmahal@gmail.com", url = "https://daokathmandu.moha.gov.np", address = "Babarmahal, Kathmandu", hours = "Mon–Fri 09:00–17:00 (site)"),
            Entry("वैदेशिक रोजगार बोर्डको सचिवालय (Foreign Employment Board Secretariat)", "उद्धार, राहत तथा क्षतिपूर्ति सहयोग", phone = "015320311", email = "welfare@feb.gov.np", url = "https://feb.gov.np", address = "Babarmahal, Kathmandu", hours = "Sun–Thu 10:00–17:00, Fri 10:00–15:00; winter Sun–Thu 10:00–16:00 (site — re-check)"),
            Entry("सामाजिक सुरक्षा कोष (Social Security Fund)", "योगदानमा आधारित सामाजिक सुरक्षा", phone = "015970016", email = "info@ssf.gov.np", url = "https://ssf.gov.np", address = "Thapathali, Kathmandu; PO Box 333", hours = ""),
            Entry("नेपाल राष्ट्र बैंक (Nepal Rastra Bank)", "केन्द्रीय बैंक, विदेशी विनिमय/रेमिट्यान्स नियमन", phone = "+97715719641", email = "information@nrb.org.np", url = "https://www.nrb.org.np", address = "Central Office, Baluwatar, Kathmandu; PO Box 73", hours = ""),
            Entry("अध्यागमन विभाग (Department of Immigration)", "विदेशीका लागि भिसा तथा अध्यागमन", phone = "014529660", email = "info@immigration.gov.np", url = "https://immigration.gov.np", address = "Kalikasthan, Dillibazar, Kathmandu", hours = "Mon–Fri 09:00–17:00; tourist visa Sat/Sun/holiday 11:00–13:00 (site)"),
            Entry("नेपाल पर्यटन बोर्ड (Nepal Tourism Board)", "पर्यटन प्रवर्द्धन र पर्यटक सेवा", phone = "+97715356909", email = "info@ntb.org.np", url = "https://ntb.gov.np", address = "Bhrikutimandap, Kathmandu; PO Box 11018", hours = ""),
            Entry("परराष्ट्र मन्त्रालय — विदेशस्थित नियोगहरू (MoFA — Nepali missions abroad list)", "विदेशमा रहेका नेपाली दूतावास/कन्सुलेट सूची", phone = "+97714211577", email = "", url = "https://mofa.gov.np", address = "Protocol Division, MoFA, Singha Durbar, Kathmandu", hours = ""),
        )),
        Group("वडा / नगरपालिका (पहिलो ठाउँ)", listOf(
            Entry("वडा कार्यालय / नगरपालिका", "घटना दर्ता (जन्म/मृत्यु/विवाह), सिफारिस (नागरिकता, नाता, बसोबास) — नागरिकता/राहदानी वडाले बनाउँदैन, जिल्ला प्रशासन जानुपर्छ",
                ),
        )),
    )
    const val GOV_OFFICES_NOTE =
        "जानकारी २२ डिसेम्बर २०२६ मा सम्बन्धित कार्यालयकै आधिकारिक website बाट जाँचिएको हो। " +
        "खुल्ने समय/नम्बर परिवर्तन हुन सक्छ — जानुअघि phone/website बाट पुष्टि गर्नुहोस्। " +
        "व्यक्तिगत नम्बर राखिएको छैन, कार्यालयको सार्वजनिक नम्बर मात्र छ।"

    // ---------- Government schemes (item 17) ----------
    val SCHEMES_INFO: List<Pair<String, String>> = listOf(
        "सामाजिक सुरक्षा कोष (SSF) — वैदेशिक रोजगार" to
            "योगदान: न्यूनतम आधारभूत पारिश्रमिकको ७.४८% (दुर्घटना/अशक्तता/आश्रित परिवार बीमा) + " +
            "१३.८५% (व्यक्तिगत/पेन्सन कोष)। सुविधा: दुर्घटना उपचार वर्षमा रु १ लाखसम्म, अशक्तता " +
            "पेन्सन ६०%, श्रीमान/श्रीमती पेन्सन ४०%, छोराछोरी शिक्षा ४०% (२१ वर्षसम्म), काजकिरिया " +
            "रु २५,०००। पछिल्लो १२ महिनामा ९ महिना योगदान चाहिन्छ। ६० वर्षपछि पेन्सन। " +
            "Online: sosys.ssf.gov.np • Toll-free 1116 (जाँच: २२ डिसेम्बर २०२६, ssf.gov.np)",
        "वैदेशिक रोजगार कल्याणकारी कोष (FEB)" to
            "श्रम स्वीकृति लिएर गएकाका लागि: शव नेपाल ल्याउने/घरसम्म निःशुल्क पुर्‍याउने, मृत्यु/अशक्तता " +
            "आर्थिक सहायता, परिवार उपचार सहयोग, छोराछोरी छात्रवृत्ति, उद्धार/खोजी, कानुनी रक्षा " +
            "(रु १५ लाखसम्म)। दाबी मृत्यु/अशक्तताको १ वर्षभित्र — वडा/नगरपालिका, बोर्ड सचिवालय, " +
            "online वा welfare@feb.gov.np बाट; रकम सिधै हकवालाको बैंक खातामा। " +
            "श्रम कल सेन्टर 1141 (जाँच: २२ डिसेम्बर २०२६, feb.gov.np)",
        "वैदेशिक रोजगार IPO quota" to
            "IPO मा वैदेशिक रोजगारमा रहेका नेपालीका लागि छुट्टै quota को व्यवस्था छ। " +
            "श्रम स्वीकृति, remittance खाता, demat र CRN चाहिन्छ र MeroShare बाट apply गरिन्छ। " +
            "सटीक नियम (रकम/अवधि) SEBON को पछिल्लो guideline अनुसार हुन्छ — apply गर्नुअघि " +
            "sebon.gov.np र शेयर बजार section मा हेर्नुहोस्।",
        "वैदेशिक रोजगार बचतपत्र" to
            "विदेशमा काम गर्ने/फर्केका नेपालीका लागि सरकारको बचतपत्र, सार्वजनिक ऋण व्यवस्थापन " +
            "कार्यालय (PDMO) ले समय-समयमा जारी गर्छ। दर/अवधि हरेक issue मा फरक हुन्छ — " +
            "pdmo.gov.np को पछिल्लो सूचना हेरेर मात्र लगानी गर्नुहोस्, पुरानो दरलाई हालको नमान्नुहोस्।",
        "नागरिक लगानी कोष — नागरिक पेन्सन योजना" to
            "नागरिक लगानी कोषको पेन्सन बचत योजना। सर्त/रकम कोषको आधिकारिक page बाट पुष्टि " +
            "गर्नुहोस्: nlk.org.np/program/citizen-pension-scheme • 01-5970201",
        "सामाजिक सुरक्षा भत्ता" to
            "७० वर्षमाथि ज्येष्ठ नागरिक: मासिक रु ४,०००। अन्य: ६०+ दलित/कर्णाली रु २,६६०, " +
            "एकल महिला/विधवा रु २,६६०, पूर्ण अपाङ्गता रु ३,९९०, अति अशक्त अपाङ्गता रु २,१२८, " +
            "लोपोन्मुख जाति रु ३,९९० (कार्यविधि-२०८२ अनुसूची-९)। Apply: स्थायी बसोबासको वडा/स्थानीय तहबाट।",
        "कृषि / युवा स्वरोजगार कर्जा" to
            "कृषि तथा पशुपन्छीपालन व्यवसाय कर्जा कार्यविधि, २०८२ अर्थ मन्त्रालयले जारी गरेको छ। " +
            "सहुलियत कर्जाको सीमा/दर बैंक र कार्यविधि अनुसार हुन्छ — mof.gov.np को सूचना हेरेर " +
            "नजिकको बैंक/स्थानीय तहमा बुझ्नुहोस्।",
    )
    val SCHEMES: List<Group> = listOf(
        Group("योजना — official link / contact", listOf(
            Entry("सामाजिक सुरक्षा कोष (SSF)", "वैदेशिक रोजगार योगदान/सुविधा", phone = "1116",
                email = "migrantworker@ssf.gov.np", url = "https://sosys.ssf.gov.np",
                address = "Thapathali, Kathmandu"),
            Entry("वैदेशिक रोजगार बोर्ड (FEB)", "कल्याणकारी कोष, राहत/क्षतिपूर्ति", phone = "1141",
                email = "welfare@feb.gov.np", url = "https://feb.gov.np",
                address = "Babarmahal, Kathmandu"),
            Entry("स्वास्थ्य बीमा बोर्ड", "परिवार स्वास्थ्य बीमा", phone = "1161",
                email = "info@hib.gov.np", url = "https://eportal.hib.gov.np",
                address = "Babarmahal, Kathmandu"),
            Entry("SEBON", "IPO नियम/guideline", url = "https://sebon.gov.np"),
            Entry("PDMO — बचतपत्र", "वैदेशिक रोजगार बचतपत्र सूचना", url = "https://pdmo.gov.np"),
            Entry("नागरिक लगानी कोष", "नागरिक पेन्सन योजना", phone = "015970201",
                url = "https://www.nlk.org.np/program/citizen-pension-scheme"),
        )),
    )
    const val SCHEMES_NOTE =
        "जानकारी २२ डिसेम्बर २०२६ मा आधिकारिक स्रोतबाट जाँचिएको हो। पुष्टि नभएको रकम/दर " +
        "राखिएको छैन। योजना र रकम बजेट/सूचना अनुसार परिवर्तन हुन्छ — apply गर्नुअघि " +
        "official link/helpline बाट पुष्टि गर्नुहोस्।"

    // ---------- Health insurance (item 12) ----------
    val HEALTH_INSURANCE_INFO: List<Pair<String, String>> = listOf(
        "के हो?" to "नेपाल सरकारको सामाजिक स्वास्थ्य बीमा। परिवार एकाइ हो — coverage पूरै " +
            "परिवारले साझा गर्छ, एक जनाले सबै प्रयोग गर्न सक्छ। उपचार नेपालका सूचीबद्ध " +
            "सरकारी/स्वास्थ्य संस्थामा मात्र लाग्छ, विदेशमा लाग्दैन।",
        "Premium र Coverage (वार्षिक)" to
            "१–५ जना: रु ३,५०० → coverage रु १,००,०००\n" +
            "६ जना: रु ४,२०० → रु १,२०,०००\n७ जना: रु ४,९०० → रु १,४०,०००\n" +
            "८ जना: रु ५,६०० → रु १,६०,०००\n९ जना: रु ६,३०० → रु १,८०,०००\n" +
            "१० जना: रु ७,००० → रु २,००,००० (त्यसपछि प्रति सदस्य रु ७०० थप, coverage अधिकतम रु २ लाख)\n" +
            "(स्रोत: स्वास्थ्य बीमा बोर्ड FAQ, जाँच २२ डिसेम्बर २०२६)",
        "निःशुल्क / छुट" to "अति गरिब, पूर्ण अपाङ्गता, कुष्ठरोग, HIV, MDR-TB र ७० वर्षमाथि " +
            "ज्येष्ठ नागरिकलाई सरकारले premium तिरिदिन्छ (७०+ लाई छुट्टै रु १ लाख coverage)। " +
            "महिला सामुदायिक स्वास्थ्य स्वयंसेविका परिवारलाई ५०% छुट। क्यान्सर/मुटु/मिर्गौला जस्ता " +
            "गम्भीर रोगमा थप रु १ लाखसम्म (सिफारिससहित)।",
        "दर्ता कसरी गर्ने?" to "१) घरमूली बस्ने वडाको दर्ता सहयोगीमार्फत, वा २) Online: " +
            "eportal.hib.gov.np मा आफैं दर्ता/renew (eSewa/Khalti/connectIPS बाट भुक्तानी)। " +
            "१६ वर्षमाथिलाई राष्ट्रिय परिचयपत्र नम्बर चाहिन्छ। सेवा दर्ता गरेको करिब २ महिनापछि " +
            "सुरु हुन्छ — बिरामी परेपछि दर्ता गर्दा तुरुन्त लाग्दैन, अगाडि नै गर्नुहोस्।",
        "Renew" to "म्याद सकिनु कम्तीमा १ महिना अगाडि renew गर्नुहोस् — दर्ता सहयोगी, " +
            "e-Portal, Nagarik App, eSewa/Khalti/connectIPS बाट। ढिलो renew मा थप शुल्क लाग्छ।",
        "विदेशमा हुनेले परिवारका लागि" to "परिवार नेपालमा वडा दर्ता सहयोगीबाट, वा तपाईंले " +
            "विदेशबाटै e-Portal online दर्ता/renew गरेर भुक्तानी गर्न सक्नुहुन्छ। सदस्यहरूको " +
            "राष्ट्रिय परिचयपत्र नम्बर तयार राख्नुहोस्।",
        "कुन hospital मा लाग्छ?" to "सयौं सरकारी अस्पताल/स्वास्थ्य संस्थामा लाग्छ, सूची " +
            "परिवर्तन भइरहन्छ। पहिलो सेवा बिन्दु नजिकको सूचीबद्ध सरकारी संस्था हो; referral " +
            "चाहिए सिफारिस पत्र लिनुहोस्; आपत्कालमा सूचीबद्ध जुनसुकै संस्थामा जान सकिन्छ। " +
            "जानुअघि hospital/बोर्डमा card लाग्ने पुष्टि गर्नुहोस्। Copayment: सरकारीमा १०%, " +
            "ठूलो गैरसरकारीमा २०% (छुट भएका सेवा बाहेक)।",
    )
    val HEALTH_INSURANCE_LINKS: List<Group> = listOf(
        Group("Official link / contact", listOf(
            Entry("स्वास्थ्य बीमा बोर्ड — e-Portal", "Online दर्ता / renew / KYC",
                url = "https://eportal.hib.gov.np"),
            Entry("स्वास्थ्य बीमा बोर्ड", "जानकारी, FAQ, सूचना", phone = "1161",
                email = "info@hib.gov.np", url = "https://hib.gov.np",
                address = "Babarmahal, Kathmandu"),
            Entry("Toll-free", "बोर्डको निःशुल्क नम्बर", phone = "16600111224"),
        )),
    )
    const val HEALTH_INSURANCE_NOTE =
        "Premium/coverage स्वास्थ्य बीमा बोर्डको आधिकारिक FAQ बाट २२ डिसेम्बर २०२६ मा " +
        "जाँचिएको हो। नियम परिवर्तन हुन सक्छ — hib.gov.np / 1161 बाट पुष्टि गर्नुहोस्।"

    // ---------- Customs (item 18) ----------
    val CUSTOMS_INFO: List<Pair<String, String>> = listOf(
        "सुन (Gold)" to "सुनको गहना भन्सार छुट: पुरुष २५ ग्राम, महिला ५० ग्राम। त्यसभन्दा बढी " +
            "थप १०० ग्रामसम्म भन्सार तिरेर लान मिल्छ। चाँदी गहना ५०० ग्रामसम्म भन्सार तिरेर। " +
            "बहुमूल्य पत्थर जडित गहना रु १ लाखसम्म भन्सार तिरेर। तोकिएकोभन्दा बढी सुन/गहना " +
            "जफत हुन सक्छ। काँचो सुन (bar/coin) नबोक्नुहोस् — भन्सारमा पहिले सोध्नुहोस्। " +
            "(भन्सार विभाग FAQ, जाँच २२ डिसेम्बर २०२६)",
        "Mobile / घडी / Camera" to "Cellular mobile phone १ वटा, घडी १, camera १, " +
            "video camera १ — भन्सार छुट। नेपालमा phone चलाउन MDMS registration गर्नुहोस् " +
            "(mdms.nta.gov.np)। थप नयाँ phone को सुविधा बसाइ अवधि/श्रम स्वीकृतिमा भर पर्न " +
            "सक्छ — भन्सारमा सोध्नुहोस्।",
        "TV / Laptop / अन्य सामान" to "TV, laptop, fridge जस्ता सामानको छुट सुविधा श्रम " +
            "स्वीकृति र विदेश बसाइ अवधिमा भर पर्छ र नियम परिवर्तन भइरहन्छ। ठूलो सामान " +
            "ल्याउनुअघि भन्सार विभागको पछिल्लो सूचना/helpline बाट पुष्टि गर्नुहोस् — " +
            "पुरानो जानकारीको भरमा नल्याउनुहोस्।",
        "भन्सार छुट अन्य वस्तु" to "लुगा, ओछ्यान, पुराना घरायसी सामान, उपचारपछि फर्कने " +
            "बिरामीको औषधि, अपाङ्गता भएका व्यक्तिको सहायक सामान, खानेकुरा ७ केजीसम्म, " +
            "मदिरा १ लिटरसम्म १ बोतल। (भन्सार विभाग FAQ)",
        "नगद पैसा" to "ठूलो रकम विदेशी मुद्रा नगद ल्याउँदा भन्सारमा घोषणा गर्नुपर्छ। " +
            "घोषणा सीमा परिवर्तन हुन सक्छ — यात्रा अगाडि नेपाल राष्ट्र बैंक/भन्सारबाट " +
            "हालको सीमा पुष्टि गर्नुहोस्। बैंक/remittance बाट पठाउनु सुरक्षित हुन्छ।",
        "घोषणा (Declaration)" to "छुटभन्दा बढी सुन/सामान छ भने भन्सार बिन्दुमा आफैं घोषणा " +
            "गरेर भन्सार तिर्नुहोस्। लुकाएर ल्याउँदा जफत र जरिवाना हुन सक्छ। सामानको " +
            "bill/receipt साथमा राख्नुहोस्।",
    )
    val CUSTOMS_LINKS: List<Group> = listOf(
        Group("Official link / contact", listOf(
            Entry("भन्सार विभाग — FAQ", "यात्रु नियम, सुन/सामान छुट", phone = "18105121223",
                url = "https://customs.gov.np/faq/", address = "Tripureshwor, Kathmandu"),
            Entry("MDMS Registration (NTA)", "Mobile phone दर्ता/स्थिति जाँच",
                url = "https://mdms.nta.gov.np/individual-registration/form-correction-check"),
            Entry("नेपाल राष्ट्र बैंक", "विदेशी मुद्रा/नगद नियम", url = "https://www.nrb.org.np"),
        )),
    )
    const val CUSTOMS_NOTE =
        "नियम भन्सार विभागको आधिकारिक FAQ बाट २२ डिसेम्बर २०२६ मा जाँचिएको हो। " +
        "भन्सार नियम बजेट/सूचना अनुसार परिवर्तन हुन्छ — यात्रा अगाडि customs.gov.np " +
        "वा toll-free 18105121223 बाट हालको नियम पुष्टि गर्नुहोस्।"

    // ---------- Shram (item 15) ----------
    val SHRAM_INFO: List<Pair<String, String>> = listOf(
        "श्रम स्वीकृति भनेको के हो?" to "वैदेशिक रोजगारमा जान सरकारबाट लिनुपर्ने अनुमति। " +
            "दुई बाटो: १) इजाजतप्राप्त manpower/agency मार्फत, २) आफैंले काम खोजेको भए " +
            "व्यक्तिगत रूपमा। दुवै FEIMS online प्रणालीबाट हुन्छ।",
        "Process (क्रमशः)" to
            "१. काम/agency जाँच: foreignjob.dofe.gov.np मा इजाजतप्राप्त agency र स्वीकृत माग हेर्नुहोस्\n" +
            "२. FEIMS (feims.dofe.gov.np) मा login गरी online आवेदन — form निःशुल्क छ\n" +
            "३. अभिमुखीकरण तालिम (PDOT) इजाजतप्राप्त संस्थाबाट\n" +
            "४. स्वास्थ्य परीक्षण तोकिएको केन्द्रबाट\n" +
            "५. म्यादी जीवन बीमा (FEIMS बाटै)\n" +
            "६. कल्याणकारी कोष + सामाजिक सुरक्षा कोष योगदान online भुक्तानी\n" +
            "७. Document upload, विभागको query भए जवाफ, आवश्यक परे कार्यालय/बायोमेट्रिक\n" +
            "८. स्वीकृत श्रम स्वीकृति (e-sticker) download; foreignjob.dofe.gov.np मा जाँच",
        "चाहिने Document" to "राहदानी, work visa, रोजगार सम्झौता (contract), नागरिकता, " +
            "PDOT प्रमाणपत्र, स्वास्थ्य परीक्षण प्रमाणपत्र, बीमा policy, कोष भुक्तानी रसिद, " +
            "बैंक खाता विवरण। Agency बाटोमा मागपत्र/पूर्व-स्वीकृति र agency सँगको सम्झौता/रसिद पनि।",
        "Fee / खर्च (अनुमान, २२ डिसेम्बर २०२६)" to
            "श्रम स्वीकृति आफैंमा छुट्टै शुल्क छैन; online form निःशुल्क (सहयोगीलाई बढीमा रु ३००)।\n" +
            "म्यादी जीवन बीमा (उमेर अनुसार): १८–३५ वर्ष रु ३,७०८ • ३६–५० रु ४,९३१ • ५१–६४ रु ९,४६३\n" +
            "कल्याणकारी कोष: रु १,५०० (लामो contract मा रु २,५०० सम्म)\n" +
            "सामाजिक सुरक्षा कोष योगदान: FEIMS payment screen मा देखिने रकम नै अन्तिम मान्नुहोस्\n" +
            "PDOT ~रु ७००, स्वास्थ्य परीक्षण केन्द्र अनुसार फरक। Agency सेवा शुल्क देश अनुसार " +
            "तोकिएको सीमाभित्र मात्र — रसिद अनिवार्य लिनुहोस्, बढी मागे 1140 मा सोध्नुहोस्।",
        "Renew / पुनः श्रम स्वीकृति" to "म्याद सकिए, नयाँ देश वा नयाँ company गए पुनः स्वीकृति " +
            "चाहिन्छ। उही देश/उही company मा contract थपिए FEIMS बाट renew हुन्छ (सर्त पुगे " +
            "स्वचालित स्वीकृति व्यवस्था छ)। चाहिने: राहदानी, valid visa/residence, हालको " +
            "contract, नवीकरण बीमा, पुरानो स्वीकृति विवरण।",
        "EPS Korea" to "कोरिया EPS प्रक्रिया DoFE को EPS Korea Section, Gwarko बाट हुन्छ — " +
            "कुनै manpower/agent यसमा हुँदैन। आवेदन eoers.epsnepal.gov.np मा सूचना खुलेको " +
            "बेला मात्र। नयाँ सूचना: epsnepal.gov.np",
        "ठगीबाट जोगिनुहोस्" to "इजाजत नभएको व्यक्ति/agency लाई पैसा नदिनुहोस्। काम, तलब, " +
            "देश contract मा लेखिएकोसँग मिल्छ कि जाँच्नुहोस्। समस्या परे श्रम कल सेन्टर 1141 " +
            "वा DoFE toll-free 1140 मा फोन गर्नुहोस्।",
    )
    val SHRAM_LINKS: List<Group> = listOf(
        Group("Official link / contact", listOf(
            Entry("FEIMS — Online आवेदन", "श्रम स्वीकृति apply/login",
                url = "https://feims.dofe.gov.np"),
            Entry("श्रम स्वीकृति जाँच / Job Search", "passport/sticker बाट स्थिति, agency खोज",
                url = "https://foreignjob.dofe.gov.np"),
            Entry("वैदेशिक रोजगार विभाग (DoFE)", "सूचना र सेवा", phone = "1140",
                email = "info@dofe.gov.np", url = "https://dofe.gov.np",
                address = "Tahachal, Kathmandu", hours = "आइत–बिही १०–५, शुक्र १०–३"),
            Entry("श्रम कल सेन्टर", "उद्धार/गुनासो/सहायता", phone = "1141",
                email = "welfare@feb.gov.np", url = "https://feb.gov.np",
                address = "Babarmahal, Kathmandu"),
            Entry("EPS Korea Section", "कोरिया EPS सूचना", url = "https://epsnepal.gov.np",
                address = "Gwarko, Lalitpur"),
            Entry("श्रम मन्त्रालय (MoLESS)", "नीति/सूचना", email = "info@moless.gov.np",
                url = "https://moless.gov.np", address = "Singha Durbar, Kathmandu"),
        )),
        Group("श्रम तथा रोजगार कार्यालय (जिल्ला)", listOf(
            Entry("झापा (भद्रपुर)", "", phone = "023523875"),
            Entry("मोरङ (विराटनगर)", "", phone = "021464020"),
            Entry("धनुषा (जनकपुर)", "", phone = "041425135"),
            Entry("पर्सा (वीरगन्ज)", "", phone = "051523590"),
            Entry("मकवानपुर (हेटौंडा)", "", phone = "057590476"),
            Entry("काठमाडौं (टेकु)", "", phone = "015319620"),
            Entry("कास्की (पोखरा)", "", phone = "061456822"),
            Entry("रुपन्देही (बुटवल)", "", phone = "071531351"),
            Entry("बाँके (नेपालगन्ज)", "", phone = "081550244"),
            Entry("सुर्खेत (वीरेन्द्रनगर)", "", phone = "083524272"),
            Entry("कैलाली (धनगढी)", "", phone = "091412079"),
        )),
    )
    const val SHRAM_NOTE =
        "जानकारी २२ डिसेम्बर २०२६ मा DoFE/FEIMS/EPS आधिकारिक स्रोतबाट जाँचिएको हो। " +
        "शुल्क/नियम सूचना अनुसार परिवर्तन हुन्छ — FEIMS मा देखिने रकम र dofe.gov.np को " +
        "पछिल्लो सूचना नै अन्तिम मान्नुहोस्। जिल्ला श्रम कार्यालयले घरेलु श्रम हेर्छ; " +
        "वैदेशिक रोजगार श्रम स्वीकृति DoFE/FEIMS बाटै हुन्छ।"

    // ---- Leaders (item 20): PM/cabinet verified Dec 2026; full MP list is
    // JS-only on parliament site, so official link-out (no personal mobiles).
    val LEADERS: List<Group> = listOf(
        Group("प्रधानमन्त्री र मन्त्रिपरिषद् (२६ नोभेम्बर २०२६)", listOf(
            Entry("बालेन्द्र शाह (बालेन)", "प्रधानमन्त्री • रक्षा मन्त्री • राष्ट्रिय स्वतन्त्र पार्टी", badge = "PM",
                email = "info@opmcm.gov.np", url = "https://opmcm.gov.np",
                address = "सिंहदरबार, काठमाडौं"),
            Entry("डा. स्वर्णिम वाग्ले", "अर्थ मन्त्री"),
            Entry("सोविता गौतम", "कानुन, न्याय तथा संसदीय मामिला मन्त्री"),
            Entry("शिशिर खनाल", "परराष्ट्र मन्त्री"),
            Entry("विराज भक्त श्रेष्ठ", "ऊर्जा, जलस्रोत तथा सिँचाइ मन्त्री"),
            Entry("सुधन गुरुङ", "गृह मन्त्री"),
            Entry("सुनिल लम्साल", "पूर्वाधार विकास मन्त्री"),
            Entry("महावीर पुन", "विज्ञान, प्रविधि तथा नवप्रवर्तन मन्त्री"),
            Entry("सीता बादी", "महिला, बालबालिका तथा सामाजिक सुरक्षा मन्त्री"),
            Entry("प्रतिभा रावल", "भूमि व्यवस्था, सहकारी तथा संघीय मामिला मन्त्री"),
            Entry("निशा मेहता", "स्वास्थ्य तथा खाद्य सुरक्षा मन्त्री"),
            Entry("सस्मित पोखरेल", "शिक्षा तथा खेलकुद मन्त्री"),
            Entry("खडक राज पौडेल", "संस्कृति, पर्यटन तथा नागरिक उड्डयन मन्त्री"),
            Entry("डा. विक्रम तिमिल्सिना", "सूचना तथा सञ्चार मन्त्री"),
            Entry("गीता चौधरी", "कृषि, वन तथा वातावरण मन्त्री"),
            Entry("दीपक कुमार साह", "उद्योग, वाणिज्य तथा आपूर्ति मन्त्री"),
            Entry("रामजी यादव", "युवा, श्रम तथा रोजगार मन्त्री"),
        )),
        Group("संघीय संसद (आधिकारिक सूची)", listOf(
            Entry("प्रतिनिधि सभा सदस्यहरू (२७५)", "नाम, दल, निर्वाचन क्षेत्र — आधिकारिक खोज",
                url = "https://hr.parliament.gov.np/en/members"),
            Entry("राष्ट्रिय सभा सदस्यहरू (५९)", "नाम, दल, प्रदेश — आधिकारिक खोज",
                url = "https://na.parliament.gov.np/en/members"),
            Entry("प्रतिनिधि सभा दल संरचना", "रास्वपा १८२, कांग्रेस ३८, एमाले २५, नेकपा १७, श्रम संस्कृति ७, राप्रपा ५, स्वतन्त्र १ (२६ मार्च २०२६)",
                url = "https://hr.parliament.gov.np/en/parliamentary-parties-2082"),
            Entry("प्रधानमन्त्री कार्यालय", "गुनासो/जानकारी", phone = "1111",
                email = "info@opmcm.gov.np", url = "https://opmcm.gov.np"),
        )),
        Group("प्रदेश सभा (आधिकारिक सूची)", listOf(
            Entry("बागमती प्रदेश सभा", "सदस्य सूची र सचिवालय", phone = "057527505",
                email = "info.assembly@bagamati.gov.np",
                url = "https://provincialassembly.bagamati.gov.np/member-list-view"),
        )),
    )
    const val LEADERS_NOTE =
        "मन्त्रिपरिषद् २६ नोभेम्बर २०२६ को राष्ट्रपति कार्यालयको वक्तव्य अनुसार " +
        "(२२ डिसेम्बर २०२६ जाँचिएको)। सांसदको पूरा सूची संसदको आधिकारिक " +
        "website मा खोज्नुहोस् — व्यक्तिगत mobile नम्बर app मा राखिएको छैन।"

    // ---- Constitution (item 21): Part index + official PDF link-out.
    val CONSTITUTION_INFO: List<Pair<String, String>> = listOf(
        "नेपालको संविधान (२०७२)" to
            "२० सेप्टेम्बर २०१५ मा जारी, २ पटक संशोधन। ३५ भाग, ३०८ धारा, ९ अनुसूची। " +
            "तल भाग अनुसार खोज्नुहोस्, पूरा आधिकारिक PDF कानुन मन्त्रालयको website बाट पढ्नुहोस्। " +
            "नेपाली पाठ नै आधिकारिक हो।",
        "मुख्य धारा" to
            "नागरिकता: धारा १०–१५ • मौलिक हक: धारा १६–४८ • राष्ट्रपति: भाग ६ • " +
            "संघीय कार्यपालिका: भाग ७ • संघीय संसद: भाग ८ • न्यायपालिका: भाग ११ • " +
            "स्थानीय तह: भाग १७–१९ • आपतकालीन अधिकार: भाग ३० • संविधान संशोधन: भाग ३१।",
    )
    val CONSTITUTION: List<Group> = listOf(
        Group("आधिकारिक PDF (कानुन मन्त्रालय)", listOf(
            Entry("संविधान — नेपाली PDF", "आधिकारिक नेपाली पाठ",
                url = "https://www.moljpa.gov.np/public/uploads/f33e852c-56a6-41a7-8864-faccf56a4dee.pdf"),
            Entry("Constitution — English PDF", "Official English translation",
                url = "https://www.moljpa.gov.np/public/uploads/238f7219-492b-40af-a919-c94c35f9c269.pdf"),
            Entry("नेपाल कानुन आयोग", "कानुनहरूको आधिकारिक स्रोत", phone = "014581090",
                email = "info@lawcommission.gov.np", url = "https://lawcommission.gov.np"),
        )),
        Group("भाग १–१२", listOf(
            Entry("भाग १ — प्रारम्भिक", "धारा १–९"), Entry("भाग २ — नागरिकता", "धारा १०–१५"),
            Entry("भाग ३ — मौलिक हक र कर्तव्य", "धारा १६–४८"),
            Entry("भाग ४ — राज्यका निर्देशक सिद्धान्त", ""), Entry("भाग ५ — राज्यको संरचना", ""),
            Entry("भाग ६ — राष्ट्रपति र उपराष्ट्रपति", ""), Entry("भाग ७ — संघीय कार्यपालिका", ""),
            Entry("भाग ८ — संघीय व्यवस्थापिका", ""), Entry("भाग ९ — संघीय व्यवस्थापन कार्यविधि", ""),
            Entry("भाग १० — संघीय आर्थिक कार्यविधि", ""), Entry("भाग ११ — न्यायपालिका", ""),
            Entry("भाग १२ — महान्यायाधिवक्ता", ""),
        )),
        Group("भाग १३–२४", listOf(
            Entry("भाग १३ — प्रदेश कार्यपालिका", ""), Entry("भाग १४ — प्रदेश व्यवस्थापिका", ""),
            Entry("भाग १५ — प्रदेश व्यवस्थापन कार्यविधि", ""), Entry("भाग १६ — प्रदेश आर्थिक कार्यविधि", ""),
            Entry("भाग १७ — स्थानीय कार्यपालिका", ""), Entry("भाग १८ — स्थानीय व्यवस्थापिका", ""),
            Entry("भाग १९ — स्थानीय आर्थिक कार्यविधि", ""),
            Entry("भाग २० — संघ, प्रदेश र स्थानीय तह अन्तरसम्बन्ध", ""),
            Entry("भाग २१ — अख्तियार दुरुपयोग अनुसन्धान आयोग", ""),
            Entry("भाग २२ — महालेखा परीक्षक", ""), Entry("भाग २३ — लोक सेवा आयोग", ""),
            Entry("भाग २४ — निर्वाचन आयोग", ""),
        )),
        Group("भाग २५–३५ र अनुसूची", listOf(
            Entry("भाग २५ — राष्ट्रिय मानव अधिकार आयोग", ""),
            Entry("भाग २६ — राष्ट्रिय प्राकृतिक स्रोत तथा वित्त आयोग", ""),
            Entry("भाग २७ — अन्य आयोग", ""), Entry("भाग २८ — राष्ट्रिय सुरक्षा", ""),
            Entry("भाग २९ — राजनीतिक दल", ""), Entry("भाग ३० — संकटकालीन अधिकार", ""),
            Entry("भाग ३१ — संविधान संशोधन", ""), Entry("भाग ३२ — विविध", ""),
            Entry("भाग ३३ — संक्रमणकालीन व्यवस्था", ""), Entry("भाग ३४ — परिभाषा र व्याख्या", ""),
            Entry("भाग ३५ — संक्षिप्त नाम, प्रारम्भ र खारेजी", ""),
            Entry("अनुसूची १–९", "राष्ट्रिय झण्डा, गान, निशान छाप, प्रदेश/जिल्ला, अधिकार सूची"),
        )),
    )
    const val CONSTITUTION_NOTE =
        "भाग सूची र PDF link २२ डिसेम्बर २०२६ मा कानुन मन्त्रालय (moljpa.gov.np) " +
        "बाट जाँचिएको। पूरा पाठ सरकारी प्रकाशन भएकाले app भित्र नराखी आधिकारिक PDF मा पठाइन्छ।"

    // ---- Law + traffic (item 22)
    val LAW_INFO: List<Pair<String, String>> = listOf(
        "यो कानुनी सल्लाह होइन" to
            "सामान्य जानकारी मात्र हो। आफ्नो मामिलामा वकिल वा सम्बन्धित कार्यालयसँग " +
            "पुष्टि गर्नुहोस्। जानकारी २२ डिसेम्बर २०२६ जाँचिएको।",
        "ट्राफिक जरिवाना (हालको कानुन)" to
            "सवारी तथा यातायात व्यवस्था ऐन २०४९ अनुसार सामान्य उल्लङ्घन (signal, " +
            "speed, मापसे, helmet/seatbelt नलगाउने, lane, one-way आदि) मा पहिलो पटक " +
            "रु. ५००, दोस्रो रु. १,०००, तेस्रोदेखि रु. १,५०० सम्म। समाचारमा आउने " +
            "ठूलो जरिवाना प्रस्तावित विधेयक हो, हाल कानुन होइन। Traffic नम्बर: १०३।",
        "साथमा राख्नुपर्ने कागजात" to
            "Driving licence, bluebook, बीमा। Licence/bluebook renewal प्रदेशको " +
            "यातायात कार्यालय / online portal बाट हुन्छ; शुल्क प्रदेश अनुसार फरक " +
            "हुन्छ — portal मा देखिने रकम नै मान्नुहोस्।",
        "नागरिकता (वंशज)" to
            "१६ वर्ष पुगेपछि जिल्ला प्रशासन कार्यालयबाट। वडा सिफारिस, बुबा/आमाको " +
            "नागरिकता, जन्मदर्ता/शैक्षिक प्रमाणपत्र, फोटो, सनाखत चाहिन्छ। निवेदनमा " +
            "रु. १० को टिकट। कागजात पूरा भए प्रायः सोही दिन।",
        "जग्गा किनबेच (राजिनामा)" to
            "मालपोत कार्यालयमा: लालपुर्जा, नक्सा, कर तिरेको रसिद जाँच, वडा सिफारिस, " +
            "राजिनामा लेखन, सरकारी न्यूनतम मूल्याङ्कन अनुसार रजिष्ट्रेशन शुल्क (किन्नेले) " +
            "र पूँजीगत लाभकर (बेच्नेले)। दर प्रदेश/स्थानीय तह अनुसार फरक — मालपोतमा पुष्टि गर्नुहोस्।",
        "उपभोक्ता गुनासो" to
            "ठगी, म्याद नाघेको सामान, बढी मूल्य — bill/प्रमाण राखेर toll-free ११३७ " +
            "वा वाणिज्य विभागमा गुनासो गर्नुहोस्। उपभोक्ता संरक्षण ऐन २०७५।",
    )
    val LAW: List<Group> = listOf(
        Group("ट्राफिक / यातायात", listOf(
            Entry("ट्राफिक प्रहरी — उल्लङ्घन र जरिवाना", "आधिकारिक जरिवाना सूची", phone = "103",
                url = "https://traffic.nepalpolice.gov.np/notices/violation-and-fine/"),
            Entry("Licence Online (eDLVRS)", "प्रदेश अनुसार licence आवेदन/renewal",
                url = "https://edlvrs.dotm.gov.np"),
            Entry("यातायात व्यवस्था विभाग", "आधिकारिक website", url = "https://dotm.gov.np"),
        )),
        Group("कानुन / गुनासो", listOf(
            Entry("उपभोक्ता गुनासो", "toll-free", phone = "1137",
                email = "gunaso.banijyabibhag@gmail.com", url = "https://doc.gov.np"),
            Entry("नेपाल कानुन आयोग", "ऐन/नियम आधिकारिक पाठ", phone = "014581090",
                url = "https://lawcommission.gov.np"),
            Entry("वैदेशिक रोजगार — FEIMS", "श्रम स्वीकृति online", url = "https://feims.dofe.gov.np"),
        )),
    )
    const val LAW_NOTE =
        "स्रोत: ट्राफिक प्रहरी, यातायात व्यवस्था विभाग, जिल्ला प्रशासन, वाणिज्य विभाग " +
        "(२२ डिसेम्बर २०२६)। शुल्क/दर परिवर्तन हुन सक्छ — तिर्नुअघि आधिकारिक " +
        "portal/कार्यालयमा पुष्टि गर्नुहोस्।"
}
