package com.arybishal.samachar.ui

import androidx.compose.animation.core.spring

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.foundation.gestures.rememberDraggableState

import androidx.compose.foundation.gestures.draggable

import androidx.compose.foundation.gestures.Orientation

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.ArticleExtract
import com.arybishal.samachar.data.Net
import com.arybishal.samachar.data.NewsItem
import com.arybishal.samachar.data.npNum
import com.arybishal.samachar.data.timeAgoNp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

// ---------- image loading (memory cache, no extra dependency) ----------
object ImageCache {
    // Byte-sized cache (v1.2.0 perf fix: without sizeOf, LruCache counts
    // entries, so the old "24MB" cache was effectively unbounded -> OOM/lag).
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 8).toInt()
        .coerceIn(8 * 1024 * 1024, 48 * 1024 * 1024)
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    fun get(url: String): Bitmap? = cache.get(url)
    fun put(url: String, bmp: Bitmap) { if (bmp.byteCount <= maxBytes) cache.put(url, bmp) }
    @Volatile var diskDir: java.io.File? = null
    fun diskFile(url: String): java.io.File? {
        val dir = diskDir ?: return null
        return java.io.File(dir, url.hashCode().toString(16) + ".img")
    }
}

suspend fun loadBitmap(url: String, targetWidth: Int = 720): Bitmap? = withContext(Dispatchers.IO) {
    val key = "$url@$targetWidth"
    ImageCache.get(key)?.let { return@withContext it }
    // disk cache (survives restart; capped, oldest pruned)
    try {
        ImageCache.diskFile(key)?.takeIf { it.exists() && it.length() > 0 }?.let { f ->
            BitmapFactory.decodeFile(f.absolutePath)?.let { bmp ->
                ImageCache.put(key, bmp); return@withContext bmp
            }
        }
    } catch (_: Exception) { }
    // Security (v1.4.0): https only (http upgraded), public hosts only,
    // redirects followed manually with re-validation, streaming size cap.
    var current = when {
        url.startsWith("https://") -> url
        url.startsWith("http://") -> "https://" + url.removePrefix("http://")
        else -> return@withContext null
    }
    var bytes: ByteArray? = null
    var hops = 0
    while (bytes == null && hops < 4) {
        hops++
        if (!ArticleExtract.isSafePublicUrl(current)) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000; readTimeout = 10000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Samachar/1.4.0")
                instanceFollowRedirects = false
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location") ?: return@withContext null
                val next = try { URL(URL(current), loc).toString() }
                    catch (_: Exception) { return@withContext null }
                current = if (next.startsWith("http://"))
                    "https://" + next.removePrefix("http://") else next
                continue
            }
            if (code !in 200..299) return@withContext null
            if (conn.contentLength > 8 * 1024 * 1024) return@withContext null
            bytes = conn.inputStream.use { input ->
                val buf = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                    if (buf.size() > 8 * 1024 * 1024) return@withContext null
                }
                buf.toByteArray()
            }
        } catch (_: Exception) { return@withContext null } finally { conn?.disconnect() }
    }
    val imgBytes = bytes ?: return@withContext null
    try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size, opts)
        var sample = 1
        while (opts.outWidth / (sample * 2) >= targetWidth) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 })
        if (bmp != null) {
            ImageCache.put(key, bmp)
            try {
                ImageCache.diskFile(key)?.let { f ->
                    f.parentFile?.mkdirs()
                    f.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 82, out) }
                    pruneDiskCache()
                }
            } catch (_: Exception) { }
        }
        bmp
    } catch (_: Exception) { null }
}

/** Prefetch news images into the disk cache for offline reading (v1.4.0). */
suspend fun prefetchImages(urls: List<String>, max: Int = 120,
                           onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }) {
    val targets = urls.filter { it.isNotBlank() }.distinct().take(max)
    val semaphore = kotlinx.coroutines.sync.Semaphore(4)
    val done = java.util.concurrent.atomic.AtomicInteger(0)
    kotlinx.coroutines.coroutineScope {
        targets.map { u ->
            async {
                semaphore.withPermit { loadBitmap(u) }
                onProgress(done.incrementAndGet(), targets.size)
            }
        }.forEach { it.await() }
    }
}

fun pruneDiskCache() {
    val dir = ImageCache.diskDir ?: return
    val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
    var total = files.sumOf { it.length() }
    val cap = 40L * 1024 * 1024
    for (f in files) { if (total <= cap) break; total -= f.length(); f.delete() }
}

@Composable
fun NewsImage(url: String?, modifier: Modifier = Modifier, sourceName: String = "",
              targetWidth: Int = 720) {
    val p = LocalPalette.current
    var bmp by remember(url, targetWidth) {
        mutableStateOf(url?.let { ImageCache.get("$it@$targetWidth") })
    }
    LaunchedEffect(url, targetWidth) {
        if (url != null && bmp == null) bmp = loadBitmap(url, targetWidth)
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
fun IconButtonBox(kind: IconKind, onClick: () -> Unit, badgeDot: Boolean = false, label: String = iconLabel(kind), plain: Boolean = false) {
    val p = LocalPalette.current
    // v2.0.5: 48dp touch target, 40dp visual box unchanged, TalkBack label
    Box(Modifier.size(48.dp).pressClickable(label = label) { onClick() },
        contentAlignment = Alignment.Center) {
        // v2.0.6 user order: plain icon, no box/circle background when plain
        Box((if (plain) Modifier.size(40.dp)
             else Modifier.size(40.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft)),
            contentAlignment = Alignment.Center) {
            SIcon(kind, p.blue, if (plain) 24.dp else 21.dp)
            if (badgeDot) {
                Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(8.dp)
                    .clip(CircleShape).background(SamacharColors.Red)
                    .border(1.5.dp, p.card, CircleShape))
            }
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
        contentAlignment = Alignment.Center,
        modifier = (if (active) Modifier.clip(RoundedCornerShape(999.dp))
            .background(SamacharColors.Blue.copy(alpha = 0.88f)) // R5 readable selected
         else Modifier.glassTint(RoundedCornerShape(999.dp), GlassTokens.ChipAlpha, base = p.soft))
            .heightIn(min = 48.dp)
            .pressClickable(role = Role.Tab, label = label, selectedState = active) { onClick() }
            .padding(horizontal = 15.dp, vertical = 8.dp)
    ) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 14.5.sp,
            color = if (active) Color.White else p.ink, maxLines = 1, softWrap = false) // R6 chips never wrap
    }
}

@Composable
fun NewsRow(item: NewsItem, onClick: () -> Unit) {
    val p = LocalPalette.current
    val fontScale = LocalFontScale.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)
        .glassTint(RoundedCornerShape(20.dp), GlassTokens.CardAlpha)
        .semantics(mergeDescendants = true) {
            contentDescription = "${item.title}, ${item.sourceName}, ${timeAgoNp(item.publishedAt)}"
        }
        .pressClickable { onClick() }.padding(10.dp)) {
        NewsImage(item.imageUrl, Modifier.size(width = 96.dp, height = 72.dp).clip(RoundedCornerShape(13.dp)), item.sourceName, targetWidth = 320)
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

/** R13 translucent iPhone glass toggle: glass track (green tint 0.62 ON /
 *  neutral 0.34 OFF), glass thumb (white 0.94) with specular rim, spring
 *  slide on tap and drag-thumb (release commits by midpoint). Same state
 *  everywhere it is used; no stock Material switch. Launch-safe: pure
 *  Compose animation, no backdrop recording. */
@Composable
fun SamacharSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val haptic = rememberHaptic()
    val reduced = rememberReducedMotion()
    var dragX by remember { mutableStateOf<Float?>(null) }
    val target = if (checked) 20f else 0f // FileSpace exact travel
    val offset by animateFloatAsState(
        targetValue = dragX ?: target,
        animationSpec = if (reduced) spring(dampingRatio = 1f, stiffness = 10000f)
            else spring(dampingRatio = 0.75f, stiffness = 600f), // FileSpace exact spring
        label = "glassToggle",
    )
    val track = if (checked) Color(0xFF30C453).copy(alpha = 0.62f) // FileSpace exact
        else (if (p.dark) Color.White else SamacharColors.SwitchOff).copy(alpha = 0.34f)
    // v2.0.5: 48dp touch height, Switch role/state, haptic, flick commits
    Box(
        Modifier.size(width = 51.dp, height = 48.dp)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .pressClickable(role = Role.Switch, selectedState = checked) { haptic(); onChange(!checked) }
            .draggable(
                state = rememberDraggableState { delta ->
                    val cur = dragX ?: target
                    dragX = (cur + delta / 2.2f).coerceIn(0f, 20f)
                },
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val v = dragX ?: target
                    dragX = null
                    val want = when {
                        velocity > 800f -> true
                        velocity < -800f -> false
                        else -> v >= 10f
                    }
                    if (want != checked) { haptic(); onChange(want) }
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.size(width = 51.dp, height = 31.dp).clip(RoundedCornerShape(999.dp)) // FileSpace exact
                .background(track)
                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier.graphicsLayer { translationX = (2f + offset) * density }
                    .size(27.dp).clip(CircleShape) // FileSpace exact thumb
                    .background(Color.White.copy(alpha = 0.94f))
                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            )
        }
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

/** Sub-screen top bar: registers spec; AppRoot renders glass sibling above
 *  recorded content (crash-safe topology). Spacer keeps layout identical. */
@Composable
fun SubBar(titleNp: String, subEn: String, onBack: () -> Unit) {
    val slot = LocalTopBarSlot.current
    val spec = TopBarSpec(titleNp, subEn, isSub = true)
    androidx.compose.runtime.SideEffect { if (slot != null && slot.spec != spec) slot.spec = spec }
    if (slot == null) {
        val p = LocalPalette.current
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButtonBox(IconKind.BACK, onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(titleNp, fontFamily = SerifDevanagari, fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp, color = p.blue)
        }
    } else {
        Spacer(Modifier.statusBarsPadding().height(72.dp))
    }
}

/** v2.0.5 cold-load skeleton: exact final sizes, no shimmer (reduced-motion safe). */
@Composable
fun HomeSkeleton() {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(212.dp).clip(RoundedCornerShape(20.dp)).background(p.soft))
        Spacer(Modifier.height(16.dp))
        repeat(4) {
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)
                .glassTint(RoundedCornerShape(20.dp), GlassTokens.CardAlpha).padding(10.dp)) {
                Box(Modifier.size(width = 96.dp, height = 72.dp).clip(RoundedCornerShape(13.dp)).background(p.soft))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(0.35f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(p.soft))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(p.soft))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(p.soft))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("ताजा समाचार लोड हुँदैछ…", fontFamily = Mukta, color = p.muted,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}
