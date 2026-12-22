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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*

/** Generic verified-directory UI (v1.2.0): search + filter chips +
 *  tap-to-call/email/map/link cards. Data in DirectoryData (official
 *  sources, date-labelled). Numbers sanitized before dial intent. */

fun dial(context: android.content.Context, number: String) {
    val clean = number.filter { it.isDigit() || it == '+' }
    if (clean.length < 3) return
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    } catch (_: Exception) { }
}

fun mailTo(context: android.content.Context, email: String) {
    if (!email.contains("@") || email.contains(" ")) return
    try {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
    } catch (_: Exception) { }
}

fun mapTo(context: android.content.Context, query: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW,
            Uri.parse("geo:0,0?q=" + Uri.encode(query))))
    } catch (_: Exception) {
        openOriginal(context, "https://www.google.com/maps/search/" + Uri.encode(query))
    }
}

@Composable
fun DirectorySearch(query: String, hint: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(p.soft)
        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        SIcon(IconKind.SEARCH, p.muted, 19.dp)
        Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, fontFamily = Mukta, fontSize = 15.sp, color = p.muted)
            BasicTextField(value = query, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                modifier = Modifier.fillMaxWidth())
        }
        if (query.isNotEmpty())
            Box(Modifier.clickable { onChange("") }) { SIcon(IconKind.X, p.muted, 18.dp) }
    }
}

@Composable
fun DirEntryCard(e: DirectoryData.Entry) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        .border(1.5.dp, p.line, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(p.card).padding(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(e.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp, lineHeight = 22.sp, color = p.ink)
                if (e.sub.isNotBlank()) Text(e.sub, fontFamily = Mukta, fontSize = 13.sp,
                    lineHeight = 19.sp, color = p.muted)
                if (e.address.isNotBlank()) Text("📍 ${e.address}", fontFamily = Mukta,
                    fontSize = 13.sp, color = p.muted)
                if (e.hours.isNotBlank()) Text("🕐 ${e.hours}", fontFamily = Mukta,
                    fontSize = 13.sp, color = p.muted)
            }
            if (e.badge.isNotBlank()) {
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(SamacharColors.BadgeSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp)) {
                    Text(e.badge, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp, color = SamacharColors.Red)
                }
            }
        }
        val actions = buildList {
            if (e.phone.isNotBlank()) add("📞 ${npDigits(e.phone)}" to { dial(context, e.phone) })
            if (e.email.isNotBlank()) add("✉️ Email" to { mailTo(context, e.email) })
            if (e.address.isNotBlank()) add("🗺️ Map" to { mapTo(context, e.name + " " + e.address) })
            if (e.url.isNotBlank()) add("🌐 Website" to { openOriginal(context, e.url) })
        }
        if (actions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.forEach { (label, act) ->
                    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(p.soft)
                        .clickable { act() }.padding(horizontal = 13.dp, vertical = 7.dp)) {
                        Text(label, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = p.blue2, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun InfoCard(title: String, body: String) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        .border(1.5.dp, p.line, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(p.card).padding(14.dp)) {
        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 15.5.sp, color = p.ink)
        Spacer(Modifier.height(5.dp))
        Text(body, fontFamily = Mukta, fontSize = 14.sp, lineHeight = 21.5.sp, color = p.muted)
    }
}

/**
 * One directory screen: intro, optional info cards, filter chips
 * (country/district/category), search, grouped entries, source note.
 */
@Composable
fun DirectoryScreen(
    state: AppState, titleNp: String, subEn: String, listKey: String,
    intro: String, info: List<Pair<String, String>>,
    groups: List<DirectoryData.Group>, sourceNote: String,
    onBack: () -> Unit, extra: @Composable (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("सबै") }
    val filters = remember(groups) { listOf("सबै") + groups.map { it.title } }
    val q = query.trim()
    Column(Modifier.fillMaxSize()) {
        SubBar(titleNp, subEn, onBack)
        LazyColumn(state = state.listState(listKey),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp)) {
            item {
                if (intro.isNotBlank()) {
                    Text(intro, fontFamily = Mukta, fontSize = 14.sp, lineHeight = 21.sp,
                        color = p.muted)
                    Spacer(Modifier.height(14.dp))
                }
                info.forEach { (t, b) -> InfoCard(t, b) }
                if (info.isNotEmpty()) Spacer(Modifier.height(6.dp))
                extra?.invoke()
                DirectorySearch(query, "खोज्नुहोस्…") { query = it }
                Spacer(Modifier.height(12.dp))
                if (filters.size > 2) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filters.forEach { f ->
                            CategoryChip(f, f == filter) { filter = f }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
            val visibleGroups = groups
                .filter { filter == "सबै" || it.title == filter }
                .map { g -> g.copy(entries = if (q.isBlank()) g.entries else g.entries.filter {
                    it.name.contains(q, true) || it.sub.contains(q, true) ||
                        it.address.contains(q, true) || it.phone.contains(q)
                }) }
                .filter { it.entries.isNotEmpty() }
            if (visibleGroups.isEmpty()) {
                item {
                    Text("भेटिएन — अर्को शब्दले खोज्नुहोस्।", fontFamily = Mukta, color = p.muted)
                }
            }
            visibleGroups.forEach { g ->
                item {
                    SectionHead(g.title)
                    Spacer(Modifier.height(10.dp))
                }
                items(g.entries.withIndex().toList(),
                    key = { g.title + "_" + it.index + "_" + it.value.name }) { (_, e) ->
                    DirEntryCard(e)
                }
                item { Spacer(Modifier.height(10.dp)) }
            }
            item {
                Text(sourceNote, fontFamily = Mukta, fontSize = 12.sp, lineHeight = 18.sp,
                    color = p.muted)
            }
        }
    }
}

// ---------- concrete screens (data from DirectoryData) ----------

@Composable
fun EmergencyAbroadScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "विदेश Emergency नम्बर", "EMERGENCY ABROAD", "emergency-abroad",
    "विदेशमा आपत् परे पहिले local emergency नम्बर, त्यसपछि नेपाली दूतावास/श्रम " +
        "helpline मा फोन गर्नुहोस्। आफ्नो देश छानेर हेर्नुहोस्।",
    emptyList(), DirectoryData.EMERGENCY_ABROAD, DirectoryData.EMERGENCY_ABROAD_NOTE, onBack,
)

@Composable
fun NepalEmergencyScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "नेपाल Emergency Directory", "NEPAL EMERGENCY", "nepal-emergency",
    "अस्पताल, ambulance, helicopter ambulance र आपत्कालीन नम्बर — ठाउँ अनुसार " +
        "खोजेर सिधै call गर्नुहोस्।",
    emptyList(), DirectoryData.NEPAL_EMERGENCY, DirectoryData.NEPAL_EMERGENCY_NOTE, onBack,
)

@Composable
fun GovOfficesScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "सरकारी कार्यालय", "GOVERNMENT OFFICES", "govoffices",
    "कुन कार्यालयले के काम गर्छ, कहाँ छ, contact र खुल्ने समय — pardesi लाई " +
        "काम लाग्ने कार्यालय पहिले।",
    emptyList(), DirectoryData.GOV_OFFICES, DirectoryData.GOV_OFFICES_NOTE, onBack,
)

@Composable
fun SchemesScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "सरकारी योजना", "GOVERNMENT SCHEMES", "schemes",
    "विदेशमा काम गर्ने नेपालीका लागि नेपाल सरकारका योजना — के हो, कसले पाउँछ, " +
        "कसरी apply गर्ने।",
    DirectoryData.SCHEMES_INFO, DirectoryData.SCHEMES, DirectoryData.SCHEMES_NOTE, onBack,
)

@Composable
fun HealthInsuranceScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "स्वास्थ्य बीमा", "HEALTH INSURANCE", "health-insurance",
    "नेपाल सरकारको स्वास्थ्य बीमा — premium, coverage, दर्ता/renew र परिवारका लागि।",
    DirectoryData.HEALTH_INSURANCE_INFO, DirectoryData.HEALTH_INSURANCE_LINKS,
    DirectoryData.HEALTH_INSURANCE_NOTE, onBack,
)

@Composable
fun CustomsScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "भन्सार नियम", "CUSTOMS RULES", "customs",
    "नेपाल जाँदा श्रमिकले लान मिल्ने वस्तु, सुन, mobile, TV/laptop, नगद र कर — " +
        "भन्सार विभागको नियम अनुसार।",
    DirectoryData.CUSTOMS_INFO, DirectoryData.CUSTOMS_LINKS,
    DirectoryData.CUSTOMS_NOTE, onBack,
)

@Composable
fun ShramScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var news by remember { mutableStateOf<List<NewsItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        news = state.news.filter {
            val hay = it.title + " " + it.summary
            listOf("श्रम", "वैदेशिक रोजगार", "रोजगार विभाग", "श्रमिक").any { k -> hay.contains(k) }
        }.take(15)
        loading = false
    }
    DirectoryScreen(
        state, "श्रम / वैदेशिक रोजगार", "SHRAM / FOREIGN EMPLOYMENT", "shram",
        "श्रम स्वीकृति process, चाहिने document, fee, online apply/status र " +
            "श्रम सम्बन्धी ताजा समाचार।",
        DirectoryData.SHRAM_INFO, DirectoryData.SHRAM_LINKS,
        DirectoryData.SHRAM_NOTE, onBack,
        extra = {
            SectionHead("श्रम सम्बन्धी ताजा समाचार")
            Spacer(Modifier.height(6.dp))
            when {
                loading -> Text("लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                news.isEmpty() -> Text(
                    "अहिले श्रम समाचार भेटिएन — गृह page refresh गरेपछि फेरि हेर्नुहोस्।",
                    fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                else -> news.forEach { item ->
                    NewsRow(item) { state.openArticle(item) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                }
            }
            Spacer(Modifier.height(16.dp))
        },
    )
}

@Composable
fun LeadersScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "नेता / जनप्रतिनिधि", "LEADERS", "leaders",
    "प्रधानमन्त्री, मन्त्री र सांसद — सार्वजनिक आधिकारिक जानकारी मात्र, " +
        "व्यक्तिगत नम्बर छैन। नाम/दल/पदले खोज्नुहोस्।",
    emptyList(), DirectoryData.LEADERS, DirectoryData.LEADERS_NOTE, onBack,
)

@Composable
fun ConstitutionScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "नेपालको संविधान", "CONSTITUTION", "constitution",
    "भाग अनुसार संविधानको सूची र आधिकारिक PDF — खोजेर पढ्नुहोस्।",
    DirectoryData.CONSTITUTION_INFO, DirectoryData.CONSTITUTION,
    DirectoryData.CONSTITUTION_NOTE, onBack,
)

@Composable
fun LawScreen(state: AppState, onBack: () -> Unit) = DirectoryScreen(
    state, "कानुन र ट्राफिक नियम", "LAW & TRAFFIC", "law",
    "दैनिक काम लाग्ने कानुन: ट्राफिक जरिवाना, licence, नागरिकता, जग्गा, उपभोक्ता अधिकार।",
    DirectoryData.LAW_INFO, DirectoryData.LAW, DirectoryData.LAW_NOTE, onBack,
)
