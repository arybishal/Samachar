package com.arybishal.samachar.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.Net
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.npNum
import com.arybishal.samachar.data.timeAgoNp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

// ---------- image loading (memory cache, no extra dependency) ----------
object ImageCache {
    private val cache = LruCache<String, Bitmap>(24 * 1024 * 1024)
    fun get(url: String): Bitmap? = cache.get(url)
    fun put(url: String, bmp: Bitmap) { cache.put(url, bmp) }
}

suspend fun loadBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
    ImageCache.get(url)?.let { return@withContext it }
    var conn: HttpURLConnection? = null
    try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000; readTimeout = 12000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Samachar/1.0")
            instanceFollowRedirects = true
        }
        if (conn.responseCode !in 200..299) return@withContext null
        val bytes = conn.inputStream.use { it.readBytes() }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / (sample * 2) >= 720) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample })
        if (bmp != null) ImageCache.put(url, bmp)
        bmp
    } catch (_: Exception) { null } finally { conn?.disconnect() }
}

@Composable
fun NewsImage(url: String?, modifier: Modifier = Modifier, sourceName: String = "") {
    val p = LocalPalette.current
    var bmp by remember(url) { mutableStateOf(url?.let { ImageCache.get(it) }) }
    LaunchedEffect(url) {
        if (url != null && bmp == null) bmp = loadBitmap(url)
    }
    Box(modifier.background(p.soft), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        } else {
            // honest placeholder: source initial on soft blue (no fake photo)
            Text(sourceName.take(1).ifBlank { "स" }, fontFamily = SerifDevanagari,
                fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = p.blue2.copy(alpha = 0.55f))
        }
    }
}

// ---------- logo ----------
@Composable
fun LogoMark(size: Dp = 38.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(11.dp)).background(SamacharColors.Blue),
        contentAlignment = Alignment.Center) {
        Text("स", fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.58f).sp, color = Color.White)
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height
            val tri = Path().apply {
                moveTo(w, h * 0.62f); lineTo(w, h); lineTo(w * 0.62f, h); close()
            }
            drawPath(tri, SamacharColors.Red)
        }
    }
}

@Composable
fun Wordmark(titleNp: String, subEn: String) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        LogoMark()
        Spacer(Modifier.width(10.dp))
        Column {
            Row {
                Text(titleNp, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp, lineHeight = 26.sp, color = p.blue)
                Text("।", fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp, lineHeight = 26.sp, color = SamacharColors.Red)
            }
            Text(subEn, fontFamily = Mukta, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp,
                letterSpacing = 1.6.sp, color = p.muted)
        }
    }
}

@Composable
fun IconButtonBox(kind: IconKind, onClick: () -> Unit, badgeDot: Boolean = false) {
    val p = LocalPalette.current
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(p.soft).clickable { onClick() },
        contentAlignment = Alignment.Center) {
        SIcon(kind, p.blue, 21.dp)
        if (badgeDot) {
            Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(8.dp)
                .clip(CircleShape).background(SamacharColors.Red)
                .border(1.5.dp, p.card, CircleShape))
        }
    }
}

@Composable
fun SectionHead(title: String, trailing: @Composable (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.size(width = 4.dp, height = 19.dp).clip(RoundedCornerShape(2.dp)).background(SamacharColors.Red))
        Spacer(Modifier.width(8.dp))
        Text(title, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = p.ink)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun CategoryChip(label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (active) SamacharColors.Blue else p.soft)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 8.dp)
    ) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 14.5.sp,
            color = if (active) Color.White else p.ink)
    }
}

@Composable
fun NewsRow(item: NewsItem, onClick: () -> Unit) {
    val p = LocalPalette.current
    val fontScale = LocalFontScale.current
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 11.dp)) {
        NewsImage(item.imageUrl, Modifier.size(width = 96.dp, height = 72.dp).clip(RoundedCornerShape(13.dp)), item.sourceName)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.category, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp, color = SamacharColors.Red)
            Text(item.title, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                fontSize = (16.5f * fontScale / 17.5f).sp,
                lineHeight = (23.5f * fontScale / 17.5f).sp, color = p.ink,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Row {
                Text(item.sourceName, fontFamily = Mukta, fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp, color = p.blue2)
                val ago = timeAgoNp(item.publishedAt)
                if (ago.isNotBlank()) Text("  •  $ago", fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                if (item.dupCount >= 3) Text("  •  ${npNum(item.dupCount)} स्रोतमा", fontFamily = Mukta,
                    fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SamacharColors.Red)
            }
        }
    }
}

@Composable
fun SamacharSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.size(width = 52.dp, height = 31.dp).clip(RoundedCornerShape(999.dp))
            .background(if (checked) SamacharColors.Green else if (p.dark) p.soft else SamacharColors.SwitchOff)
            .clickable { onChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(25.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
fun HeroGradient() {
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0x0006142D), Color(0xE006142D)), startY = 60f)))
}

@Composable
fun RedChip(text: String) {
    Box(Modifier.clip(RoundedCornerShape(7.dp)).background(SamacharColors.Red)
        .padding(horizontal = 9.dp, vertical = 4.dp)) {
        Text(text, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = Color.White)
    }
}

/** Sub-screen top bar with back button (उपयोगी hub tools, पात्रो, radio...). */
@Composable
fun SubBar(titleNp: String, subEn: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().background(p.card).statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonBox(IconKind.BACK, onClick = onBack)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(titleNp, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp, lineHeight = 23.sp, color = p.blue)
            Text(subEn, fontFamily = Mukta, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp,
                letterSpacing = 1.6.sp, color = p.muted)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
}
