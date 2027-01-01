@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arybishal.samachar.ui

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.BuildConfig
import com.arybishal.samachar.data.*
import com.arybishal.samachar.work.Notify
import java.util.Locale
import kotlinx.coroutines.launch

data class RashiInfo(val name: String, val symbol: String, val letters: String)
val RASHIS = listOf(
    RashiInfo("मेष", "♈", "चु, चे, चो, ला, लि, लु, ले, लो, अ"),
    RashiInfo("वृष", "♉", "इ, उ, ए, ओ, बा, बि, बु, बे, बो"),
    RashiInfo("मिथुन", "♊", "का, कि, कु, घ, ङ, छ, के, को, ह"),
    RashiInfo("कर्कट", "♋", "हि, हु, हे, हो, डा, डि, डु, डे, डो"),
    RashiInfo("सिंह", "♌", "मा, मि, मु, मे, मो, टा, टि, टु, टे"),
    RashiInfo("कन्या", "♍", "टो, पा, पि, पु, ष, ण, ठ, पे, पो"),
    RashiInfo("तुला", "♎", "रा, रि, रु, रे, रो, ता, ति, तु, ते"),
    RashiInfo("वृश्चिक", "♏", "तो, ना, नि, नु, ने, नो, या, यि, यु"),
    RashiInfo("धनु", "♐", "ये, यो, भा, भि, भु, धा, फा, ढा, भे"),
    RashiInfo("मकर", "♑", "भो, जा, जि, जु, जे, जो, खा, खि, खु"),
    RashiInfo("कुम्भ", "♒", "गु, गे, गो, सा, सि, सु, से, सो, द"),
    RashiInfo("मीन", "♓", "दि, दु, थ, झ, ञ, दे, दो, चा, चि"),
)

@Composable
fun RashifalScreen(state: AppState, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    var selected by remember { mutableStateOf(if (state.prefs.myRashi >= 0) state.prefs.myRashi else 0) }
    var myRashi by remember { mutableStateOf(state.prefs.myRashi) }
    var pushOn by remember { mutableStateOf(state.prefs.rashifalPush) }
    val bs = remember { todayBs() }
    val rashi = RASHIS[selected]
    val detail = state.rashifal?.byRashi?.get(rashi.name)

    Column(Modifier.fillMaxSize().imePadding()) {
        AppBar(state, "राशिफल", "RASHIFAL")
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = state.refreshing, onRefresh = onRefresh,
            modifier = Modifier.weight(1f)) {
        LazyColumn(state = state.listState("rashifal"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                // blue hero
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.heroCard)) {
                    Box(Modifier.align(Alignment.CenterEnd).offset(x = 26.dp).alpha(0.14f)) {
                        SIcon(IconKind.SUN, Color.White, 150.dp)
                    }
                    Column(Modifier.padding(18.dp)) {
                        Text("आजको राशिफल", fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp, color = Color.White)
                        Text("${weekdayNp()}, ${bs.formatNp()} वि.सं.", fontFamily = Mukta,
                            fontSize = 14.sp, color = Color.White.copy(alpha = 0.85f))
                        state.rashifal?.tithi?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontFamily = Mukta, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "rashifal")),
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
                // 4-col grid
                RASHIS.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { r ->
                            val idx = RASHIS.indexOf(r)
                            val isSel = idx == selected
                            Box(Modifier.weight(1f).heightIn(min = 82.dp)
                                .glassTint(RoundedCornerShape(16.dp), GlassTokens.ChipAlpha, base = p.soft)
                                .then(if (isSel) Modifier.border(2.dp, SamacharColors.Red, RoundedCornerShape(16.dp)) else Modifier)
                                .pressClickable { selected = idx }
                                .padding(vertical = 10.dp, horizontal = 4.dp)) {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(r.symbol, fontSize = 26.sp, color = p.blue2)
                                    Text(r.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp, color = p.ink)
                                    Text(r.letters.substringBefore(","), fontFamily = Mukta,
                                        fontSize = 10.5.sp, color = p.muted)
                                }
                                if (idx == myRashi) {
                                    Box(Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(bottomStart = 9.dp))
                                        .background(SamacharColors.Red).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                        Text("मेरो राशि", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.5.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                }
                Spacer(Modifier.height(8.dp))
                // detail card
                Column(Modifier.fillMaxWidth()
                    
                    .glassTint(RoundedCornerShape(20.dp), GlassTokens.CardAlpha).padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).glassTint(RoundedCornerShape(17.dp), GlassTokens.ChipAlpha, base = p.soft),
                            contentAlignment = Alignment.Center) {
                            Text(rashi.symbol, fontSize = 30.sp, color = p.blue2)
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${rashi.name} राशि", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp, color = p.ink)
                            Text(rashi.letters, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    when {
                        state.rashifalLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SamacharColors.Red, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("आजको राशिफल लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                        }
                        detail != null -> Text(detail, fontFamily = Mukta, fontSize = 15.5.sp,
                            lineHeight = 27.sp, color = p.ink)
                        else -> Text("आजको राशिफल अहिले लोड हुन सकेन। इन्टरनेट जाँच गरेर पछि फेरि खोल्नुहोस्।",
                            fontFamily = Mukta, fontSize = 15.sp, color = p.muted)
                    }
                    if (detail != null) {
                        Spacer(Modifier.height(13.dp))
                        Text("स्रोत: खबरहब • ज्योतिष पण्डित सूर्यनाथ लुइटेल", fontFamily = Mukta,
                            fontSize = 12.5.sp, color = p.muted)
                    }
                    Spacer(Modifier.height(15.dp))
                    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (selected == myRashi) p.soft else SamacharColors.Blue)
                        .pressClickable {
                            myRashi = selected; state.prefs.myRashi = selected
                            state.toast = "${rashi.name} तपाईंको राशि तोकियो"
                        }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text(if (selected == myRashi) "यो तपाईंको राशि हो ✓" else "यो मेरो राशि हो",
                            fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp,
                            color = if (selected == myRashi) p.blue else Color.White)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(16.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("बिहान ७ बजे राशिफल सूचना", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.ink)
                        Text("हरेक बिहान आफ्नो राशिको फल फोनमा पाउनुहोस्", fontFamily = Mukta,
                            fontSize = 13.sp, color = p.muted)
                    }
                    SamacharSwitch(pushOn) {
                        pushOn = it; state.prefs.rashifalPush = it
                        state.toast = if (it) "राशिफल सूचना खोलियो" else "राशिफल सूचना बन्द गरियो"
                    }
                }
            }
        }
        }
    }
}

// ================= Pardesh =================
@Composable
fun PardeshScreen(state: AppState, onBack: (() -> Unit)? = null, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    var code by remember { mutableStateOf("AED") }
    var amount by remember { mutableStateOf("1000") }
    val rate = state.fx.firstOrNull { it.code == code }
    val amountVal = amount.toDoubleOrNull() ?: 0.0
    val result = (rate?.perUnitBuy ?: 0.0) * amountVal
    val pardeshNews = state.news.filter { it.category == "परदेश" }.take(10)

    Column(Modifier.fillMaxSize().imePadding()) {
        if (onBack != null) SubBar("परदेश", "PARDESH", onBack) else AppBar(state, "परदेश", "PARDESH")
        LazyColumn(state = state.listState("pardesh"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                // blue fx calculator card
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.heroCard)
                    .padding(18.dp)) {
                    Text("विनिमय दर क्यालकुलेटर", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp, color = Color.White)
                    Text("नेपाल राष्ट्र बैंकको आजको खरिद दरअनुसार", fontFamily = Mukta, fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Repository.FX_CODES.forEach { c ->
                            val active = c == code
                            Box(Modifier.clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.16f))
                                .pressClickable { code = c }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(c, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                                    color = if (active) SamacharColors.Blue else Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(13.dp))
                        .background(Color.White).padding(horizontal = 15.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = amount,
                            onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' }.take(12) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp, color = SamacharColors.Ink),
                            modifier = Modifier.weight(1f),
                        )
                        Text(code, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp, color = SamacharColors.Muted)
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f)).padding(15.dp)) {
                        Text("नेपाली रुपैयाँमा", fontFamily = Mukta, fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.8f))
                        Text(if (rate != null) "रु ${npGrouped(result, 2)}" else "दर लोड हुँदैछ…",
                            fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, color = Color.White)
                        if (rate != null) {
                            Text("१ $code = रु ${npGrouped(rate.perUnitBuy, 2)} • दर मिति: ${npDigits(rate.date)}",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionHead("आजको विनिमय दर")
                Spacer(Modifier.height(12.dp))
                if (state.fx.isEmpty()) {
                    Text("विनिमय दर लोड हुँदैछ… इन्टरनेट भएपछि देखिन्छ।", fontFamily = Mukta, color = p.muted)
                    Spacer(Modifier.height(10.dp))
                }
            }
            items(state.fx.filter { it.code in Repository.FX_CODES + listOf("EUR", "GBP", "AUD") },
                key = { it.code }) { fx ->
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                    .pressClickable { if (fx.code in Repository.FX_CODES) code = fx.code }
                    .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                        contentAlignment = Alignment.Center) {
                        Text(fx.code.take(2), fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp, color = p.blue2)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(fx.nameNp, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp, color = p.ink)
                        Text("१ ${fx.code} को खरिद दर", fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("रु ${npGrouped(fx.perUnitBuy, 2)}", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.green)
                        Text("बिक्री रु ${npGrouped(fx.sell / fx.unit, 2)}", fontFamily = Mukta,
                            fontSize = 12.sp, color = p.muted)
                    }
                }
            }
            item {
                Text("स्रोत: नेपाल राष्ट्र बैंक (आधिकारिक विनिमय दर)", fontFamily = Mukta,
                    fontSize = 12.5.sp, color = p.muted)
                Spacer(Modifier.height(20.dp))
                SectionHead("परदेश समाचार")
                Spacer(Modifier.height(4.dp))
                if (pardeshNews.isEmpty()) {
                    Text("परदेश समाचार लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                }
            }
            items(pardeshNews.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                NewsRow(item) { state.article = item }
            }
        }
    }
}

// ================= Saved =================
@Composable
fun SavedScreen(state: AppState, onBack: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().imePadding()) {
        if (onBack != null) SubBar("सुरक्षित", "SAVED", onBack) else AppBar(state, "सुरक्षित", "SAVED")
        if (state.bookmarks.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(84.dp).glassTint(CircleShape, GlassTokens.ChipAlpha, base = p.soft),
                    contentAlignment = Alignment.Center) {
                    SIcon(IconKind.BOOKMARK, p.blue2, 38.dp)
                }
                Spacer(Modifier.height(18.dp))
                Text("सुरक्षित समाचार छैन", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp, color = p.ink)
                Text("समाचार पढ्दा “सुरक्षित” थिच्नुहोस्, यहाँ अफलाइन पनि पढ्न मिल्छ।",
                    fontFamily = Mukta, fontSize = 14.5.sp, color = p.muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            LazyColumn(state = state.listState("saved"), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                item {
                    Text("${npNum(state.bookmarks.size)} वटा सुरक्षित समाचार", fontFamily = Mukta,
                        fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = p.muted)
                    Spacer(Modifier.height(6.dp))
                }
                items(state.bookmarks.withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, item) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { NewsRow(item) { state.article = item } }
                        Box(Modifier.glassTint(CircleShape, GlassTokens.ChipAlpha, base = p.soft).pressClickable {
                            state.prefs.toggleBookmark(item)
                            state.bookmarks = state.prefs.bookmarks()
                            state.toast = "सुरक्षितबाट हटाइयो"
                        }.padding(8.dp)) { SIcon(IconKind.X, p.muted, 16.dp) }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                }
            }
        }
    }
}

// ================= Settings =================
@Composable
fun SettingsScreen(state: AppState, onCheckUpdate: (Boolean) -> Unit, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var breaking by remember { mutableStateOf(state.prefs.breakingPush) }
    var digest by remember { mutableStateOf(state.prefs.digestPush) }
    var headlines by remember { mutableStateOf(state.prefs.headlinePush) }
    var headlineHours by remember { mutableStateOf(state.prefs.headlineIntervalHours) }
    var dailyCap by remember { mutableStateOf(state.prefs.notifyDailyCap) }
    var quiet by remember { mutableStateOf(state.prefs.quietHours) }
    var offline by remember { mutableStateOf(state.prefs.offlineCache) }
    var morning by remember { mutableStateOf(state.prefs.morningRefresh) }
    var pushCats by remember { mutableStateOf(state.prefs.pushCategories) }
    var sources by remember { mutableStateOf(state.prefs.enabledSources) }
    var fontSeg by remember { mutableStateOf(
        when { state.fontScale <= 16.5f -> 0; state.fontScale <= 18.5f -> 1; else -> 2 }) }

    Column(Modifier.fillMaxSize().imePadding()) {
        AppBar(state, "सेटिङ", "SETTINGS")
        LazyColumn(state = state.listState("settings"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            item {
                // v1.9.0 Liquid Glass — front-accessible controls (not buried)
                SectionHead("Liquid Glass")
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    SettingRow(IconKind.SUN, "Liquid Glass", "iPhone-जस्तो पारदर्शी glass design") {
                        SamacharSwitch(state.glassEnabled) {
                            state.glassEnabled = it; state.prefs.glassEnabled = it
                            state.toast = if (it) "Liquid Glass खोलियो" else "Liquid Glass बन्द — साधारण design"
                        }
                    }
                    if (state.glassEnabled) {
                        DividerLine()
                        Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                            Text("Glass गाढापन (intensity): ${npNum((state.glassIntensity * 100).toInt())}%",
                                fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp, color = p.ink)
                            Spacer(Modifier.height(8.dp))
                            Slider(value = state.glassIntensity,
                                onValueChange = { v ->
                                    state.glassIntensity = GlassLogic.clampIntensity(v)
                                    state.prefs.glassIntensity = state.glassIntensity
                                },
                                valueRange = GlassTokens.MinIntensity..GlassTokens.MaxIntensity,
                                colors = SliderDefaults.colors(thumbColor = SamacharColors.Red,
                                    activeTrackColor = SamacharColors.Red,
                                    inactiveTrackColor = p.line))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.4f to "हल्का", 1.0f to "सामान्य", 1.6f to "गाढा").forEach { (v, label) ->
                                    CategoryChip(label, kotlin.math.abs(state.glassIntensity - v) < 0.05f) {
                                        state.glassIntensity = v; state.prefs.glassIntensity = v
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("पुरानो फोन (Android 11 तल) मा glass साधारण पारदर्शी देखिन्छ।",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHead("बिहानको ताजा समाचार")
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    SettingRow(IconKind.CLOCK, "बिहान ७ बजे नयाँ समाचार (WiFi मात्र)",
                        "WiFi भए पुरानो हटेर पूरा नयाँ update; WiFi नभए पुरानो सुरक्षित रहन्छ") {
                        SamacharSwitch(morning) {
                            morning = it; state.prefs.morningRefresh = it
                            com.arybishal.samachar.work.MorningRefreshWorker
                                .schedule(context, state.prefs, replace = true)
                            state.toast = if (it) "बिहान ७ बजे WiFi update खोलियो"
                                else "बिहानको update बन्द गरियो"
                        }
                    }
                    if (state.prefs.morningLastStatus.isNotBlank()) {
                        DividerLine()
                        Text(state.prefs.morningLastStatus, fontFamily = Mukta,
                            fontSize = 12.5.sp, color = p.muted,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHead("सूचना (Push Notification)")
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    SettingRow(IconKind.BELL, "Breaking समाचार मात्र", "ठूलो समाचार हुँदा मात्र सूचना") {
                        SamacharSwitch(breaking) {
                            breaking = it; state.prefs.breakingPush = it
                            if (it) Notify.requestPermissionHint(context)
                            Notify.scheduleAll(context, state.prefs)
                            state.toast = if (it) "Breaking सूचना खोलियो" else "Breaking सूचना बन्द गरियो"
                        }
                    }
                    DividerLine()
                    SettingRow(IconKind.CLOCK, "बिहान ७ बजेको सारांश", "आजका मुख्य समाचार एकैचोटि") {
                        SamacharSwitch(digest) {
                            digest = it; state.prefs.digestPush = it
                            Notify.scheduleAll(context, state.prefs)
                            state.toast = if (it) "बिहानको सारांश खोलियो" else "बिहानको सारांश बन्द गरियो"
                        }
                    }
                    DividerLine()
                    SettingRow(IconKind.BELL, "मुख्य समाचार सूचना",
                        "हरेक ${npNum(headlineHours)} घण्टामा ५ समाचार, पूरा शीर्षक सहित") {
                        SamacharSwitch(headlines) {
                            headlines = it; state.prefs.headlinePush = it
                            if (it) Notify.requestPermissionHint(context)
                            Notify.scheduleAll(context, state.prefs)
                            state.toast = if (it) "मुख्य समाचार सूचना खोलियो" else "मुख्य समाचार सूचना बन्द गरियो"
                        }
                    }
                    if (headlines) {
                        Column(Modifier.padding(horizontal = 15.dp, vertical = 4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 3).forEach { h ->
                                    CategoryChip("हरेक ${npNum(h)} घण्टा", headlineHours == h) {
                                        headlineHours = h; state.prefs.headlineIntervalHours = h
                                        Notify.scheduleAll(context, state.prefs)
                                        state.toast = "हरेक ${npNum(h)} घण्टामा मुख्य समाचार सूचना आउँछ"
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    DividerLine()
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                        Text("दिनमा बढीमा कति समाचार सूचना?", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.ink)
                        Spacer(Modifier.height(4.dp))
                        Text("एकचोटि सूचना आएको समाचार फेरि कहिल्यै आउँदैन — नयाँ समाचार मात्र।",
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NotifyHistory.DAILY_CAP_OPTIONS.forEach { cap ->
                                CategoryChip(
                                    if (cap == 0) "सीमा छैन" else "दिनमा ${npNum(cap)}",
                                    dailyCap == cap) {
                                    dailyCap = cap; state.prefs.notifyDailyCap = cap
                                    state.toast = if (cap == 0) "दैनिक सीमा हटाइयो"
                                        else "दिनमा बढीमा ${npNum(cap)} समाचार सूचना"
                                }
                            }
                        }
                    }
                    DividerLine()
                    SettingRow(IconKind.MOON, "Quiet Hours", "राति १० – बिहान ६ सूचना नआउने") {
                        SamacharSwitch(quiet) {
                            quiet = it; state.prefs.quietHours = it
                            state.toast = if (it) "Quiet Hours खोलियो" else "Quiet Hours बन्द गरियो"
                        }
                    }
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                        Text("कुन विषयको सूचना पाउने?", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp, color = p.ink)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CATEGORIES.forEach { cat ->
                                CategoryChip(cat, cat in pushCats) {
                                    pushCats = if (cat in pushCats) pushCats - cat else pushCats + cat
                                    state.prefs.pushCategories = pushCats
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(13.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
                    .background(SamacharColors.Red).pressClickable { state.lockPreview = true }
                    .padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                    Text("सूचना कस्तो देखिन्छ हेर्नुहोस्", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = Color.White)
                }
                Spacer(Modifier.height(12.dp))
                Text("सूचना permission किन? Breaking समाचार, बिहानको सारांश, IPO र " +
                    "document म्यादको सूचना पठाउन मात्र। Permission नदिए पनि app चल्छ, " +
                    "सूचना मात्र आउँदैन। पछि बदल्न: फोन Settings → Apps → Samachar → Notifications।",
                    fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 18.sp, color = p.muted)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(p.soft).pressClickable { state.showOnboarding = true }
                    .padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text("App परिचय फेरि हेर्नुहोस्", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.blue2)
                }
                Spacer(Modifier.height(22.dp))
                SectionHead("पठन")
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    SettingRow(IconKind.MOON, "Dark Mode", "राति आँखालाई सजिलो") {
                        SamacharSwitch(state.dark) {
                            state.dark = it; state.prefs.darkMode = it
                        }
                    }
                    DividerLine()
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                        Text("अक्षरको आकार", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp, color = p.ink)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                            .padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("सानो" to 16f, "मध्यम" to 17.5f, "ठूलो" to 19.5f).forEachIndexed { i, (label, size) ->
                                val active = fontSeg == i
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(if (active) SamacharColors.Blue else Color.Transparent)
                                    .pressClickable {
                                        fontSeg = i; state.fontScale = size; state.prefs.fontScale = size
                                    }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                    Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp, color = if (active) Color.White else p.ink)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        // live preview so the change is visible immediately
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(p.soft).padding(13.dp)) {
                            Text("नमुना: नेपालका शीर्ष पोर्टलका ताजा समाचार यही आकारमा देखिन्छन्।",
                                fontFamily = Mukta, fontSize = state.fontScale.sp,
                                lineHeight = (state.fontScale * 1.6f).sp, color = p.ink)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("यो आकार समाचार सूची र पठन पृष्ठ दुवैमा लागू हुन्छ।",
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    DividerLine()
                    SettingRow(IconKind.SHIELD, "अफलाइन समाचार", "इन्टरनेट नहुँदा पनि पछिल्लो समाचार") {
                        SamacharSwitch(offline) {
                            offline = it; state.prefs.offlineCache = it
                            state.toast = if (it) "अफलाइन समाचार खोलियो" else "अफलाइन समाचार बन्द गरियो"
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                SectionHead("नेपाली आवाज")
                Spacer(Modifier.height(12.dp))
                NepaliVoiceCard(state)
                Spacer(Modifier.height(22.dp))
                SectionHead("Offline तथा Auto-refresh")
                Spacer(Modifier.height(6.dp))
                Text("समाचार छानेको समयमा (२५ मिनेट–२ घण्टा) आफैं update भएर offline download बस्छ; " +
                    "📥 ${npNum(state.offlineCount)} समाचार अहिले offline छ।",
                    fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                Spacer(Modifier.height(12.dp))
                OfflinePackCard(state)
                Spacer(Modifier.height(12.dp))
                OfflineSettingsCard(state, onRefresh)
                Spacer(Modifier.height(22.dp))
                SectionHead("समाचार स्रोतहरू")
                Spacer(Modifier.height(6.dp))
                Text("हरेक समाचारमा मूल स्रोतको नाम र Original link दिइन्छ।",
                    fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    val all = state.prefs.allSources()
                    all.forEachIndexed { i, src ->
                        val isCustom = src.id.startsWith("custom_")
                        SettingRow(IconKind.GLOBE, src.nameNp,
                            if (isCustom) "आफैं थपेको • ${src.homeUrl}" else src.nameEn) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SamacharSwitch(src.id in sources) { on ->
                                    sources = if (on) sources + src.id else sources - src.id
                                    if (sources.isEmpty()) { sources = setOf(src.id); state.toast = "कम्तीमा एउटा स्रोत चाहिन्छ" }
                                    state.prefs.enabledSources = sources
                                    onRefresh()
                                }
                                if (isCustom) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(Modifier.size(36.dp).glassTint(CircleShape, GlassTokens.ChipAlpha, base = p.soft)
                                        .pressClickable {
                                            state.prefs.removeCustomSource(src.id)
                                            sources = state.prefs.enabledSources
                                            state.toast = "${src.nameNp} हटाइयो"
                                            onRefresh()
                                        }, contentAlignment = Alignment.Center) {
                                        SIcon(IconKind.TRASH, SamacharColors.Red, 18.dp)
                                    }
                                }
                            }
                        }
                        if (i < all.size - 1) DividerLine()
                    }
                }
                Spacer(Modifier.height(13.dp))
                AddSourceCard(state) { sources = state.prefs.enabledSources; onRefresh() }
                Spacer(Modifier.height(22.dp))
                SectionHead("Samachar बारे")
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    SettingRow(IconKind.REFRESH, "अपडेट जाँच गर्नुहोस्", "हालको संस्करण v${BuildConfig.VERSION_NAME}") {
                        Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                            .pressClickable { onCheckUpdate(true) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text("जाँच", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp, color = p.blue2)
                        }
                    }
                    DividerLine()
                    Column(Modifier.padding(15.dp)) {
                        Text("Samachar — नेपालका शीर्ष समाचार पोर्टलका समाचार एउटै app मा, विज्ञापनरहित।",
                            fontFamily = Mukta, fontSize = 14.sp, lineHeight = 21.sp, color = p.ink)
                        Spacer(Modifier.height(6.dp))
                        Text("समाचारको सर्वाधिकार सम्बन्धित पोर्टलमै रहन्छ। राशिफल: खबरहब। विनिमय दर: नेपाल राष्ट्र बैंक। मौसम: Open-Meteo। सुनको भाउ: Hamro Patro। नेपाली आवाज: Piper ne_NP-google-medium (CC BY-SA 4.0, OpenSLR-43), sherpa-onnx। Liquid Glass design: LiquidGlassKit; Backdrop © Kyant0 (Apache-2.0)।",
                            fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 18.sp, color = p.muted)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth()
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha), content = content)
}

@Composable
fun DividerLine() {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 15.dp).height(1.dp).background(p.line))
}

@Composable
fun SettingRow(icon: IconKind, title: String, sub: String, trailing: @Composable () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).glassTint(RoundedCornerShape(11.dp), GlassTokens.ChipAlpha, base = p.soft),
            contentAlignment = Alignment.Center) {
            SIcon(icon, p.blue2, 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.ink)
            Text(sub, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

/** Add your own news source: paste website link, app auto-discovers RSS. */
@Composable
fun AddSourceCard(state: AppState, onAdded: () -> Unit) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<FeedDiscovery.Found?>(null) }

    Column(Modifier.fillMaxWidth()
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha).padding(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).glassTint(RoundedCornerShape(11.dp), GlassTokens.ChipAlpha, base = p.soft),
                contentAlignment = Alignment.Center) {
                SIcon(IconKind.PLUS, p.blue2, 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("आफ्नो समाचार स्रोत थप्नुहोस्", fontFamily = Mukta,
                    fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = p.ink)
                Text("Website को link मात्र हाल्नुहोस् — RSS app ले आफैं खोज्छ",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
        Spacer(Modifier.height(13.dp))
        Box(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
            .padding(horizontal = 14.dp, vertical = 13.dp)) {
            if (link.isEmpty()) Text("उदाहरण: example.com वा https://example.com",
                fontFamily = Mukta, fontSize = 14.5.sp, color = p.muted)
            BasicTextField(value = link, onValueChange = { link = it; error = null; found = null },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(9.dp))
        Box(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
            .padding(horizontal = 14.dp, vertical = 13.dp)) {
            if (name.isEmpty()) Text("स्रोतको नाम (नहाले website बाट लिइन्छ)",
                fontFamily = Mukta, fontSize = 14.5.sp, color = p.muted)
            BasicTextField(value = name, onValueChange = { name = it }, singleLine = true,
                textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                modifier = Modifier.fillMaxWidth())
        }
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp, color = SamacharColors.Red)
        }
        if (found != null) {
            Spacer(Modifier.height(10.dp))
            Text("RSS भेटियो: ${found!!.feedUrl} (${npNum(found!!.itemCount)} समाचार)",
                fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.green)
        }
        Spacer(Modifier.height(13.dp))
        Box(Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(RoundedCornerShape(13.dp))
            .background(if (busy) p.muted else SamacharColors.Blue)
            .pressClickable(enabled = !busy) {
                if (link.isBlank()) { error = "पहिला website को link हाल्नुहोस्।"; return@pressClickable }
                busy = true; error = null; found = null
                scope.launch {
                    val result = FeedDiscovery.discover(link)
                    busy = false
                    if (result == null) {
                        error = "यो website मा RSS feed भेटिएन। Link सही छ कि जाँच गर्नुहोस्, " +
                            "वा website ले RSS दिएको छैन भने थप्न मिल्दैन।"
                    } else {
                        found = result
                        val displayName = name.trim().ifBlank { result.siteName }
                        val id = "custom_" + result.feedUrl.hashCode().toString().replace("-", "n")
                        state.prefs.addCustomSource(
                            NewsSource(id, displayName, displayName, result.feedUrl, result.homeUrl))
                        state.toast = "$displayName थपियो — समाचार आउन थाल्छ"
                        link = ""; name = ""
                        onAdded()
                    }
                }
            }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(19.dp),
                        strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("RSS खोजिँदैछ…", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        color = Color.White)
                }
            } else {
                Text("स्रोत थप्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp, color = Color.White)
            }
        }
    }
}
