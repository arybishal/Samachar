@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import android.content.ComponentName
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
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.arybishal.samachar.data.*
import com.arybishal.samachar.radio.RadioService
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.launch

// ================= Radio =================
@Composable
fun RadioScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var stations by remember { mutableStateOf<List<RadioData.Station>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var favs by remember { mutableStateOf(state.prefs.radioFavs) }
    var showFavsOnly by remember { mutableStateOf(false) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var playingUuid by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        stations = RadioData.fetchStations()
        loading = false
    }
    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, RadioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                isPlaying = c.isPlaying
                playingUuid = c.currentMediaItem?.mediaId
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                    override fun onPlaybackStateChanged(s: Int) {
                        buffering = s == Player.STATE_BUFFERING
                    }
                    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                        playingUuid = item?.mediaId
                    }
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        state.toast = "यो station अहिले बजेको छैन, अर्को प्रयास गर्नुहोस्"
                        isPlaying = false; buffering = false
                    }
                })
            } catch (_: Exception) { }
        }, MoreExecutors.directExecutor())
        onDispose { /* keep service playing in background */ }
    }

    fun play(station: RadioData.Station) {
        val c = controller
        if (c == null) { state.toast = "Player तयार हुँदैछ, एकछिन पर्खनुहोस्"; return }
        if (playingUuid == station.uuid) {
            if (c.isPlaying) c.pause() else c.play()
            return
        }
        val item = MediaItem.Builder()
            .setMediaId(station.uuid)
            .setUri(station.streamUrl)
            .setMediaMetadata(MediaMetadata.Builder()
                .setTitle(station.name)
                .setArtist("Samachar Radio")
                .apply { station.favicon?.let { setArtworkUri(Uri.parse(it)) } }
                .build())
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.play()
        playingUuid = station.uuid
        scope.launch { RadioData.reportPlay(station.uuid) }
    }

    val filtered = stations.filter {
        (!showFavsOnly || it.uuid in favs) &&
            (query.isBlank() || it.name.contains(query, true) || it.tags.contains(query, true))
    }
    val nowPlaying = stations.firstOrNull { it.uuid == playingUuid }

    Column(Modifier.fillMaxSize()) {
        SubBar("रेडियो", "RADIO NEPAL", onBack)
        Text("📻 Live radio का लागि इन्टरनेट चाहिन्छ — offline बज्दैन।", fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SamacharColors.Red, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(13.dp), GlassTokens.ChipAlpha, base = p.soft)
                .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SIcon(IconKind.SEARCH, p.muted, 19.dp)
                Spacer(Modifier.width(9.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Station खोज्नुहोस्…", fontFamily = Mukta,
                        fontSize = 15.sp, color = p.muted)
                    BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = TextStyle(fontFamily = Mukta, fontSize = 15.sp, color = p.ink),
                        modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryChip("सबै station", !showFavsOnly) { showFavsOnly = false }
                CategoryChip("♥ मनपर्ने (${npNum(favs.size)})", showFavsOnly) { showFavsOnly = true }
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                loading -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = SamacharColors.Red)
                    Spacer(Modifier.height(12.dp))
                    Text("नेपालका radio station लोड हुँदैछ…", fontFamily = Mukta, color = p.muted)
                }
                stations.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text("Station लोड हुन सकेन", fontFamily = Mukta,
                        fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = p.ink)
                    Text("इन्टरनेट जाँच गरेर फेरि खोल्नुहोस्।", fontFamily = Mukta, color = p.muted)
                }
                filtered.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text(if (showFavsOnly) "मनपर्ने station छैन" else "Station भेटिएन",
                        fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp, color = p.ink)
                    Text(if (showFavsOnly) "Station मा ♥ थिचेर मनपर्ने बनाउनुहोस्।"
                        else "अर्को नामले खोज्नुहोस्।", fontFamily = Mukta, color = p.muted)
                }
                else -> LazyColumn(state = state.listState("radio"), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    item {
                        Text("${npNum(filtered.size)} station • stream station कै server बाट",
                            fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(filtered, key = { it.uuid }) { st ->
                        val active = st.uuid == playingUuid
                        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)
                            .border(1.5.dp, if (active) SamacharColors.Red else p.line,
                                RoundedCornerShape(16.dp))
                            .glassTint(RoundedCornerShape(16.dp), GlassTokens.CardAlpha)
                            .clickable { play(st) }.padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp))
                                .background(if (active) SamacharColors.Red else p.soft),
                                contentAlignment = Alignment.Center) {
                                if (active && buffering) {
                                    CircularProgressIndicator(color = Color.White,
                                        modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                } else {
                                    SIcon(if (active && isPlaying) IconKind.PAUSE else IconKind.PLAY,
                                        if (active) Color.White else p.blue2, 22.dp)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(st.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp, color = p.ink, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(listOfNotNull(
                                    st.tags.split(",").firstOrNull()?.trim()?.ifBlank { null },
                                    if (st.bitrate > 0) "${npNum(st.bitrate)} kbps" else null,
                                    if (active && isPlaying) "बजिरहेको छ" else null,
                                ).joinToString(" • "), fontFamily = Mukta, fontSize = 12.5.sp,
                                    color = if (active) SamacharColors.Red else p.muted,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(Modifier.size(38.dp).glassTint(CircleShape, GlassTokens.ChipAlpha, base = p.soft).clickable {
                                favs = if (st.uuid in favs) favs - st.uuid else favs + st.uuid
                                state.prefs.radioFavs = favs
                            }, contentAlignment = Alignment.Center) {
                                SIcon(IconKind.HEART,
                                    if (st.uuid in favs) SamacharColors.Red else p.muted,
                                    19.dp, filled = st.uuid in favs)
                            }
                        }
                    }
                }
            }
        }
        // now playing bar
        if (nowPlaying != null) {
            Row(Modifier.fillMaxWidth().background(SamacharColors.Blue)
                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                SIcon(IconKind.RADIO, Color.White, 24.dp)
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(nowPlaying.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp, color = Color.White, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text(if (buffering) "लोड हुँदैछ…" else if (isPlaying) "Live बजिरहेको छ • background मा पनि बज्छ"
                        else "रोकिएको छ", fontFamily = Mukta, fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.85f))
                }
                Box(Modifier.size(46.dp).clip(CircleShape).background(SamacharColors.Red)
                    .clickable { play(nowPlaying) }, contentAlignment = Alignment.Center) {
                    if (buffering) CircularProgressIndicator(color = Color.White,
                        modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    else SIcon(if (isPlaying) IconKind.PAUSE else IconKind.PLAY, Color.White, 22.dp)
                }
            }
        }
    }
}

// ================= TV Live (official only) =================
@Composable
fun TvScreen(state: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        SubBar("TV Live", "NEPALI TV", onBack)
        Text("📺 TV Live का लागि इन्टरनेट चाहिन्छ — offline चल्दैन।", fontFamily = Mukta, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SamacharColors.Red, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        LazyColumn(state = state.listState("tv"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp)) {
            item {
                Text("Channel हरूको आधिकारिक live page / YouTube बाट हेर्नुहोस्।",
                    fontFamily = Mukta, fontSize = 13.5.sp, color = p.muted)
                Spacer(Modifier.height(14.dp))
            }
            items(TvData.CHANNELS, key = { it.name }) { ch ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    
                    .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha)
                    .clickable { openOriginal(context, ch.url) }.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(p.heroCard),
                        contentAlignment = Alignment.Center) {
                        SIcon(IconKind.TV, Color.White, 26.dp)
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ch.name, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.5.sp, color = p.ink)
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(SamacharColors.Red)
                                .padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Text("LIVE", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp, color = Color.White)
                            }
                        }
                        Text(ch.note, fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
                    }
                    SIcon(IconKind.EXTERNAL, p.muted, 19.dp)
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text(TvData.SOURCE_NOTE, fontFamily = Mukta, fontSize = 12.sp, color = p.muted)
            }
        }
    }
}
