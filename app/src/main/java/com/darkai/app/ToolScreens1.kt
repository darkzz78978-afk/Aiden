package com.darkai.app

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
private fun Gap() {
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Label(text: String) {
    Text(text, color = C.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
}

@Composable
private fun GreenSlider(value: Int, range: ClosedFloatingPointRange<Float>, onChange: (Int) -> Unit) {
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.toInt()) },
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = C.green,
            activeTrackColor = C.green,
            inactiveTrackColor = C.track
        )
    )
}

@Composable
fun OverlayScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    ScreenColumn {
        ToolHeader("Overlay AI", Icons.Outlined.Bolt, onBack)
        DCard {
            SettingRow("Floating bubble", "Show a persistent floating bubble on screen", Store.overlayOn.value) {
                OverlayService.setEnabled(ctx, it)
            }
        }
        Muted("Android will ask for the Display over other apps permission the first time.", Modifier.padding(top = 6.dp))
        Gap()
        DCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bubble size", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Muted("${Store.bubbleSize.value}%")
            }
            GreenSlider(Store.bubbleSize.value, 20f..100f) { Store.bubbleSize.value = it }
        }
        Gap()
        DCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Opacity", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Muted("${Store.bubbleOpacity.value}%")
            }
            GreenSlider(Store.bubbleOpacity.value, 20f..100f) { Store.bubbleOpacity.value = it }
        }
        Label("ALLOWED APPS")
        DCard {
            SettingRow("WhatsApp", "", Store.allowWhatsApp.value) { Store.allowWhatsApp.value = it }
            SettingRow("TikTok", "", Store.allowTikTok.value) { Store.allowTikTok.value = it }
            SettingRow("Google Chrome", "", Store.allowChrome.value) { Store.allowChrome.value = it }
        }
        Label("SCREEN PREVIEW")
        DCard {
            Box(Modifier.fillMaxWidth().height(110.dp)) {
                Column(Modifier.align(Alignment.TopStart)) {
                    Box(Modifier.fillMaxWidth(0.6f).height(22.dp).clip(RoundedCornerShape(10.dp)).background(C.border))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(0.45f).height(22.dp).clip(RoundedCornerShape(10.dp)).background(C.border))
                }
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size((20 + Store.bubbleSize.value * 0.4f).dp)
                        .alpha(Store.bubbleOpacity.value / 100f)
                        .clip(CircleShape)
                        .background(C.green),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Bolt, null, tint = C.greenDark) }
            }
            Muted("Tap the bubble anytime to trigger AI tools", Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun SpellScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var word by remember { mutableStateOf("") }
    ScreenColumn {
        ToolHeader("Spell check", Icons.Outlined.Spellcheck, onBack)
        DCard {
            SettingRow("Live spell check", "Scan and highlight spelling errors across apps", Store.spellOn.value) {
                Store.spellOn.value = it
            }
        }
        Muted("Needs DARK AI turned on in Accessibility settings.", Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(6.dp))
        OutlineBtn("Open Accessibility settings") {
            ctx.startActivity(
                Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Gap()
        DCard {
            Text("Check style", color = C.muted, fontSize = 14.sp)
            SettingRow("Auto-fix typos", "Correct misspellings automatically", Store.autoFix.value) { Store.autoFix.value = it }
            SettingRow("Warn before sending", "Alert you when errors are detected", Store.warnBeforeSend.value) {
                Store.warnBeforeSend.value = it
            }
        }
        Gap()
        DCard {
            Text("Recent fixes", color = C.muted, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            if (Store.fixes.isEmpty()) Muted("No fixes yet.")
            Store.fixes.take(10).forEach { f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f, color = C.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Check, null, tint = C.green, modifier = Modifier.size(18.dp))
                }
            }
        }
        Gap()
        DCard {
            Text("Custom words", color = C.muted, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            if (Store.words.isEmpty()) Muted("Words you add are never flagged as mistakes.")
            else Text(Store.words.joinToString(", "), color = C.text, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DField(word, { word = it }, "Custom word", Modifier.weight(1f))
                OutlineBtn("Add") { Store.addWord(word); word = "" }
            }
        }
    }
}

private fun ago(t: Long): String {
    val m = (System.currentTimeMillis() - t) / 60000
    return when {
        m < 1 -> "just now"
        m < 60 -> "$m min ago"
        m < 1440 -> "${m / 60} h ago"
        else -> "${m / 1440} d ago"
    }
}

@Composable
fun RepliesScreen(onBack: () -> Unit) {
    val clip = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(-1) }
    var editText by remember { mutableStateOf("") }
    var test by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    ScreenColumn {
        ToolHeader("Smart replies", Icons.Outlined.ChatBubbleOutline, onBack) {
            DSwitch(Store.repliesOn.value) { Store.repliesOn.value = it }
        }
        Text("Drafts waiting (${Store.drafts.size})", color = C.muted, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        if (Store.drafts.isEmpty()) {
            Muted("No drafts yet. New messages in allowed apps will get a suggested reply here.")
        }
        Store.drafts.forEachIndexed { i, d ->
            DCard(Modifier.padding(bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text("${d.app} \u2022 ${d.who}", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Muted(ago(d.time))
                }
                Muted("Received: \"${d.received}\"", Modifier.padding(vertical = 4.dp))
                if (editing == i) {
                    DField(editText, { editText = it }, "Edit reply", Modifier.fillMaxWidth(), singleLine = false, minLines = 2)
                } else {
                    Text(d.reply, color = C.text, fontSize = 16.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineBtn("Copy") { clip.setText(AnnotatedString(if (editing == i) editText else d.reply)) }
                    if (editing == i) {
                        OutlineBtn("Save") {
                            Store.drafts[i] = d.copy(reply = editText)
                            editing = -1
                        }
                    } else {
                        OutlineBtn("Edit") { editing = i; editText = d.reply }
                    }
                    OutlineBtn("Dismiss") { Store.removeDraft(i); editing = -1 }
                }
            }
        }
        Label("TRY IT")
        DCard {
            Muted("Paste a message you received and get a suggested reply.")
            Spacer(Modifier.height(8.dp))
            DField(test, { test = it }, "Paste a message", Modifier.fillMaxWidth(), singleLine = false, minLines = 2)
            Spacer(Modifier.height(10.dp))
            GreenButton(if (busy) "Thinking..." else "Suggest reply") {
                if (test.isBlank() || busy) return@GreenButton
                busy = true
                msg = ""
                scope.launch {
                    val r = Gemini.suggestReply(test)
                    busy = false
                    if (r.error != null) {
                        msg = r.error
                    } else {
                        Store.addDraft(Draft("Manual", "You", test, r.text, System.currentTimeMillis()))
                        test = ""
                    }
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = C.red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Label("REPLY TONE")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Casual", "Friendly", "Formal").forEach { t ->
                Pill(t, Store.tone.value == t) { Store.tone.value = t }
            }
        }
    }
}
