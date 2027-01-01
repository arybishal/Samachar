@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.arybishal.samachar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arybishal.samachar.data.OfflineLimits
import com.arybishal.samachar.data.TtsText
import com.arybishal.samachar.data.VoicePack
import com.arybishal.samachar.data.npNum
import com.arybishal.samachar.voice.NepaliVoicePlayer

/**
 * v1.6.0: Nepali voice UI — Settings card (download/delete/speed/test),
 * reader prompt when the pack is missing, and the playback bar.
 * Design tokens match the locked app design (soft tiles, red primary).
 */

val VOICE_SPEEDS = listOf(0.8f to "ढिलो", 1.0f to "सामान्य", 1.15f to "छिटो", 1.3f to "धेरै छिटो")

@Composable
fun VoiceSpeedChips(state: AppState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VOICE_SPEEDS.forEach { (value, label) ->
            CategoryChip(label, NepaliVoicePlayer.speed == value) {
                NepaliVoicePlayer.speed = value
                state.prefs.voiceSpeed = value
            }
        }
    }
}

/** Full card for Settings. */
@Composable
fun NepaliVoiceCard(state: AppState) {
    val p = LocalPalette.current
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        VoicePack.refreshInstalled(context)
        NepaliVoicePlayer.speed = state.prefs.voiceSpeed
    }
    Column(Modifier.fillMaxWidth()
        .glassTint(RoundedCornerShape(18.dp), GlassTokens.CardAlpha).padding(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).glassTint(RoundedCornerShape(12.dp), GlassTokens.ChipAlpha, base = p.soft),
                contentAlignment = Alignment.Center) {
                SIcon(IconKind.LISTEN, p.blue2, 21.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("नेपाली आवाज", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp, color = p.ink)
                Text(
                    when {
                        VoicePack.installed ->
                            "✓ तयार छ • ${OfflineLimits.formatBytes(VoicePack.installedBytes(context))} • इन्टरनेट बिना चल्छ"
                        VoicePack.needsRepairState ->
                            "⚠ आवाज pack अधुरो छ — मर्मत गरेपछि चल्छ"
                        else -> "समाचार स्पष्ट नेपाली आवाजमा सुन्नुहोस्, इन्टरनेट बिना"
                    },
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "एकपटक ${OfflineLimits.formatBytes(VoicePack.ARCHIVE_BYTES)} download गर्नुहोस् " +
                "(WiFi मा गर्नु राम्रो)। त्यसपछि समाचार, कथा र किताब फोनमै बसेर " +
                "offline नेपाली आवाजमा सुनिन्छ। आवाज: Piper नेपाली (CC BY-SA 4.0)।",
            fontFamily = Mukta, fontSize = 12.5.sp, lineHeight = 19.sp, color = p.muted)
        if (VoicePack.downloading) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(progress = { VoicePack.progress },
                color = SamacharColors.Red, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(VoicePack.statusLabel, fontFamily = Mukta, fontSize = 13.sp, color = p.muted)
        }
        if (VoicePack.errorLabel != null && !VoicePack.downloading) {
            Spacer(Modifier.height(10.dp))
            Text(VoicePack.errorLabel!!, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                fontSize = 13.sp, color = SamacharColors.Red)
        }
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                VoicePack.downloading -> VoiceButton("Download रोक्नुहोस्", p.soft, p.ink) {
                    VoicePack.cancelDownload()
                }
                VoicePack.installed -> {
                    VoiceButton("▶ आवाज जाँच्नुहोस्", SamacharColors.Red, Color.White) {
                        NepaliVoicePlayer.play(context, "voice-test", "नेपाली आवाज जाँच",
                            TtsText.sentences(
                                "नमस्ते, यो समाचार एपको नेपाली आवाज हो।",
                                listOf("अब तपाईं समाचार, कथा र किताब यही आवाजमा " +
                                    "इन्टरनेट बिना पनि सुन्न सक्नुहुन्छ।")))
                    }
                    VoiceButton("आवाज हटाउनुहोस्", p.soft, SamacharColors.Red) {
                        NepaliVoicePlayer.releaseEngine()
                        VoicePack.delete(context)
                        state.toast = "नेपाली आवाज हटाइयो"
                    }
                }
                else -> VoiceButton(
                    if (VoicePack.needsRepairState)
                        "🔧 आवाज pack मर्मत गर्नुहोस् (फेरि download)"
                    else "⬇ नेपाली आवाज download (${OfflineLimits.formatBytes(VoicePack.ARCHIVE_BYTES)})",
                    SamacharColors.Blue, Color.White) {
                    VoicePack.startDownload(context) { ok ->
                        state.toast = if (ok) "नेपाली आवाज तयार भयो — अब सुन्नुहोस् थिच्नुहोस्"
                        else "Download भएन, इन्टरनेट जाँच गर्नुहोस्"
                    }
                }
            }
        }
        if (NepaliVoicePlayer.errorLabel != null && !VoicePack.downloading) {
            Spacer(Modifier.height(10.dp))
            Text(NepaliVoicePlayer.errorLabel!!, fontFamily = Mukta,
                fontWeight = FontWeight.Bold, fontSize = 13.sp,
                color = SamacharColors.Red)
            Spacer(Modifier.height(8.dp))
            VoiceButton("🔧 आवाज pack मर्मत (फेरि download)", p.soft, p.blue2) {
                NepaliVoicePlayer.releaseEngine()
                VoicePack.startDownload(context) { ok ->
                    state.toast = if (ok) "मर्मत भयो — आवाज जाँच्नुहोस् थिच्नुहोस्"
                    else "मर्मत भएन, इन्टरनेट जाँच गर्नुहोस्"
                }
            }
        }
        if (VoicePack.installed) {
            Spacer(Modifier.height(14.dp))
            Text("आवाजको गति", fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp, color = p.ink)
            Spacer(Modifier.height(8.dp))
            VoiceSpeedChips(state)
        }
    }
}

@Composable
fun VoiceButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(bg).pressClickable { onClick() }
        .padding(horizontal = 14.dp, vertical = 9.dp)) {
        Text(label, fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp, color = fg)
    }
}

/**
 * Reader prompt shown when the voice pack is not installed yet:
 * download it here, or listen with the phone's own voice meanwhile.
 */
@Composable
fun VoicePromptCard(state: AppState, onUseSystemVoice: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    LaunchedEffect(Unit) { VoicePack.refreshInstalled(context) }
    Column(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
        .padding(14.dp)) {
        Text(if (VoicePack.needsRepairState) "⚠ आवाज pack अधुरो छ" else "🎙 स्पष्ट नेपाली आवाजमा सुन्ने हो?", fontFamily = Mukta,
            fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = p.ink)
        Spacer(Modifier.height(5.dp))
        Text("एकपटक ${OfflineLimits.formatBytes(VoicePack.ARCHIVE_BYTES)} को नेपाली आवाज " +
            "download गरेपछि समाचार offline पनि यही आवाजमा सुनिन्छ। WiFi मा गर्नु राम्रो।",
            fontFamily = Mukta, fontSize = 13.sp, lineHeight = 19.sp, color = p.muted)
        if (VoicePack.downloading) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { VoicePack.progress },
                color = SamacharColors.Red, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(5.dp))
            Text(VoicePack.statusLabel, fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
        }
        if (VoicePack.errorLabel != null && !VoicePack.downloading) {
            Spacer(Modifier.height(8.dp))
            Text(VoicePack.errorLabel!!, fontFamily = Mukta, fontWeight = FontWeight.Bold,
                fontSize = 13.sp, color = SamacharColors.Red)
        }
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (VoicePack.downloading) {
                VoiceButton("रोक्नुहोस्", p.card, p.ink) { VoicePack.cancelDownload() }
            } else {
                VoiceButton(
                    if (VoicePack.needsRepairState) "🔧 मर्मत गर्नुहोस्" else "⬇ नेपाली आवाज download",
                    SamacharColors.Blue, Color.White) {
                    VoicePack.startDownload(context) { ok ->
                        state.toast = if (ok) "नेपाली आवाज तयार भयो — सुन्नुहोस् थिच्नुहोस्"
                        else "Download भएन, इन्टरनेट जाँच गर्नुहोस्"
                    }
                }
            }
            VoiceButton("फोनको आवाजले सुन्नुहोस्", p.card, p.blue2, onUseSystemVoice)
        }
    }
}

/** Playback bar under the reader actions while the Nepali voice is active. */
@Composable
fun VoicePlayerBar(state: AppState, forId: String) {
    if (NepaliVoicePlayer.activeId != forId) return
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().glassTint(RoundedCornerShape(14.dp), GlassTokens.ChipAlpha, base = p.soft)
        .padding(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (NepaliVoicePlayer.preparing) {
                CircularProgressIndicator(color = SamacharColors.Red,
                    modifier = Modifier.size(19.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(9.dp))
                Text("आवाज तयार हुँदैछ…", fontFamily = Mukta, fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp, color = p.ink, modifier = Modifier.weight(1f))
            } else {
                SIcon(IconKind.LISTEN, SamacharColors.Red, 20.dp)
                Spacer(Modifier.width(9.dp))
                Text(
                    if (NepaliVoicePlayer.paused) "रोकिएको छ" else "नेपाली आवाजमा सुन्दै",
                    fontFamily = Mukta, fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp, color = p.ink, modifier = Modifier.weight(1f))
                Text("वाक्य ${npNum(NepaliVoicePlayer.sentenceIndex)}/" +
                    npNum(NepaliVoicePlayer.sentenceCount),
                    fontFamily = Mukta, fontSize = 12.5.sp, color = p.muted)
            }
        }
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            VoiceButton(
                if (NepaliVoicePlayer.paused) "▶ फेरि सुन्नुहोस्" else "⏸ रोक्नुहोस्",
                SamacharColors.Red, Color.White) { NepaliVoicePlayer.togglePause() }
            VoiceButton("⏹ बन्द", p.card, p.ink) { NepaliVoicePlayer.stop() }
        }
        Spacer(Modifier.height(11.dp))
        VoiceSpeedChips(state)
    }
}
