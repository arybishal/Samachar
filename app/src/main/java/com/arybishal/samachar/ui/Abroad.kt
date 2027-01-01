@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.*
import com.arybishal.samachar.work.Notify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun num(v: String): Double = v.toDoubleOrNull() ?: 0.0
private fun cleanNum(s: String): String = s.filter { it.isDigit() || it == '.' }

@Composable
private fun CurrencyChips(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("AED", "QAR", "SAR", "MYR", "USD", "KWD", "OMR", "BHD").forEach { c ->
            CategoryChip(c, c == selected) { onSelect(c) }
        }
    }
}

private fun rateFor(state: AppState, code: String): Double? =
    state.fx.firstOrNull { it.code == code }?.perUnitBuy

// ---------- Remittance ----------
@Composable
fun RemittanceScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var code by remember { mutableStateOf("AED") }
    var amount by remember { mutableStateOf("1000") }
    var fee by remember { mutableStateOf("15") }
    var manualRate by remember { mutableStateOf("") }
    val nrbRate = rateFor(state, code)
    val rate = manualRate.toDoubleOrNull() ?: nrbRate ?: 0.0
    val result = AbroadTools.remittance(num(amount), rate, num(fee))
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("रेमिट्यान्स Calculator", "REMITTANCE", onBack)
        LazyColumn(state = state.listState("remittance"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("घर पठाउँदा fee काटेर परिवारले कति पाउँछन्, हिसाब गर्नुहोस्।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(14.dp))
                CurrencyChips(code) { code = it; manualRate = "" }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("पठाउने रकम ($code)", amount, { amount = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("Fee ($code)", fee, { fee = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                ToolInput("दर (१ $code = रु) — खाली छोडे NRB दर", manualRate,
                    { manualRate = cleanNum(it) }, KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Text(if (nrbRate != null) "नेपाल राष्ट्र बैंक दर: १ $code = रु ${npGrouped(nrbRate, 2)} (remittance company को दर फरक हुन सक्छ)"
                    else "NRB दर लोड भएको छैन — company ले दिएको दर हाल्नुहोस्।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                Spacer(Modifier.height(18.dp))
                if (result != null) {
                    ResultCard("परिवारले पाउने", listOf(
                        "पाउने रकम" to "रु ${npGrouped(result.receiveNpr, 2)}",
                        "Fee काटिएपछि बदलिने" to "${fmtNp(result.convertedForeign)} $code",
                        "वास्तविक (effective) दर" to "रु ${npGrouped(result.effectiveRate, 2)} / $code",
                    ))
                } else Text("रकम/दर/fee जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
                Spacer(Modifier.height(14.dp))
                Text("टिप: २–३ वटा remittance company/app को दर + fee तुलना गरेर पठाउनुहोस्; " +
                    "effective दर जसको बढी, त्यही सस्तो। बैंक खातामा सिधै पठाउँदा प्रायः सुरक्षित हुन्छ।",
                    fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
            }
        }
    }
}

// ---------- Salary / overtime ----------
@Composable
fun SalaryScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var code by remember { mutableStateOf("AED") }
    var monthly by remember { mutableStateOf("1500") }
    var days by remember { mutableStateOf("26") }
    var hours by remember { mutableStateOf("8") }
    var otHours by remember { mutableStateOf("20") }
    var otMult by remember { mutableStateOf("1.25") }
    val r = AbroadTools.salary(num(monthly), num(days), num(hours), num(otHours), num(otMult))
    val rate = rateFor(state, code)
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("तलब / Overtime", "SALARY", onBack)
        LazyColumn(state = state.listState("salary"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                CurrencyChips(code) { code = it }
                Spacer(Modifier.height(14.dp))
                ToolInput("मासिक आधार तलब ($code)", monthly, { monthly = cleanNum(it) }, KeyboardType.Decimal)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("महिनामा काम दिन", days, { days = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("दिनमा घण्टा", hours, { hours = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("Overtime घण्टा/महिना", otHours, { otHours = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("Overtime दर (गुणा)", otMult, { otMult = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
                if (r != null) {
                    val lines = mutableListOf(
                        "दैनिक तलब" to "${fmtNp(r.daily)} $code",
                        "घण्टाको तलब" to "${fmtNp(r.hourly)} $code",
                        "Overtime रकम" to "${fmtNp(r.overtimePay)} $code",
                        "जम्मा मासिक" to "${fmtNp(r.totalMonthly)} $code",
                    )
                    if (rate != null) lines.add("नेपाली रुपैयाँमा (NRB दर)" to
                        "रु ${npGrouped(r.totalMonthly * rate)}")
                    ResultCard("तलब हिसाब", lines)
                } else Text("अङ्क जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
                Spacer(Modifier.height(12.dp))
                Text("Overtime दर देश/company अनुसार फरक हुन्छ (प्रायः १.२५×, बिदा दिन १.५×–२×)। " +
                    "आफ्नो contract मा लेखिएको दर हाल्नुहोस्।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

// ---------- Expense tracker ----------
@Composable
fun ExpenseScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var expenses by remember { mutableStateOf(state.prefs.expenses()) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AbroadTools.EXPENSE_CATEGORIES[0]) }
    var income by remember { mutableStateOf(
        if (state.prefs.monthlyIncome > 0) state.prefs.monthlyIncome.toLong().toString() else "") }
    val today = remember { LocalDate.now() }
    val monthTotal = AbroadTools.monthTotal(expenses, today.year, today.monthValue)
    val catTotals = AbroadTools.categoryTotals(expenses, today.year, today.monthValue)
    val suggested = AbroadTools.suggestedSaving(num(income), monthTotal)
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("खर्च Tracker", "EXPENSES", onBack)
        LazyColumn(state = state.listState("expense"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp)) {
            item {
                ResultCard("यो महिना (${npDigits(today.year.toString())}/${npNum(today.monthValue)})", listOf(
                    "जम्मा खर्च" to fmtNp(monthTotal, 0),
                    "मासिक आम्दानी" to if (num(income) > 0) fmtNp(num(income), 0) else "—",
                    "बचत गर्न सकिने" to fmtNp(suggested, 0),
                ))
                Spacer(Modifier.height(12.dp))
                ToolInput("मासिक आम्दानी (आफ्नो currency मा)", income, {
                    income = cleanNum(it); state.prefs.monthlyIncome = num(income)
                }, KeyboardType.Decimal)
                Spacer(Modifier.height(16.dp))
                SectionHead("खर्च थप्नुहोस्")
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AbroadTools.EXPENSE_CATEGORIES.forEach { c ->
                        CategoryChip(c, c == category) { category = c }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("केमा खर्च?", title, { title = it },
                        KeyboardType.Text, Modifier.weight(1.4f))
                    ToolInput("रकम", amount, { amount = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                    .background(SamacharColors.Red).pressClickable {
                        val amt = num(amount)
                        if (amt > 0) {
                            val e = AbroadTools.Expense(System.currentTimeMillis(),
                                title.ifBlank { category }, amt, category, today.toEpochDay())
                            expenses = listOf(e) + expenses
                            state.prefs.saveExpenses(expenses)
                            title = ""; amount = ""
                            state.toast = "खर्च थपियो"
                        }
                    }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text("खर्च थप्नुहोस्", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        color = Color.White)
                }
                if (catTotals.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    SectionHead("Category अनुसार (यो महिना)")
                    Spacer(Modifier.height(10.dp))
                    catTotals.forEach { (cat, total) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(cat, fontFamily = Mukta, fontSize = 14.5.sp, color = p.ink,
                                modifier = Modifier.weight(1f))
                            Text(fmtNp(total, 0), fontFamily = Mukta,
                                fontWeight = FontWeight.ExtraBold, color = p.blue2)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SectionHead("हालका खर्च")
                Spacer(Modifier.height(10.dp))
                if (expenses.isEmpty())
                    Text("अहिलेसम्म खर्च record छैन।", fontFamily = Mukta, color = p.muted)
            }
            items(expenses.take(60).withIndex().toList(), key = { it.index.toString() + "_" + it.value.id }) { (_, e) ->
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp, color = p.ink, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text("${e.category} • ${npDigits(LocalDate.ofEpochDay(e.dateEpochDay).toString())}",
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    Text(fmtNp(e.amount, 0), fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, color = p.ink)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(34.dp).glassTint(RoundedCornerShape(10.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable {
                            expenses = expenses.filter { it.id != e.id }
                            state.prefs.saveExpenses(expenses)
                        }, contentAlignment = Alignment.Center) {
                        SIcon(IconKind.TRASH, SamacharColors.Red, 17.dp)
                    }
                }
            }
            item {
                Text("खर्च data फोनमै मात्र बस्छ, कतै upload हुँदैन। बचत लक्ष्यका लागि " +
                    "उपयोगी → बचत योजना हेर्नुहोस्।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

// ---------- Savings guide + goal (item 19) ----------
@Composable
fun SavingsScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var target by remember { mutableStateOf(
        if (state.prefs.savingsTarget > 0) state.prefs.savingsTarget.toLong().toString() else "500000") }
    var monthly by remember { mutableStateOf("20000") }
    var already by remember { mutableStateOf("0") }
    var interest by remember { mutableStateOf("0") }
    var deadlineYears by remember { mutableStateOf("") }
    val deadlineMonths = (num(deadlineYears) * 12).toInt()
    val r = AbroadTools.savingsGoal(num(target), num(monthly), num(already),
        num(interest), deadlineMonths)
    val today = remember { LocalDate.now() }
    val monthExpenses = remember { AbroadTools.monthTotal(
        state.prefs.expenses(), today.year, today.monthValue) }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("बचत योजना", "SAVINGS", onBack)
        LazyColumn(state = state.listState("savings"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("विदेशमा कमाएको पैसा बचाउने व्यावहारिक तरिका + लक्ष्य calculator।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(16.dp))
                SectionHead("बचत लक्ष्य Calculator")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("लक्ष्य रकम (रु)", target, {
                        target = cleanNum(it); state.prefs.savingsTarget = num(target)
                    }, KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("महिनामा बचत (रु)", monthly, { monthly = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("अहिलेसम्म बचत (रु)", already, { already = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("वार्षिक ब्याज % (ऐच्छिक)", interest, { interest = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                ToolInput("कति वर्षमा चाहिने? (ऐच्छिक)", deadlineYears,
                    { deadlineYears = cleanNum(it) }, KeyboardType.Decimal)
                Spacer(Modifier.height(16.dp))
                if (r != null) {
                    val lines = mutableListOf(
                        "लक्ष्य पुग्न लाग्ने" to AbroadTools.yearsMonthsLabel(r.monthsNeeded),
                        "जम्मा हुने रकम" to "रु ${npGrouped(r.totalSaved)}",
                    )
                    if (r.interestEarned > 0)
                        lines.add("ब्याजबाट थपिने (अनुमान)" to "रु ${npGrouped(r.interestEarned)}")
                    r.monthlyNeededForDeadline?.let {
                        lines.add("${fmtNp(num(deadlineYears), 0)} वर्षमा पुग्न मासिक चाहिने" to
                            "रु ${npGrouped(it)}")
                    }
                    if (state.prefs.monthlyIncome > 0) {
                        lines.add("यो महिनाको खर्चपछि बचत सकिने" to
                            fmtNp(AbroadTools.suggestedSaving(state.prefs.monthlyIncome, monthExpenses), 0))
                    }
                    ResultCard("तपाईंको योजना", lines)
                } else Text("लक्ष्य र मासिक बचत हाल्नुहोस्।", fontFamily = Mukta,
                    color = SamacharColors.Red)
                Spacer(Modifier.height(20.dp))
                SectionHead("पैसा बचाउने तरिका (pardesi का लागि)")
                Spacer(Modifier.height(10.dp))
                SAVINGS_TIPS.forEach { (t, d) ->
                    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        
                        .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp)) {
                        Text(t, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp, color = p.ink)
                        Spacer(Modifier.height(4.dp))
                        Text(d, fontFamily = Mukta, fontSize = 14.sp, lineHeight = 21.sp,
                            color = p.muted)
                    }
                }
                Text("यो सामान्य जानकारी मात्र हो, लगानी सल्लाह होइन। ब्याजदर बैंक/योजना " +
                    "अनुसार फरक हुन्छ — आफैंले हाल्नुभएको दरमा मात्र हिसाब हुन्छ, " +
                    "कुनै return को guarantee छैन।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

private val SAVINGS_TIPS = listOf(
    "१. तलब आउनेबित्तिकै बचत छुट्याउनुहोस्" to
        "खर्च गरेर बाँकी बचाउने होइन — तलब आएको दिनमै निश्चित रकम बचत/घरको खातामा सार्नुहोस्, बाँकीले महिना चलाउनुहोस्।",
    "२. खर्च लेख्नुहोस्" to
        "सानो खर्च (चिया, रिचार्ज, खाना order) नै महिनामा ठूलो हुन्छ। खर्च Tracker मा लेख्ने बानीले कहाँ चुहिन्छ थाहा हुन्छ।",
    "३. Remittance दर तुलना गर्नुहोस्" to
        "हरेक पटक २–३ company को दर + fee हेर्नुहोस्। Effective दरमा सानो फरकले वर्षमा हजारौं फरक पार्छ।",
    "४. ऋण छिटो तिर्नुहोस्" to
        "विदेश जान लिएको ऋणको ब्याज बचतको ब्याजभन्दा धेरै हुन्छ। पहिले ऋण सकाउनु नै सबैभन्दा ठूलो बचत हो।",
    "५. आपत्कालीन कोष बनाउनुहोस्" to
        "कम्तीमा ३ महिनाको खर्च बराबर रकम छुट्टै राख्नुहोस् — काम गुमे/बिरामी परे ऋण लिनु पर्दैन।",
    "६. घर खर्चको सीमा तोक्नुहोस्" to
        "परिवारसँग मिलेर मासिक घर खर्च तय गर्नुहोस्; बाँकी सिधै बचत खातामा। देखावटी खर्च र अरूसँग तुलना घटाउनुहोस्।",
    "७. सरकारी योजना प्रयोग गर्नुहोस्" to
        "सामाजिक सुरक्षा कोष, स्वास्थ्य बीमा, वैदेशिक रोजगार IPO quota जस्ता योजना उपयोगी → सरकारी योजना मा हेर्नुहोस्।",
    "८. ठगीबाट जोगिनुहोस्" to
        "\"छिटो दोब्बर\" भन्ने scheme, चिनजान नभएको मान्छेलाई पैसा, OTP/password कसैलाई नदिनुहोस्।",
)

// ---------- Rent split ----------
@Composable
fun RentSplitScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var total by remember { mutableStateOf("1200") }
    var people by remember { mutableStateOf("4") }
    var extra by remember { mutableStateOf("0") }
    val per = AbroadTools.splitEqually(num(total) + num(extra), people.toIntOrNull() ?: 0)
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("भाडा / बिल बाँड्ने", "RENT SPLIT", onBack)
        LazyColumn(state = state.listState("rentsplit"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("भाडा (जम्मा)", total, { total = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                    ToolInput("बिजुली/पानी/इन्टरनेट", extra, { extra = cleanNum(it) },
                        KeyboardType.Decimal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                ToolInput("कति जना बाँड्ने?", people,
                    { people = it.filter { c -> c.isDigit() } }, KeyboardType.Number)
                Spacer(Modifier.height(18.dp))
                if (per != null) ResultCard("प्रति व्यक्ति", listOf(
                    "हरेकले तिर्ने" to fmtNp(per),
                    "जम्मा" to fmtNp(num(total) + num(extra)),
                )) else Text("अङ्क जाँच गर्नुहोस्।", fontFamily = Mukta, color = SamacharColors.Red)
            }
        }
    }
}

// ---------- Document expiry reminder ----------
@Composable
fun ExpiryScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var docs by remember { mutableStateOf(state.prefs.docExpiries()) }
    var name by remember { mutableStateOf("राहदानी (Passport)") }
    var y by remember { mutableStateOf("") }
    var m by remember { mutableStateOf("") }
    var d by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("Document म्याद Reminder", "EXPIRY", onBack)
        LazyColumn(state = state.listState("expiry"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp)) {
            item {
                Text("राहदानी, visa, ID (Emirates ID/QID/Iqama), श्रम स्वीकृति — म्याद सकिनु " +
                    "अगाडि notification आउँछ (१८०/९०/३०/७ दिनमा)।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("राहदानी (Passport)", "Visa", "ID Card", "श्रम स्वीकृति", "Driving Licence")
                        .forEach { n -> CategoryChip(n, n == name) { name = n } }
                }
                Spacer(Modifier.height(12.dp))
                ToolInput("Document को नाम", name, { name = it }, KeyboardType.Text)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolInput("म्याद सकिने साल (AD)", y,
                        { y = it.filter { c -> c.isDigit() }.take(4) },
                        KeyboardType.Number, Modifier.weight(1.2f))
                    ToolInput("महिना", m, { m = it.filter { c -> c.isDigit() }.take(2) },
                        KeyboardType.Number, Modifier.weight(1f))
                    ToolInput("गते", d, { d = it.filter { c -> c.isDigit() }.take(2) },
                        KeyboardType.Number, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                    .background(SamacharColors.Red).pressClickable {
                        val date = try {
                            LocalDate.of(y.toInt(), m.toInt(), d.toInt())
                        } catch (_: Exception) { null }
                        if (date != null && name.isNotBlank()) {
                            docs = (docs.filter { it.name != name } +
                                Prefs.DocExpiry(name, date.toEpochDay()))
                                .sortedBy { it.expiryEpochDay }
                            state.prefs.saveDocExpiries(docs)
                            Notify.scheduleAll(context, state.prefs)
                            state.toast = "Reminder राखियो"
                        } else state.toast = "मिति मिलेन"
                    }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text("Reminder राख्नुहोस्", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Spacer(Modifier.height(20.dp))
                SectionHead("मेरा Document")
                Spacer(Modifier.height(10.dp))
                if (docs.isEmpty()) Text("अहिलेसम्म कुनै document छैन।",
                    fontFamily = Mukta, color = p.muted)
            }
            items(docs, key = { it.name }) { doc ->
                val expiry = LocalDate.ofEpochDay(doc.expiryEpochDay)
                val days = AbroadTools.daysUntil(expiry, today)
                val level = AbroadTools.expiryLevel(days)
                val color = when (level) {
                    AbroadTools.ExpiryLevel.EXPIRED, AbroadTools.ExpiryLevel.URGENT -> SamacharColors.Red
                    AbroadTools.ExpiryLevel.SOON -> Color(0xFFB26A00)
                    AbroadTools.ExpiryLevel.OK -> SamacharColors.Green
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(doc.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp, color = p.ink)
                        Text("म्याद: ${npDigits(expiry.toString())} • " +
                            adToBs(expiry).formatNp(),
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    Text(when {
                        days < 0 -> "सकियो!"
                        days == 0L -> "आजै सकिन्छ"
                        else -> "${npNum(days)} दिन बाँकी"
                    }, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, color = color)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(34.dp).glassTint(RoundedCornerShape(10.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable {
                            docs = docs.filter { it.name != doc.name }
                            state.prefs.saveDocExpiries(docs)
                            Notify.scheduleAll(context, state.prefs)
                        }, contentAlignment = Alignment.Center) {
                        SIcon(IconKind.TRASH, SamacharColors.Red, 17.dp)
                    }
                }
            }
            item {
                Text("राहदानीमा प्रायः ६ महिनाभन्दा बढी म्याद चाहिन्छ (visa/travel का लागि)। " +
                    "Data फोनमै मात्र बस्छ।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}


// ---------- World clock ----------
private val WORLD_CITIES = listOf(
    "काठमाडौं" to "Asia/Kathmandu", "दुबई" to "Asia/Dubai", "दोहा" to "Asia/Qatar",
    "रियाद" to "Asia/Riyadh", "कुवेत" to "Asia/Kuwait", "मस्कट" to "Asia/Muscat",
    "मनामा" to "Asia/Bahrain", "क्वालालम्पुर" to "Asia/Kuala_Lumpur",
    "सियोल" to "Asia/Seoul", "टोकियो" to "Asia/Tokyo", "दिल्ली" to "Asia/Kolkata",
    "लन्डन" to "Europe/London", "न्युयोर्क" to "America/New_York", "सिड्नी" to "Australia/Sydney",
)

@Composable
fun WorldClockScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = ZonedDateTime.now(); delay(1000) } }
    val ktm = now.withZoneSameInstant(ZoneId.of("Asia/Kathmandu"))
    val fmt = remember { DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US) }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("विश्व घडी", "WORLD CLOCK", onBack)
        LazyColumn(state = state.listState("worldclock"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(p.heroCard).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("नेपाल (काठमाडौं)", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f))
                    Text(npDigits(ktm.format(fmt)), fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 38.sp, color = Color.White)
                    Text("${weekdayNp(ktm.toLocalDate())} • ${adToBs(ktm.toLocalDate()).formatNp()}",
                        fontFamily = Mukta, color = Color.White.copy(alpha = 0.88f))
                }
                Spacer(Modifier.height(16.dp))
            }
            items(WORLD_CITIES.drop(1), key = { it.second }) { (city, zone) ->
                val t = now.withZoneSameInstant(ZoneId.of(zone))
                val diffMin = (t.offset.totalSeconds - ktm.offset.totalSeconds) / 60
                val diffLabel = when {
                    diffMin == 0 -> "नेपालसँगै समय"
                    diffMin > 0 -> "नेपालभन्दा ${npNum(diffMin / 60)} घण्टा ${npNum(diffMin % 60)} मिनेट अगाडि"
                    else -> "नेपालभन्दा ${npNum(-diffMin / 60)} घण्टा ${npNum(-diffMin % 60)} मिनेट पछाडि"
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(city, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp, color = p.ink)
                        Text(diffLabel, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    Text(npDigits(t.format(fmt)), fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.blue2)
                }
            }
        }
    }
}

// ---------- Prayer time (Aladhan API, labelled) ----------
private val PRAYER_CITIES = listOf(
    Triple("दुबई", "Dubai|United Arab Emirates", 8),
    Triple("अबुधाबी", "Abu Dhabi|United Arab Emirates", 8),
    Triple("दोहा", "Doha|Qatar", 10),
    Triple("रियाद", "Riyadh|Saudi Arabia", 4),
    Triple("जेद्दा", "Jeddah|Saudi Arabia", 4),
    Triple("कुवेत सिटी", "Kuwait City|Kuwait", 9),
    Triple("मस्कट", "Muscat|Oman", 8),
    Triple("मनामा", "Manama|Bahrain", 8),
    Triple("क्वालालम्पुर", "Kuala Lumpur|Malaysia", 11),
    Triple("काठमाडौं", "Kathmandu|Nepal", 1),
)

@Composable
fun PrayerScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    var selected by remember { mutableStateOf(
        PRAYER_CITIES.firstOrNull { it.second + "|" + it.third == state.prefs.prayerCity }
            ?: PRAYER_CITIES[0]) }
    var timings by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var hijri by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        loading = true; failed = false
        val (city, country) = selected.second.split("|")
        val url = "https://api.aladhan.com/v1/timingsByCity?city=" +
            java.net.URLEncoder.encode(city, "UTF-8") + "&country=" +
            java.net.URLEncoder.encode(country, "UTF-8") + "&method=" + selected.third
        val raw = withContext(Dispatchers.IO) { Net.get(url, 15000) }
        try {
            val data = JSONObject(raw ?: throw Exception()).getJSONObject("data")
            val t = data.getJSONObject("timings")
            timings = listOf(
                "फज्र (Fajr)" to t.optString("Fajr"), "सूर्योदय" to t.optString("Sunrise"),
                "जुहर (Dhuhr)" to t.optString("Dhuhr"), "अस्र (Asr)" to t.optString("Asr"),
                "मगरिब (Maghrib)" to t.optString("Maghrib"), "इशा (Isha)" to t.optString("Isha"),
            )
            val h = data.getJSONObject("date").getJSONObject("hijri")
            hijri = h.optString("date") + " " + h.getJSONObject("month").optString("en") +
                " " + h.optString("year") + " AH"
        } catch (_: Exception) { failed = true; timings = emptyList() }
        loading = false
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("नमाज समय", "PRAYER TIME", onBack)
        LazyColumn(state = state.listState("prayer"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRAYER_CITIES.forEach { c ->
                        CategoryChip(c.first, c == selected) {
                            selected = c
                            state.prefs.prayerCity = c.second + "|" + c.third
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = SamacharColors.Red,
                            modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("समय लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                    }
                    failed -> Text("नमाज समय लोड हुन सकेन — इन्टरनेट जाँच गर्नुहोस्।",
                        fontFamily = Mukta, color = SamacharColors.Red)
                    else -> {
                        if (hijri.isNotBlank()) {
                            Text(npDigits(hijri), fontFamily = Mukta,
                                fontWeight = FontWeight.Bold, color = p.blue2)
                            Spacer(Modifier.height(10.dp))
                        }
                        timings.forEach { (name, time) ->
                            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                                
                                .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp, color = p.ink, modifier = Modifier.weight(1f))
                                Text(npDigits(time.take(5)), fontFamily = Mukta,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = p.blue2)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("स्रोत: Aladhan (calculation method सहर अनुसार)। स्थानीय मस्जिदको " +
                    "समयसँग १–२ मिनेट फरक हुन सक्छ।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

// ---------- Flight status (official link-out, no fake data) ----------
@Composable
fun FlightScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val links = listOf(
        Triple("त्रिभुवन विमानस्थल (TIA) — Arrival/Departure",
            "आधिकारिक live flight board", "https://tiairport.com.np/"),
        Triple("Nepal Airlines — Flight Status",
            "आधिकारिक page", "https://www.nepalairlines.com.np/"),
        Triple("Himalaya Airlines — Flight Status",
            "आधिकारिक page", "https://www.himalaya-airlines.com/"),
        Triple("Buddha Air — Flight Status",
            "आधिकारिक page", "https://www.buddhaair.com/"),
        Triple("FlightAware — Kathmandu (KTM)",
            "live tracking", "https://www.flightaware.com/live/airport/VNKT"),
        Triple("Flightradar24 — Kathmandu (KTM)",
            "live map", "https://www.flightradar24.com/airport/ktm"),
    )
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("Flight Status", "FLIGHTS", onBack)
        LazyColumn(state = state.listState("flight"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("काठमाडौं आउने/जाने flight को live स्थिति आधिकारिक page मा हेर्नुहोस्। " +
                    "App ले fake status देखाउँदैन — तलको link बाटै सही जानकारी पाइन्छ।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(16.dp))
            }
            items(links, key = { it.third }) { (title, sub, url) ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    
                    .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                    .pressClickable { openOriginal(context, url) }.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                        contentAlignment = Alignment.Center) {
                        SIcon(IconKind.PLANE, p.blue2, 23.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp, color = p.ink)
                        Text(sub, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                    }
                    SIcon(IconKind.EXTERNAL, p.muted, 18.dp)
                }
            }
        }
    }
}

// ---------- Nepali typing helper (roman -> devanagari common words + keyboard hint) ----------
@Composable
fun TypingScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    val output = remember(input) { RomanNepali.convert(input) }
    Column(Modifier.fillMaxSize().imePadding()) {
        SubBar("नेपाली Typing", "NEPALI TYPING", onBack)
        LazyColumn(state = state.listState("typing"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("Roman मा लेख्नुहोस् (जस्तै: namaste, tapai kasto hunuhunchha), " +
                    "नेपाली अक्षरमा बदलिन्छ। Copy गरेर जहाँ पनि paste गर्नुहोस्।",
                    fontFamily = Mukta, fontSize = 14.sp, color = p.muted)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(RoundedCornerShape(14.dp))
                    .background(p.soft).padding(14.dp)) {
                    if (input.isEmpty()) Text("namaste, mero naam …", fontFamily = Mukta,
                        fontSize = 16.sp, color = p.muted)
                    BasicTextField(value = input, onValueChange = { input = it },
                        textStyle = TextStyle(fontFamily = Mukta, fontSize = 16.sp, color = p.ink),
                        modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(14.dp))
                SectionHead("नेपालीमा")
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(RoundedCornerShape(14.dp))
                    .border(1.5.dp, p.line, RoundedCornerShape(14.dp)).background(p.card)
                    .padding(14.dp)) {
                    Text(output.ifBlank { "—" }, fontFamily = Mukta, fontSize = 18.sp,
                        lineHeight = 28.sp, color = p.ink)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                        .background(SamacharColors.Red).pressClickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE)
                                as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("nepali", output))
                            state.toast = "नेपाली text copy भयो"
                        }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text("Copy गर्नुहोस्", fontFamily = Mukta,
                            fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                    Box(Modifier.weight(1f).glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                        .pressClickable { input = "" }.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center) {
                        Text("Clear", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                            color = p.ink)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("नोट: यो सामान्य transliteration हो, सबै शब्द १००% नमिल्न सक्छ। " +
                    "धेरै लेख्न फोनको keyboard मा नेपाली (Gboard) थप्नु राम्रो हुन्छ।",
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
    }
}

/** Simple roman-Nepali -> Devanagari transliteration (common patterns). */
object RomanNepali {
    private val WORDS = mapOf(
        "namaste" to "नमस्ते", "dhanyabad" to "धन्यवाद", "tapai" to "तपाईं",
        "tapaai" to "तपाईं", "kasto" to "कस्तो", "hunuhunchha" to "हुनुहुन्छ",
        "hunuhuncha" to "हुनुहुन्छ", "mero" to "मेरो", "naam" to "नाम",
        "nepal" to "नेपाल", "nepali" to "नेपाली", "ghar" to "घर",
        "aama" to "आमा", "buwa" to "बुवा", "sathi" to "साथी", "saathi" to "साथी",
        "ramro" to "राम्रो", "thik" to "ठीक", "chha" to "छ", "cha" to "छ",
        "ho" to "हो", "haina" to "होइन", "bhayo" to "भयो", "aaja" to "आज",
        "bholi" to "भोलि", "hijo" to "हिजो", "paisa" to "पैसा", "kaam" to "काम",
        "bidesh" to "विदेश", "pardesh" to "परदेश", "samachar" to "समाचार",
        "khabar" to "खबर", "maya" to "माया", "khusi" to "खुसी", "khushi" to "खुसी",
    )
    private val CONS = listOf(
        "chh" to "छ", "ch" to "च", "jh" to "झ", "th" to "थ", "dh" to "ध",
        "ph" to "फ", "bh" to "भ", "sh" to "श", "kh" to "ख", "gh" to "घ",
        "ng" to "ङ", "ny" to "ञ", "k" to "क", "g" to "ग", "j" to "ज",
        "t" to "त", "d" to "द", "n" to "न", "p" to "प", "b" to "ब",
        "m" to "म", "y" to "य", "r" to "र", "l" to "ल", "w" to "व",
        "v" to "व", "s" to "स", "h" to "ह", "f" to "फ", "z" to "ज",
    )
    private val VOWEL_SIGN = listOf(
        "aa" to "ा", "ai" to "ै", "au" to "ौ", "ee" to "ी", "oo" to "ू",
        "a" to "", "i" to "ि", "u" to "ु", "e" to "े", "o" to "ो",
    )
    private val VOWEL = listOf(
        "aa" to "आ", "ai" to "ऐ", "au" to "औ", "ee" to "ई", "oo" to "ऊ",
        "a" to "अ", "i" to "इ", "u" to "उ", "e" to "ए", "o" to "ओ",
    )

    fun convert(input: String): String =
        input.split(Regex("(?<=\\s)|(?=\\s)")).joinToString("") { token ->
            if (token.isBlank()) token
            else WORDS[token.lowercase()] ?: transliterate(token)
        }

    private fun transliterate(word: String): String {
        val w = word.lowercase()
        val sb = StringBuilder()
        var i = 0
        var prevConsonant = false
        while (i < w.length) {
            val rest = w.substring(i)
            val cons = CONS.firstOrNull { rest.startsWith(it.first) }
            if (cons != null) {
                if (prevConsonant) sb.append("्")
                sb.append(cons.second)
                i += cons.first.length
                prevConsonant = true
                continue
            }
            if (prevConsonant) {
                val vs = VOWEL_SIGN.firstOrNull { rest.startsWith(it.first) }
                if (vs != null) {
                    sb.append(vs.second); i += vs.first.length; prevConsonant = false; continue
                }
            } else {
                val v = VOWEL.firstOrNull { rest.startsWith(it.first) }
                if (v != null) { sb.append(v.second); i += v.first.length; continue }
            }
            sb.append(w[i]); i++; prevConsonant = false
        }
        return sb.toString()
    }
}
