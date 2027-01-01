@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.Phone
import com.arybishal.samachar.data.PhoneData
import com.arybishal.samachar.data.npDigits
import com.arybishal.samachar.data.npGrouped
import com.arybishal.samachar.data.npNum
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * मोबाइल मूल्य (v1.3.0): Nepal phone prices from GadgetByte Nepal,
 * refreshed at most once a day (24h cache in PhoneData) + manual
 * refresh. Route "phoneprice" is wired by the parent in App/Hub.
 */
private data class PriceRange(val label: String, val min: Long?, val max: Long?)

private val PRICE_RANGES = listOf(
    PriceRange("सबै", null, null),
    PriceRange("२० हजारमुनि", null, 19_999),
    PriceRange("२०–४० हजार", 20_000, 40_000),
    PriceRange("४०–७० हजार", 40_001, 70_000),
    PriceRange("७० हजार–१ लाख", 70_001, 100_000),
    PriceRange("१ लाखमाथि", 100_001, null),
)

private fun phoneKey(p: Phone) = "${p.brand}|${p.model}|${p.specs}|${p.priceNpr}"

@Composable
fun PhonePriceScreen(state: AppState, back: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phones by remember { mutableStateOf<List<Phone>>(emptyList()) }
    var updatedAt by remember { mutableLongStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var refreshFailed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("सबै") }
    var range by remember { mutableStateOf(PRICE_RANGES[0]) }
    var sortAsc by remember { mutableStateOf(true) }
    var compareKeys by remember { mutableStateOf<List<String>>(emptyList()) }

    fun load(force: Boolean) {
        scope.launch {
            if (phones.isEmpty()) loading = true
            val before = updatedAt
            val (list, at) = PhoneData.phonesDaily(state.prefs, force)
            phones = list; updatedAt = at; loading = false
            // Manual refresh that could not fetch keeps the old timestamp.
            refreshFailed = force && at == before
        }
    }
    LaunchedEffect(Unit) {
        // Show the daily cache instantly, then let phonesDaily decide
        // whether a refetch is due (cache TTL 24h, checked on open).
        val (cached, at) = PhoneData.loadCache(state.prefs)
        if (cached.isNotEmpty()) { phones = cached; updatedAt = at; loading = false }
        load(force = false)
    }

    val brandList = remember(phones) { listOf("सबै") + PhoneData.brands(phones) }
    val visible = remember(phones, query, brand, range, sortAsc) {
        val f = PhoneData.filter(phones, query, brand, range.min, range.max)
        if (sortAsc) f.sortedBy { it.priceNpr } else f.sortedByDescending { it.priceNpr }
    }
    val comparePhones = compareKeys.mapNotNull { k -> phones.firstOrNull { phoneKey(it) == k } }

    Column(Modifier.fillMaxSize().background(p.bg)) {
        SubBar("मोबाइल मूल्य", "PHONE PRICE NEPAL", back)
        LazyColumn(
            state = state.listState("phoneprice"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        ) {
            item {
                // updated line + manual refresh
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (updatedAt > 0)
                                "अद्यावधिक: ${npDigits(SimpleDateFormat("d MMM yyyy, h:mm a", Locale.ENGLISH).format(Date(updatedAt)))}" +
                                    " • ${npNum(phones.size)} मोडल"
                            else "मूल्य लोड हुँदैछ…",
                            fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp, color = p.muted)
                        Text("हरेक दिन आफैं अद्यावधिक हुन्छ",
                            fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                    }
                    IconButtonBox(IconKind.REFRESH, onClick = { if (!loading) load(force = true) })
                }
                if (refreshFailed) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (phones.isEmpty()) "इन्टरनेट छैन वा स्रोत खुल्न सकेन। पछि फेरि प्रयास गर्नुहोस्।"
                        else "नयाँ मूल्य तान्न सकिएन — माथिको मितिको पुरानै सूची देखाइएको छ।",
                        fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp, lineHeight = 19.sp, color = SamacharColors.Red)
                }
                Spacer(Modifier.height(12.dp))
                DirectorySearch(query, "मोडल खोज्नुहोस्… (जस्तै Galaxy, Redmi)") { query = it }
                Spacer(Modifier.height(12.dp))

                // brand chips
                Row(Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    brandList.forEach { b ->
                        CategoryChip(b, b == brand) { brand = b }
                    }
                }
                Spacer(Modifier.height(9.dp))
                // price-range chips
                Row(Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRICE_RANGES.forEach { r ->
                        CategoryChip(r.label, r == range) { range = r }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHead("मूल्य सूची")
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${npNum(visible.size)} मोडल देखाइएको छ",
                        fontFamily = Mukta, fontSize = 13.sp, color = p.muted,
                        modifier = Modifier.weight(1f))
                    Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { sortAsc = !sortAsc }
                        .padding(horizontal = 13.dp, vertical = 7.dp)) {
                        Text(if (sortAsc) "मूल्य: सस्तो → महँगो" else "मूल्य: महँगो → सस्तो",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = p.blue2)
                    }
                }
                Spacer(Modifier.height(12.dp))

                if (comparePhones.size == 2) {
                    CompareCard(comparePhones[0], comparePhones[1]) { compareKeys = emptyList() }
                    Spacer(Modifier.height(6.dp))
                } else if (comparePhones.size == 1) {
                    Text("तुलनाका लागि अर्को एउटा मोडलमा ‘तुलना’ थिच्नुहोस्।",
                        fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                    Spacer(Modifier.height(10.dp))
                }

                when {
                    loading && phones.isEmpty() -> Column(
                        Modifier.fillMaxWidth().padding(vertical = 44.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SamacharColors.Red)
                        Spacer(Modifier.height(12.dp))
                        Text("नेपालको मोबाइल मूल्य तानिँदैछ…",
                            fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                    }
                    phones.isEmpty() -> Column(
                        Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("मूल्य सूची लोड हुन सकेन",
                            fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp, color = p.ink)
                        Spacer(Modifier.height(6.dp))
                        Text("इन्टरनेट जडान जाँचेर फेरि प्रयास गर्नुहोस्।",
                            fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                        Spacer(Modifier.height(14.dp))
                        Box(Modifier.clip(RoundedCornerShape(13.dp))
                            .background(SamacharColors.Blue)
                            .pressClickable { load(force = true) }
                            .padding(horizontal = 22.dp, vertical = 11.dp)) {
                            Text("फेरि प्रयास गर्नुहोस्", fontFamily = Mukta,
                                fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp,
                                color = Color.White)
                        }
                    }
                    visible.isEmpty() -> Text(
                        "यो खोज/फिल्टरमा कुनै मोडल फेला परेन।",
                        fontFamily = Mukta, fontSize = 14.sp, color = p.muted,
                        modifier = Modifier.padding(vertical = 24.dp))
                }
            }

            items(visible, key = { phoneKey(it) }) { phone ->
                PhoneCard(
                    phone = phone,
                    selected = phoneKey(phone) in compareKeys,
                    onCompare = {
                        val k = phoneKey(phone)
                        compareKeys = when {
                            k in compareKeys -> compareKeys - k
                            compareKeys.size >= 2 -> listOf(compareKeys[1], k)
                            else -> compareKeys + k
                        }
                    },
                    onSource = { openOriginal(context, phone.sourceUrl) },
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth()
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp)) {
                    Text(PhoneData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 13.sp,
                        lineHeight = 20.sp, color = p.muted)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { openOriginal(context, PhoneData.SOURCE_URL) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SIcon(IconKind.EXTERNAL, p.blue2, 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("${PhoneData.SOURCE_NAME} मा हेर्नुहोस्",
                                fontFamily = Mukta, fontWeight = FontWeight.Bold,
                                fontSize = 13.sp, color = p.blue2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneCard(phone: Phone, selected: Boolean, onCompare: () -> Unit, onSource: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        .border(if (selected) 2.dp else 1.5.dp,
            if (selected) SamacharColors.Red else p.line, RoundedCornerShape(16.dp))
        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            // No per-model photo on the source page: brand-initial tile
            // (NewsImage placeholder), never a fake product photo.
            NewsImage(phone.imageUrl, Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)),
                phone.brand, targetWidth = 240)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(phone.model, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp, lineHeight = 22.sp, color = p.ink,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOf(phone.brand, phone.specs).filter { it.isNotBlank() }
                    .joinToString(" • "),
                    fontFamily = Mukta, fontSize = 13.sp, lineHeight = 19.sp, color = p.muted)
                Spacer(Modifier.height(3.dp))
                Text("रु ${npGrouped(phone.priceNpr.toDouble())}",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp, color = SamacharColors.Red)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clip(RoundedCornerShape(999.dp))
                .background(if (selected) SamacharColors.Red else p.soft)
                .pressClickable { onCompare() }
                .padding(horizontal = 13.dp, vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selected) {
                        SIcon(IconKind.CHECK, Color.White, 14.dp)
                        Spacer(Modifier.width(5.dp))
                    }
                    Text("तुलना", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        fontSize = 13.sp, color = if (selected) Color.White else p.blue2)
                }
            }
            Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                .pressClickable { onSource() }
                .padding(horizontal = 13.dp, vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SIcon(IconKind.EXTERNAL, p.blue2, 14.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("स्रोतमा हेर्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        fontSize = 13.sp, color = p.blue2)
                }
            }
        }
    }
}

@Composable
private fun CompareCard(a: Phone, b: Phone, onClear: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 4.dp, height = 19.dp)
                .clip(RoundedCornerShape(2.dp)).background(SamacharColors.Red))
            Spacer(Modifier.width(8.dp))
            Text("तुलना", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp, color = p.ink, modifier = Modifier.weight(1f))
            Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                .pressClickable { onClear() }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("हटाउनुहोस्", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp, color = p.blue2)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row {
            CompareColumn(a, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(1.dp).height(118.dp).background(p.line))
            Spacer(Modifier.width(10.dp))
            CompareColumn(b, Modifier.weight(1f))
        }
        val diff = kotlin.math.abs(a.priceNpr - b.priceNpr)
        if (diff > 0) {
            Spacer(Modifier.height(10.dp))
            val cheaper = if (a.priceNpr < b.priceNpr) a else b
            Text("${cheaper.model} रु ${npGrouped(diff.toDouble())} सस्तो छ।",
                fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp, color = p.green)
        }
        Text("स्पेसिफिकेसन स्रोतमा भएको RAM/storage मात्र हो; पूरा विवरण स्रोत पेजमा हेर्नुहोस्।",
            fontFamily = Mukta, fontSize = 12.sp, lineHeight = 18.sp, color = p.muted)
    }
}

@Composable
private fun CompareColumn(phone: Phone, modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier) {
        Text(phone.brand, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 11.5.sp, color = SamacharColors.Red)
        Text(phone.model, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp, lineHeight = 21.sp, color = p.ink,
            maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text("रु ${npGrouped(phone.priceNpr.toDouble())}", fontFamily = Mukta,
            fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = SamacharColors.Red)
        if (phone.specs.isNotBlank())
            Text(phone.specs, fontFamily = Mukta, fontSize = 13.sp,
                lineHeight = 19.sp, color = p.muted)
    }
}
