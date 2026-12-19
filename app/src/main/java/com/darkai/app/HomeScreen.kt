package com.darkai.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun Gap() {
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun CardRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun RowScope.ToolCard(
    icon: ImageVector,
    title: String,
    desc: String,
    extra: String,
    extraColor: Color,
    highlighted: Boolean,
    toggleOn: Boolean?,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    DCard(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        tint = if (highlighted) C.greenTint else C.card,
        borderColor = if (highlighted) Color(0xFF0F6E56) else C.border,
        onClick = onClick
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = C.green, modifier = Modifier.size(26.dp))
            Spacer(Modifier.weight(1f))
            if (toggleOn != null) DSwitch(toggleOn, onToggle)
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Text(desc, color = C.muted, fontSize = 13.sp)
        if (extra.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(extra, color = extraColor, fontSize = 13.sp)
        }
    }
}

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val left = Store.limit() - Store.spent()
    ScreenColumn {
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(C.green),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Bolt, null, tint = C.greenDark) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row {
                    Text("DARK ", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    Text("AI", color = C.green, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
                Text(
                    if (Store.overlayOn.value) "● Active" else "● Ready",
                    color = if (Store.overlayOn.value) C.green else C.muted,
                    fontSize = 13.sp
                )
            }
            Icon(Icons.Outlined.Notifications, null, tint = C.muted)
        }
        Muted("Your tools", Modifier.padding(bottom = 10.dp))

        CardRow {
            ToolCard(
                Icons.Outlined.Bolt, "Overlay AI", "Runs in background", "", C.green,
                Store.overlayOn.value, Store.overlayOn.value, { OverlayService.setEnabled(ctx, it) }
            ) { onOpen("overlay") }
            ToolCard(
                Icons.Outlined.Spellcheck, "Spell check", "Auto-scans typing", "", C.green,
                false, Store.spellOn.value, { Store.spellOn.value = it }
            ) { onOpen("spell") }
        }
        CardRow {
            ToolCard(
                Icons.Outlined.ChatBubbleOutline, "Smart replies", "Reads chat, suggests reply",
                "${Store.drafts.size} drafts waiting", C.amber,
                false, null, {}
            ) { onOpen("replies") }
            ToolCard(
                Icons.Outlined.AccountBalanceWallet, "Budget", "Expenses and monthly limit",
                "GYD ${money(left)} left", C.green,
                false, null, {}
            ) { onOpen("budget") }
        }
        CardRow {
            ToolCard(
                Icons.Outlined.Mail, "Bank emails", "Adds up what you spent",
                "${Store.txns.size} receipts parsed", C.muted,
                false, null, {}
            ) { onOpen("bank") }
            ToolCard(
                Icons.Outlined.Call, "Call answering", "AI picks up after ${Store.callDelay.value} sec", "", C.muted,
                false, null, {}
            ) { onOpen("calls") }
        }
    }
}

private fun iconFor(kind: String): ImageVector = when (kind) {
    "spell" -> Icons.Outlined.Spellcheck
    "reply" -> Icons.Outlined.ChatBubbleOutline
    "bank" -> Icons.Outlined.Mail
    "budget" -> Icons.Outlined.AccountBalanceWallet
    "call" -> Icons.Outlined.Call
    else -> Icons.Outlined.Bolt
}

@Composable
fun HistoryScreen() {
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    ScreenColumn {
        Text("History", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Gap()
        if (Store.history.isEmpty()) {
            Muted("Nothing yet. Spell fixes, reply drafts, parsed bank alerts and expenses will show up here.")
        }
        Store.history.forEach { h ->
            DCard(Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconFor(h.kind), null, tint = C.green, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(h.text, color = C.text, fontSize = 15.sp)
                        Muted(fmt.format(Date(h.time)))
                    }
                }
            }
        }
    }
}

private fun openSettings(ctx: Context, action: String, withPackage: Boolean = false) {
    val i = Intent(action)
    if (withPackage) i.data = Uri.parse("package:" + ctx.packageName)
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (e: Exception) { }
}

@Composable
private fun PermRow(title: String, status: String, good: Boolean, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = C.text, fontSize = 15.sp)
            Text(status, color = if (good) C.green else C.amber, fontSize = 13.sp)
        }
        OutlineBtn("Open") { onOpen() }
    }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    var key by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(Store.apiKey.isNotEmpty()) }
    var tick by remember { mutableStateOf(0) }
    val overlayOk = remember(tick) { android.provider.Settings.canDrawOverlays(ctx) }
    val notifOk = remember(tick) {
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    }
    val accOk = remember(tick) {
        (android.provider.Settings.Secure.getString(
            ctx.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: "").contains(ctx.packageName)
    }
    ScreenColumn {
        Text("Settings", color = C.text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Gap()
        DCard {
            Text("Gemini API key", color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Muted("Get a free key at aistudio.google.com. It is stored encrypted on this phone only.")
            Spacer(Modifier.height(10.dp))
            DField(key, { key = it }, "Paste your key", Modifier.fillMaxWidth(), password = true)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineBtn("Save") {
                    if (key.isNotBlank()) { Store.apiKey = key; key = ""; saved = true }
                }
                if (saved) OutlineBtn("Remove") { Store.apiKey = ""; saved = false }
                Text(
                    if (saved) "Key saved" else "No key yet",
                    color = if (saved) C.green else C.muted, fontSize = 13.sp
                )
            }
        }
        Gap()
        DCard {
            Text("Chat search", color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            SettingRow(
                "Use Google Search grounding",
                "Turn on only if your key supports it. Otherwise the free fallback search is used.",
                Store.grounding.value
            ) { Store.grounding.value = it }
        }
        Gap()
        DCard {
            Text("Reply tone", color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Casual", "Friendly", "Formal").forEach { t ->
                    Pill(t, Store.tone.value == t) { Store.tone.value = t }
                }
            }
        }
        Gap()
        DCard {
            Text("Permissions", color = C.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            PermRow("Display over other apps", if (overlayOk) "On" else "Off", overlayOk) {
                openSettings(ctx, android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true)
            }
            PermRow("Accessibility (spell check)", if (accOk) "On" else "Off", accOk) {
                openSettings(ctx, android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
            }
            PermRow("Notification access", if (notifOk) "On" else "Off", notifOk) {
                openSettings(ctx, android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            }
            PermRow("Battery: set to Unrestricted", "Recommended", false) {
                openSettings(ctx, android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }
            Spacer(Modifier.height(8.dp))
            OutlineBtn("Refresh status") { tick++ }
        }
    }
}
