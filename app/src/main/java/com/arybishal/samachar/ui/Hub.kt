@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/** उपयोगी hub — EVERY tool category-wise (v1.2.0 item 8, user emphasis),
 *  search across all. No uncategorized loose tools. Saved lives inside. */
data class HubCategory(val title: String, val tiles: List<HubTile>)

fun hubCategories(state: AppState): List<HubCategory> = listOf(
    HubCategory("💸 पैसा र बचत", listOf(
        HubTile(IconKind.WALLET, "रेमिट्यान्स", "fee काटेर कति पुग्छ") { state.navigate("remittance") },
        HubTile(IconKind.CHART, "तलब / Overtime", "salary हिसाब") { state.navigate("salary") },
        HubTile(IconKind.GRID, "खर्च Tracker", "दैनिक खर्च record") { state.navigate("expense") },
        HubTile(IconKind.HEART, "बचत योजना", "लक्ष्य calculator + टिप") { state.navigate("savings") },
        HubTile(IconKind.HOME, "भाडा बाँड्ने", "rent/bill split") { state.navigate("rentsplit") },
        HubTile(IconKind.CHART, "शेयर बजार", "NEPSE, IPO") { state.navigate("share") },
        HubTile(IconKind.STAR, "सुन / चाँदी / दर", "भाउ र विनिमय दर") { state.navigate("goldfx") },
        HubTile(IconKind.CHART, "EMI Calculator", "ऋणको मासिक किस्ता") { state.navigate("emi") },
        HubTile(IconKind.GLOBE, "परदेश", "विनिमय दर र समाचार") { state.navigate("pardesh") },
    )),
    HubCategory("💻 ग्याजेट्स / टेक", listOf(
        HubTile(IconKind.PHONE, "ग्याजेट्स", "gadget समाचार/review, offline") { state.navigate("gadgets") },
        HubTile(IconKind.GLOBE, "नेपाल टेक", "TechPana, ICT Frame, NepaliTelecom…") { state.navigate("nepaltech") },
        HubTile(IconKind.PHONE, "मोबाइल मूल्य", "नेपालमा phone को भाउ, daily update") { state.navigate("phoneprice") },
    )),
    HubCategory("🛂 Document / Visa / श्रम", listOf(
        HubTile(IconKind.DOC, "Document Reminder", "passport/visa म्याद") { state.navigate("expiry") },
        HubTile(IconKind.DOC, "श्रम स्वीकृति", "process, document, fee") { state.navigate("shram") },
        HubTile(IconKind.SHIELD, "सरकारी योजना", "बीमा, SSF, IPO quota") { state.navigate("schemes") },
        HubTile(IconKind.HEART, "स्वास्थ्य बीमा", "सरकारी बीमा जानकारी") { state.navigate("health-insurance") },
        HubTile(IconKind.GRID, "भन्सार नियम", "नेपाल जाँदा लान मिल्ने") { state.navigate("customs") },
        HubTile(IconKind.HOME, "सरकारी कार्यालय", "काम, contact, समय") { state.navigate("govoffices") },
    )),
    HubCategory("🚨 Emergency / स्वास्थ्य", listOf(
        HubTile(IconKind.ALERT, "विदेश Emergency", "देश अनुसार नम्बर") { state.navigate("emergency-abroad") },
        HubTile(IconKind.PHONE, "नेपाल Emergency", "अस्पताल, ambulance") { state.navigate("nepal-emergency") },
        HubTile(IconKind.PHONE, "दूतावास नम्बर", "नेपाल + दूतावास") { state.navigate("emergency") },
    )),
    HubCategory("✈️ यात्रा / समय", listOf(
        HubTile(IconKind.PLANE, "Flight Status", "TIA arrival/departure") { state.navigate("flight") },
        HubTile(IconKind.CLOCK, "विश्व घडी", "नेपालसँग समय फरक") { state.navigate("worldclock") },
        HubTile(IconKind.MOON, "नमाज समय", "आफ्नो सहरको") { state.navigate("prayer") },
        HubTile(IconKind.SUN, "मौसम", "जिल्ला/सहर अनुसार") { state.navigate("weather") },
    )),
    HubCategory("🇳🇵 नेपाल / सरकारी", listOf(
        HubTile(IconKind.HOME, "नेता / जनप्रतिनिधि", "PM, मन्त्री, सांसद") { state.navigate("leaders") },
        HubTile(IconKind.DOC, "नेपालको संविधान", "भाग, धारा, आधिकारिक PDF") { state.navigate("constitution") },
        HubTile(IconKind.SHIELD, "कानुन / ट्राफिक", "जरिवाना, licence, नागरिकता") { state.navigate("law") },
        HubTile(IconKind.HOME, "सरकारी कार्यालय", "काम, contact, समय") { state.navigate("govoffices") },
        HubTile(IconKind.SHIELD, "सरकारी योजना", "बीमा, SSF, IPO quota") { state.navigate("schemes") },
        HubTile(IconKind.HEART, "स्वास्थ्य बीमा", "सरकारी बीमा जानकारी") { state.navigate("health-insurance") },
        HubTile(IconKind.ALERT, "नेपाल Emergency", "अस्पताल, ambulance") { state.navigate("nepal-emergency") },
        HubTile(IconKind.CALENDAR, "पात्रो", "मिति, तिथि, चाडपर्व") { state.navigate("patro") },
        HubTile(IconKind.CONVERT, "मिति Converter", "BS ↔ AD") { state.navigate("converter") },
        HubTile(IconKind.CLOCK, "उमेर Calculator", "जन्ममितिबाट उमेर") { state.navigate("age") },
        HubTile(IconKind.GRID, "जग्गा नाप", "रोपनी / बिघा converter") { state.navigate("land") },
        HubTile(IconKind.CONVERT, "नेपाली Typing", "Roman → नेपाली") { state.navigate("typing") },
        HubTile(IconKind.CONVERT, "Preeti → Unicode", "पुरानो font बदल्नुहोस्") { state.navigate("preeti") },
    )),
    HubCategory("📚 कथा / लेख / किताब / धर्म", listOf(
        HubTile(IconKind.DOC, "कथा", "लोककथा, बालकथा — offline") { state.navigate("library-katha") },
        HubTile(IconKind.DOC, "लेख", "नेपाल, संस्कृति — लामा लेख") { state.navigate("library-lekh") },
        HubTile(IconKind.DOC, "किताब / उपन्यास", "मुनामदन, रामायण — download") { state.navigate("library-kitab") },
        HubTile(IconKind.SUN, "धर्म", "गीता, रामायण, महाभारत, आजको श्लोक") { state.navigate("library-dharma") },
        HubTile(IconKind.DOC, "सबै किताबहरू", "कथा/लेख/किताब/धर्म एकै ठाउँ") { state.navigate("library") },
        HubTile(IconKind.SHIELD, "Offline Pack", "सबै offline download + auto-refresh") { state.navigate("offline") },
    )),
    HubCategory("📻 मनोरञ्जन", listOf(
        HubTile(IconKind.RADIO, "रेडियो", "नेपालभरिका FM live • इन्टरनेट चाहिन्छ") { state.navigate("radio") },
        HubTile(IconKind.TV, "TV Live", "नेपाली channel • इन्टरनेट चाहिन्छ") { state.navigate("tv") },
        HubTile(IconKind.TROPHY, "खेलकुद", "cricket/football") { state.tab = Tab.SPORTS },
    )),
)

@Composable
fun HubScreen(state: AppState) {
    val p = LocalPalette.current
    var query by remember { mutableStateOf("") }
    val categories = remember(state) { hubCategories(state) }
    val q = query.trim()
    Column(Modifier.fillMaxSize().imePadding()) {
        AppBar(state, "उपयोगी", "USEFUL")
        LazyColumn(state = state.listState("hub"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.heroCard)
                    .pressClickable { state.navigate("saved") }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        SIcon(IconKind.BOOKMARK, Color.White, 24.dp)
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("सुरक्षित समाचार", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp, color = Color.White)
                        Text(if (state.bookmarks.isEmpty()) "bookmark गरेका समाचार यहाँ"
                            else "${npNum(state.bookmarks.size)} वटा समाचार सुरक्षित छ",
                            fontFamily = Mukta, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                    SIcon(IconKind.CHEVRON, Color.White, 20.dp)
                }
                Spacer(Modifier.height(14.dp))
                // search across all tools
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    SIcon(IconKind.SEARCH, p.muted, 19.dp)
                    Spacer(Modifier.width(9.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Tool खोज्नुहोस्… (जस्तै: भन्सार, बचत, flight)",
                            fontFamily = Mukta, fontSize = 15.sp, color = p.muted)
                        BasicTextField(value = query, onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                            modifier = Modifier.fillMaxWidth())
                    }
                    if (query.isNotEmpty())
                        Box(Modifier.size(48.dp).pressClickable(label = "खोज मेटाउनुहोस्") { query = "" }, contentAlignment = Alignment.Center) { SIcon(IconKind.X, p.muted, 18.dp) }
                }
            }
            val visible = categories.map { cat ->
                cat.copy(tiles = if (q.isBlank()) cat.tiles else cat.tiles.filter {
                    it.title.contains(q, true) || it.sub.contains(q, true) ||
                        cat.title.contains(q, true)
                })
            }.filter { it.tiles.isNotEmpty() }
            if (visible.isEmpty()) {
                item {
                    Spacer(Modifier.height(30.dp))
                    Text("“$q” सँग मिल्ने tool भेटिएन।", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, color = p.ink)
                }
            }
            visible.forEach { cat ->
                item {
                    Spacer(Modifier.height(20.dp))
                    SectionHead(cat.title)
                    Spacer(Modifier.height(12.dp))
                    HubGrid(cat.tiles)
                }
            }
        }
    }
}

data class HubTile(val icon: IconKind, val title: String, val sub: String, val onClick: () -> Unit)

@Composable
fun HubGrid(tiles: List<HubTile>) {
    val p = LocalPalette.current
    tiles.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { t ->
                Column(Modifier.weight(1f).heightIn(min = 96.dp)
                    
                    .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha)
                    .pressClickable { t.onClick() }.padding(14.dp)) {
                    Box(Modifier.size(42.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                        contentAlignment = Alignment.Center) {
                        SIcon(t.icon, p.blue2, 23.dp)
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(t.title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.sub, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
}

// ---------- shared tool widgets ----------
@Composable
fun ToolInput(label: String, value: String, onChange: (String) -> Unit,
              keyboard: KeyboardType = KeyboardType.Number, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.muted)
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
            .padding(horizontal = 14.dp, vertical = 13.dp)) {
            BasicTextField(value = value, onValueChange = onChange, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                textStyle = TextStyle(fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp, color = p.ink),
                modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ResultCard(title: String, lines: List<Pair<String, String>>) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.heroCard)
        .padding(17.dp)) {
        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
        Spacer(Modifier.height(10.dp))
        lines.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(k, fontFamily = Mukta, fontSize = 14.5.sp,
                    color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
                Text(v, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp, color = Color.White)
            }
        }
    }
}

fun fmtNp(v: Double, decimals: Int = 2): String =
    npDigits(String.format(Locale.US, "%,.${decimals}f", v))

// ---------- Date converter ----------
@Composable
fun ConverterScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var modeBsToAd by remember { mutableStateOf(true) }
    val todayBsDate = remember { todayBs() }
    var y by remember { mutableStateOf(todayBsDate.year.toString()) }
    var m by remember { mutableStateOf(todayBsDate.month.toString()) }
    var d by remember { mutableStateOf(todayBsDate.day.toString()) }
    val yi = y.toIntOrNull(); val mi = m.toIntOrNull(); val di = d.toIntOrNull()
    val result: List<Pair<String, String>>? = remember(modeBsToAd, yi, mi, di) {
        if (yi == null || mi == null || di == null || mi !in 1..12 || di !in 1..32) null
        else if (modeBsToAd) {
            if (di > bsMonthLength(yi, mi)) null
            else {
                val ad = bsToAd(BsDate(yi, mi, di))
                listOf("नेपाली मिति" to BsDate(yi, mi, di).formatNp(),
                    "English मिति" to npDigits(adDateLine(ad)),
                    "बार" to weekdayNp(ad))
            }
        } else {
            try {
                val ad = LocalDate.of(yi, mi, di)
                val bs = adToBs(ad)
                listOf("English मिति" to npDigits(adDateLine(ad)),
                    "नेपाली मिति" to bs.formatNp(),
                    "बार" to weekdayNp(ad))
            } catch (_: Exception) { null }
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("मिति Converter", "DATE CONVERTER", onBack)
        LazyColumn(state = state.listState("converter"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(true to "BS → AD", false to "AD → BS").forEach { (mode, label) ->
                        val active = modeBsToAd == mode
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (active) SamacharColors.Blue else Color.Transparent)
                            .pressClickable {
                                modeBsToAd = mode
                                if (mode) { y = todayBsDate.year.toString(); m = todayBsDate.month.toString(); d = todayBsDate.day.toString() }
                                else { val t = LocalDate.now(); y = t.year.toString(); m = t.monthValue.toString(); d = t.dayOfMonth.toString() }
                            }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp, color = if (active) Color.White else p.ink)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput(if (modeBsToAd) "साल (BS)" else "Year (AD)", y, { y = it.filter { c -> c.isDigit() }.take(4) }, modifier = Modifier.weight(1.2f))
                    ToolInput(if (modeBsToAd) "महिना" else "Month", m, { m = it.filter { c -> c.isDigit() }.take(2) }, modifier = Modifier.weight(1f))
                    ToolInput(if (modeBsToAd) "गते" else "Day", d, { d = it.filter { c -> c.isDigit() }.take(2) }, modifier = Modifier.weight(1f))
                }
                if (modeBsToAd && mi != null && mi in 1..12) {
                    Spacer(Modifier.height(8.dp))
                    Text("${BS_MONTHS[mi - 1]} महिना • यस महिनामा ${npNum(bsMonthLength(yi ?: todayBsDate.year, mi))} दिन",
                        fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                }
                Spacer(Modifier.height(18.dp))
                if (result != null) ResultCard("नतिजा", result)
                else Text("मिति मिलेन — साल/महिना/गते जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
                Spacer(Modifier.height(14.dp))
                Text("आज: ${todayBsDate.formatNp()} वि.सं. • ${npDigits(adDateLine())}",
                    fontFamily = Mukta, fontWeight = FontWeight.Bold, color = p.blue2)
            }
        }
    }
}

// ---------- Age ----------
@Composable
fun AgeScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var bsMode by remember { mutableStateOf(true) }
    var y by remember { mutableStateOf("2050") }
    var m by remember { mutableStateOf("1") }
    var d by remember { mutableStateOf("1") }
    val dob: LocalDate? = remember(bsMode, y, m, d) {
        val yi = y.toIntOrNull(); val mi = m.toIntOrNull(); val di = d.toIntOrNull()
        if (yi == null || mi == null || di == null || mi !in 1..12) null
        else if (bsMode) {
            if (di !in 1..bsMonthLength(yi, mi)) null else bsToAd(BsDate(yi, mi, di))
        } else try { LocalDate.of(yi, mi, di) } catch (_: Exception) { null }
    }
    val age = dob?.let { Tools.age(it) }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("उमेर Calculator", "AGE CALCULATOR", onBack)
        LazyColumn(state = state.listState("age"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(true to "जन्ममिति BS मा", false to "जन्ममिति AD मा").forEach { (mode, label) ->
                        val active = bsMode == mode
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (active) SamacharColors.Blue else Color.Transparent)
                            .pressClickable { bsMode = mode }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center) {
                            Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp, color = if (active) Color.White else p.ink)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("साल", y, { y = it.filter { c -> c.isDigit() }.take(4) }, modifier = Modifier.weight(1.2f))
                    ToolInput("महिना", m, { m = it.filter { c -> c.isDigit() }.take(2) }, modifier = Modifier.weight(1f))
                    ToolInput("गते", d, { d = it.filter { c -> c.isDigit() }.take(2) }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
                if (dob != null && age != null) {
                    ResultCard("तपाईंको उमेर", listOf(
                        "उमेर" to "${npNum(age.years)} वर्ष ${npNum(age.months)} महिना ${npNum(age.days)} दिन",
                        "जम्मा दिन" to "${npGrouped(age.totalDays.toDouble())} दिन",
                        "जन्ममिति (BS)" to adToBs(dob).formatNp(),
                        "जन्ममिति (AD)" to npDigits(adDateLine(dob)),
                        "जन्मेको बार" to weekdayNp(dob),
                    ))
                } else {
                    Text("जन्ममिति मिलेन — जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
                }
            }
        }
    }
}

// ---------- Land ----------
@Composable
fun LandScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var hill by remember { mutableStateOf(true) }
    var a by remember { mutableStateOf("1") }   // ropani / bigha
    var b by remember { mutableStateOf("0") }   // aana / kattha
    var c by remember { mutableStateOf("0") }   // paisa / dhur
    var d by remember { mutableStateOf("0") }   // daam
    val sqFt = remember(hill, a, b, c, d) {
        val av = a.toDoubleOrNull() ?: 0.0; val bv = b.toDoubleOrNull() ?: 0.0
        val cv = c.toDoubleOrNull() ?: 0.0; val dv = d.toDoubleOrNull() ?: 0.0
        if (hill) Tools.hillToSqFt(av, bv, cv, dv) else Tools.teraiToSqFt(av, bv, cv)
    }
    val r = Tools.landFromSqFt(sqFt)
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("जग्गा नाप Converter", "LAND CONVERTER", onBack)
        LazyColumn(state = state.listState("land"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(true to "पहाड (रोपनी)", false to "तराई (बिघा)").forEach { (mode, label) ->
                        val active = hill == mode
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (active) SamacharColors.Blue else Color.Transparent)
                            .pressClickable { hill = mode }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center) {
                            Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp, color = if (active) Color.White else p.ink)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput(if (hill) "रोपनी" else "बिघा", a,
                        { a = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput(if (hill) "आना" else "कट्ठा", b,
                        { b = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput(if (hill) "पैसा" else "धुर", c,
                        { c = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    if (hill) ToolInput("दाम", d,
                        { d = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
                ResultCard("नतिजा", listOf(
                    "वर्ग फिट" to "${fmtNp(r.sqFt)} sq ft",
                    "वर्ग मिटर" to "${fmtNp(r.sqM)} sq m",
                    "रोपनी प्रणाली" to "${fmtNp(r.ropani, 4)} रोपनी (${fmtNp(r.aana, 2)} आना)",
                    "बिघा प्रणाली" to "${fmtNp(r.bigha, 4)} बिघा (${fmtNp(r.kattha, 2)} कट्ठा, ${fmtNp(r.dhur, 1)} धुर)",
                ))
                Spacer(Modifier.height(12.dp))
                Text("१ रोपनी = १६ आना = ५,४७६ वर्ग फिट • १ बिघा = २० कट्ठा = ७२,९०० वर्ग फिट",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

// ---------- EMI ----------
@Composable
fun EmiScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var principal by remember { mutableStateOf("1000000") }
    var rate by remember { mutableStateOf("10") }
    var years by remember { mutableStateOf("5") }
    val result = remember(principal, rate, years) {
        Tools.emi(principal.toDoubleOrNull() ?: 0.0, rate.toDoubleOrNull() ?: -1.0,
            years.toDoubleOrNull() ?: 0.0)
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("EMI Calculator", "LOAN EMI", onBack)
        LazyColumn(state = state.listState("emi"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                ToolInput("ऋण रकम (रु)", principal,
                    { principal = it.filter { c -> c.isDigit() || c == '.' } }, KeyboardType.Decimal)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("वार्षिक ब्याजदर (%)", rate,
                        { rate = it.filter { c -> c.isDigit() || c == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("अवधि (वर्ष)", years,
                        { years = it.filter { c -> c.isDigit() || c == '.' } },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
                if (result != null) {
                    ResultCard("मासिक किस्ता (EMI)", listOf(
                        "हरेक महिना" to "रु ${npGrouped(result.monthly, 2)}",
                        "जम्मा तिर्ने" to "रु ${npGrouped(result.totalPaid, 2)}",
                        "जम्मा ब्याज" to "रु ${npGrouped(result.totalInterest, 2)}",
                    ))
                } else Text("रकम/दर/अवधि जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
                Spacer(Modifier.height(12.dp))
                Text("घट्दो साँवा (reducing balance) हिसाब। बैंकको शुल्क/बीमा समावेश छैन।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

// ---------- Preeti ----------
@Composable
fun PreetiScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    val output = remember(input) { Preeti.toUnicode(input) }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("Preeti → Unicode", "PREETI CONVERTER", onBack)
        LazyColumn(state = state.listState("preeti"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("Preeti font मा लेखिएको text यहाँ paste गर्नुहोस्, Unicode मा बदलिन्छ।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 130.dp).clip(RoundedCornerShape(14.dp))
                    .background(p.soft).padding(14.dp)) {
                    if (input.isEmpty()) Text("g]kfn ;/sf/ …", fontFamily = Mukta,
                        fontSize = 16.sp, color = p.muted)
                    BasicTextField(value = input, onValueChange = { input = it },
                        textStyle = TextStyle(fontFamily = Mukta, fontSize = 16.sp, color = p.ink),
                        modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(14.dp))
                SectionHead("Unicode नतिजा")
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 130.dp).clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, p.line, RoundedCornerShape(14.dp)).background(p.card)
                    .padding(14.dp)) {
                    Text(output.ifBlank { "—" }, fontFamily = Mukta, fontSize = 17.sp,
                        lineHeight = 27.sp, color = p.ink)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(SamacharColors.Red)
                        .pressClickable {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("unicode", output))
                            state.toast = "Unicode text copy भयो"
                        }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text("Copy गर्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            color = Color.White)
                    }
                    Box(Modifier.weight(1f).glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { input = "" }.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center) {
                        Text("Clear", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, color = p.ink)
                    }
                }
            }
        }
    }
}

// ---------- Emergency / embassy ----------
@Composable
fun EmergencyScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("Emergency नम्बर", "EMERGENCY", onBack)
        LazyColumn(state = state.listState("emergency"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            EmergencyData.GROUPS.forEach { (title, entries) ->
                item {
                    SectionHead(title)
                    Spacer(Modifier.height(10.dp))
                }
                items(entries) { e ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                        
                        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                        .pressClickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_DIAL,
                                    Uri.parse("tel:${e.number.replace(" ", "")}")))
                            } catch (_: Exception) { }
                        }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                            .background(SamacharColors.BadgeSoft), contentAlignment = Alignment.Center) {
                            SIcon(IconKind.PHONE, SamacharColors.Red, 21.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp, color = p.ink)
                            Text(e.note, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                        Text(npDigits(e.number), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp, color = p.blue2)
                    }
                }
                item { Spacer(Modifier.height(14.dp)) }
            }
            item {
                Text(EmergencyData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
            }
        }
    }
}

// ---------- District weather ----------
val DISTRICTS = listOf(
    Triple("काठमाडौं", 27.7172, 85.3240), Triple("पोखरा", 28.2096, 83.9856),
    Triple("विराटनगर", 26.4525, 87.2718), Triple("धरान", 26.8124, 87.2839),
    Triple("जनकपुर", 26.7271, 85.9264), Triple("वीरगन्ज", 27.0104, 84.8804),
    Triple("भरतपुर (चितवन)", 27.6833, 84.4333), Triple("हेटौंडा", 27.4284, 85.0322),
    Triple("बुटवल", 27.7006, 83.4484), Triple("भैरहवा", 27.5068, 83.4194),
    Triple("नेपालगन्ज", 28.0500, 81.6167), Triple("धनगढी", 28.6833, 80.6000),
    Triple("सुर्खेत", 28.6000, 81.6167), Triple("दाङ (घोराही)", 28.0333, 82.4833),
    Triple("इलाम", 26.9086, 87.9236), Triple("जुम्ला", 29.2742, 82.1838),
    Triple("मुस्ताङ (जोमसोम)", 28.7833, 83.7333), Triple("लुम्बिनी", 27.4833, 83.2833),
    Triple("दुबई", 25.2048, 55.2708), Triple("दोहा (कतार)", 25.2854, 51.5310),
    Triple("रियाद (साउदी)", 24.7136, 46.6753), Triple("क्वालालम्पुर", 3.1390, 101.6869),
)

@Composable
fun WeatherScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(
        DISTRICTS.firstOrNull { it.first == state.prefs.weatherPlace } ?: DISTRICTS[0]) }
    var weather by remember { mutableStateOf<Repository.Weather?>(null) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(selected) {
        loading = true
        weather = Repository.fetchWeather(selected.second, selected.third)
            ?: if (selected.first == "काठमाडौं") KeyDataCache.loadWeather(state.prefs) else null
        if (weather != null && selected.first == "काठमाडौं")
            KeyDataCache.saveWeather(state.prefs, weather)
        loading = false
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("मौसम", "WEATHER", onBack)
        LazyColumn(state = state.listState("weather"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.heroCard)
                    .padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(selected.first, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(when {
                        loading -> "लोड हुँदैछ…"
                        weather != null -> "${npDigits(String.format(Locale.US, "%.0f", weather!!.tempC))}°C"
                        else -> "मौसम लोड हुन सकेन"
                    }, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 42.sp, color = Color.White)
                    if (weather != null) Text(Repository.weatherLabelNp(weather!!.code),
                        fontFamily = Mukta, fontSize = 15.sp, color = Color.White.copy(alpha = 0.88f))
                    Text("स्रोत: Open-Meteo • " +
                        OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "weather")),
                        fontFamily = Mukta, fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f))
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .pressClickable { onRefresh() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)) {
                        Text(if (state.refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = Color.White)
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionHead("ठाउँ छान्नुहोस्")
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DISTRICTS.forEach { d ->
                        CategoryChip(d.first, d == selected) {
                            selected = d; state.prefs.weatherPlace = d.first
                        }
                    }
                }
            }
        }
    }
}

// ---------- Gold / silver / fx detail ----------
@Composable
fun GoldFxScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("सुन / चाँदी / दर", "GOLD & FX", onBack)
        LazyColumn(state = state.listState("goldfx"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "gold")),
                        fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                        modifier = Modifier.weight(1f))
                    Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { onRefresh() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(if (state.refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = p.blue2)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ResultCard("आजको भाउ (प्रति तोला)", listOf(
                    "सुन (Hallmark)" to (state.gold?.let { "रु ${npGrouped(it.perTola)}" } ?: "लोड हुँदैछ…"),
                    "सुन परिवर्तन" to (state.gold?.let {
                        val sign = if (it.changePct >= 0) "+" else "−"
                        "$sign${npDigits(String.format(Locale.US, "%.2f", kotlin.math.abs(it.changePct)))}%"
                    } ?: "—"),
                    "चाँदी" to (state.gold?.takeIf { it.silverPerTola > 0 }
                        ?.let { "रु ${npGrouped(it.silverPerTola)}" } ?: "—"),
                ))
                Spacer(Modifier.height(8.dp))
                Text("स्रोत: Hamro Patro दैनिक दर", fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                Spacer(Modifier.height(20.dp))
                SectionHead("विनिमय दर (नेपाल राष्ट्र बैंक)")
                Spacer(Modifier.height(12.dp))
                if (state.fx.isEmpty()) Text("दर लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
            }
            items(state.fx, key = { it.code }) { fx ->
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                        contentAlignment = Alignment.Center) {
                        Text(fx.code.take(2), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp, color = p.blue2)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(fx.nameNp, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp, color = p.ink)
                        Text("१ ${fx.code} • ${npDigits(fx.date)}", fontFamily = Mukta,
                            fontSize = 12.5.sp, color = p.muted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("रु ${npGrouped(fx.perUnitBuy, 2)}", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp, color = p.green)
                        Text("बिक्री रु ${npGrouped(fx.sell / fx.unit, 2)}", fontFamily = Mukta,
                            fontSize = 12.sp, color = p.muted)
                    }
                }
            }
        }
    }
}
