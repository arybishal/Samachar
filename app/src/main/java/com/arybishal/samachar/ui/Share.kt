@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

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
import androidx.compose.material3.CircularProgressIndicator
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
import java.util.Locale
import kotlin.math.abs

/**
 * शेयर बजार — NEPSE index/turnover, gainers/losers, company search,
 * upcoming IPO, dividend/book-close, watchlist, IPO alert toggle,
 * CDSC result link-out. Data: ShareData (YONEPSE, delayed, labelled).
 */
@Composable
fun ShareScreen(state: AppState, onBack: () -> Unit, onRefresh: () -> Unit = {}) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var detail by remember { mutableStateOf<ShareData.Detail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var watchlist by remember { mutableStateOf(state.prefs.watchlist) }
    var ipoAlert by remember { mutableStateOf(state.prefs.ipoAlert) }
    var reloadKey by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) refreshing = true
        if (state.nepse == null) state.nepse = KeyDataCache.loadNepse(state.prefs)
        state.nepseLoading = state.nepse == null
        ShareData.fetchMarket()?.let {
            state.nepse = it; KeyDataCache.saveNepse(state.prefs, it)
        }
        state.nepseLoading = false
        val d = ShareData.fetchDetail()
        if (d.companies.isNotEmpty() || detail == null) detail = d
        loading = false; refreshing = false
    }

    val market = state.nepse
    val companies = detail?.companies ?: emptyList()
    val searched = if (query.isBlank()) emptyList() else companies.filter {
        it.symbol.contains(query, true) || it.name.contains(query, true)
    }.take(30)
    val watched = companies.filter { it.symbol in watchlist }

    Column(Modifier.fillMaxSize()) {
        SubBar("शेयर बजार", "NEPSE", onBack)
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing, onRefresh = { reloadKey++; onRefresh() },
            modifier = Modifier.weight(1f)) {
        LazyColumn(state = state.listState("share"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)) {
            // index header
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(p.heroCard).padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("NEPSE Index", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, color = Color.White.copy(alpha = 0.85f))
                        Spacer(Modifier.weight(1f))
                        market?.marketOpen?.let { open ->
                            Box(Modifier.clip(RoundedCornerShape(999.dp))
                                .background(if (open) SamacharColors.Green else SamacharColors.Red)
                                .padding(horizontal = 10.dp, vertical = 3.dp)) {
                                Text(if (open) "बजार खुला" else "बजार बन्द", fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp,
                                    color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (market != null) {
                        val up = market.change >= 0
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(npGrouped(market.index, 2), fontFamily = Mukta, style = TabularNumbers,
                                fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, color = Color.White)
                            Spacer(Modifier.width(10.dp))
                            Text("${if (up) "▲" else "▼"} ${npGrouped(abs(market.change), 2)} " +
                                "(${npDigits(String.format(Locale.US, "%.2f", abs(market.changePct)))}%)",
                                fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (up) Color(0xFF7BE3B0) else Color(0xFFFFB3C0),
                                modifier = Modifier.padding(bottom = 5.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth()) {
                            MarketStat("कारोबार रकम", "रु ${npGrouped(market.turnover)}", Modifier.weight(1f))
                            MarketStat("कित्ता", npGrouped(market.tradedShares), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            MarketStat("कारोबार सङ्ख्या", npGrouped(market.transactions), Modifier.weight(1f))
                            MarketStat("High / Low",
                                "${npGrouped(market.high, 1)} / ${npGrouped(market.low, 1)}",
                                Modifier.weight(1f))
                        }
                        if (market.generatedTime.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text("अन्तिम अपडेट: ${npDigits(market.generatedTime)} (delayed data)",
                                fontFamily = Mukta, fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f))
                        }
                    } else {
                        Text(if (state.nepseLoading) "लोड हुँदैछ…" else "Data उपलब्ध छैन — इन्टरनेट जाँच गर्नुहोस्",
                            fontFamily = Mukta, fontSize = 15.sp, color = Color.White)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(OfflineLimits.updatedLabel(KeyDataCache.at(state.prefs, "nepse")) +
                        " • delayed data", fontFamily = Mukta, fontSize = 12.5.sp,
                        color = p.muted, modifier = Modifier.weight(1f))
                    Box(Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { reloadKey++; onRefresh() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(if (refreshing) "रिफ्रेस हुँदैछ…" else "रिफ्रेस",
                            fontFamily = Mukta, fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = p.blue2)
                    }
                }
                Spacer(Modifier.height(14.dp))

                // company search
                Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    SIcon(IconKind.SEARCH, p.muted, 19.dp)
                    Spacer(Modifier.width(9.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Company खोज्नुहोस् (symbol वा नाम)…",
                            fontFamily = Mukta, fontSize = 15.sp, color = p.muted)
                        BasicTextField(value = query, onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                            modifier = Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            if (query.isNotBlank()) {
                item { SectionHead("खोज नतिजा"); Spacer(Modifier.height(10.dp)) }
                if (searched.isEmpty() && !loading) {
                    item { Text("Company भेटिएन।", fontFamily = Mukta, color = p.muted) }
                }
                items(searched.withIndex().toList(), key = { "s_" + it.index + "_" + it.value.symbol }) { (idx, st) ->
                    StockRow(st, st.symbol in watchlist) {
                        watchlist = if (st.symbol in watchlist) watchlist - st.symbol
                            else watchlist + st.symbol
                        state.prefs.watchlist = watchlist
                    }
                }
                item { Spacer(Modifier.height(14.dp)) }
            }

            if (loading) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SamacharColors.Red)
                        Spacer(Modifier.height(10.dp))
                        Text("बजार data लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                    }
                }
            } else {
                // watchlist
                if (watched.isNotEmpty()) {
                    item { SectionHead("मेरो Watchlist"); Spacer(Modifier.height(10.dp)) }
                    items(watched.withIndex().toList(), key = { "w_" + it.index + "_" + it.value.symbol }) { (idx, st) ->
                        StockRow(st, true) {
                            watchlist = watchlist - st.symbol
                            state.prefs.watchlist = watchlist
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                // gainers / losers
                val gainers = detail?.gainers ?: emptyList()
                val losers = detail?.losers ?: emptyList()
                if (gainers.isNotEmpty()) {
                    item { SectionHead("Top Gainers"); Spacer(Modifier.height(10.dp)) }
                    items(gainers.take(10).withIndex().toList(), key = { "g_" + it.index + "_" + it.value.symbol }) { (idx, st) ->
                        StockRow(st, st.symbol in watchlist) {
                            watchlist = if (st.symbol in watchlist) watchlist - st.symbol
                                else watchlist + st.symbol
                            state.prefs.watchlist = watchlist
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
                if (losers.isNotEmpty()) {
                    item { SectionHead("Top Losers"); Spacer(Modifier.height(10.dp)) }
                    items(losers.take(10).withIndex().toList(), key = { "l_" + it.index + "_" + it.value.symbol }) { (idx, st) ->
                        StockRow(st, st.symbol in watchlist) {
                            watchlist = if (st.symbol in watchlist) watchlist - st.symbol
                                else watchlist + st.symbol
                            state.prefs.watchlist = watchlist
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                // IPO
                item {
                    SectionHead("IPO — आउँदै गरेको / खुला")
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SIcon(IconKind.BELL, p.blue2, 20.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("IPO alert", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp, color = p.ink)
                            Text("नयाँ IPO आउँदा notification", fontFamily = Mukta,
                                fontSize = 12.5.sp, color = p.muted)
                        }
                        SamacharSwitch(ipoAlert) {
                            ipoAlert = it; state.prefs.ipoAlert = it
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                val ipos = detail?.ipos ?: emptyList()
                if (ipos.isEmpty()) {
                    item {
                        Text("अहिले सूचीबद्ध आउँदै गरेको IPO छैन।",
                            fontFamily = Mukta, color = p.muted)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                items(ipos.withIndex().toList(), key = { "ipo_" + it.index + "_" + it.value.company }) { (idx, ipo) ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        
                        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                        .pressClickable { if (ipo.url.isNotBlank()) openOriginal(context, ipo.url) }
                        .padding(14.dp)) {
                        Text(ipo.company, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp, color = p.ink)
                        if (ipo.dateRange.isNotBlank())
                            Text("मिति: ${ipo.dateRange}", fontFamily = Mukta,
                                fontSize = 13.5.sp, color = p.blue2)
                        if (ipo.units.isNotBlank())
                            Text("कित्ता: ${npDigits(ipo.units)}", fontFamily = Mukta,
                                fontSize = 13.sp, color = p.muted)
                        if (ipo.reservedFor.isNotBlank())
                            Text("आरक्षित: ${ipo.reservedFor}", fontFamily = Mukta,
                                fontSize = 13.sp, color = p.muted)
                        if (ipo.announcementDate.isNotBlank())
                            Text("सूचना मिति: ${npDigits(ipo.announcementDate)}",
                                fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(p.heroCard)
                        .pressClickable { openOriginal(context, ShareData.CDSC_RESULT_URL) }
                        .padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("IPO नतिजा हेर्नुहोस् (CDSC)", fontFamily = Mukta,
                                fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                                color = Color.White)
                            Text("आधिकारिक CDSC page खुल्छ — BOID त्यहीँ हाल्नुहोस्, app मा होइन",
                                fontFamily = Mukta, fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.85f))
                        }
                        SIcon(IconKind.EXTERNAL, Color.White, 20.dp)
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // dividend / book closure
                val dividends = detail?.dividends ?: emptyList()
                if (dividends.isNotEmpty()) {
                    item { SectionHead("Dividend / Book Closure (पछिल्ला घोषणा)")
                        Spacer(Modifier.height(10.dp)) }
                    items(dividends.withIndex().toList(), key = { "d_" + it.index + "_" + it.value.symbol + it.value.announceDate }) { (idx, d) ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                            
                            .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                            .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(d.symbol, fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp,
                                    color = p.ink)
                                Text("घोषणा: ${npDigits(d.announceDate)}" +
                                    if (d.bookClose.isNotBlank())
                                        " • Book close: ${npDigits(d.bookClose)}" else "",
                                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${npDigits(String.format(Locale.US, "%.1f", d.total))}%",
                                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp, color = p.blue2)
                                Text("Bonus ${npDigits(String.format(Locale.US, "%.1f", d.bonus))}% • " +
                                    "Cash ${npDigits(String.format(Locale.US, "%.1f", d.cash))}%",
                                    fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }

                item {
                    Text(ShareData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
                }
            }
        }
    }
        }
}

@Composable
private fun MarketStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, fontFamily = Mukta, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
        Text(value, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 15.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StockRow(stock: ShareData.Stock, watched: Boolean, onToggleWatch: () -> Unit) {
    val p = LocalPalette.current
    val up = stock.change >= 0
    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
        
        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
        .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stock.symbol, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp, color = p.ink)
            if (stock.name.isNotBlank())
                Text(stock.name, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("रु ${npGrouped(stock.ltp, 1)}", fontFamily = Mukta,
                fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = p.ink)
            Text("${if (up) "▲" else "▼"} ${npGrouped(abs(stock.change), 1)} " +
                "(${npDigits(String.format(Locale.US, "%.2f", abs(stock.changePct)))}%)",
                fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 12.5.sp,
                color = if (up) SamacharColors.Green else SamacharColors.Red)
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(48.dp).pressClickable(label = "watchlist") { onToggleWatch() }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(36.dp).glassTint(CircleShape, GlassTokens.ChipAlpha, base = p.soft), contentAlignment = Alignment.Center) {
            SIcon(IconKind.STAR, if (watched) SamacharColors.Red else p.muted, 19.dp,
                filled = watched)
            }
        }
    }
}
