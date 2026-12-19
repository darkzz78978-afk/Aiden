package com.darkai.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        window.statusBarColor = 0xFF0D1117.toInt()
        window.navigationBarColor = 0xFF0F141E.toInt()
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { DarkTheme { AppRoot() } }
    }
}

@Composable
fun AppRoot() {
    var tab by remember { mutableStateOf("home") }
    var tool by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = tool != null) { tool = null }
    Scaffold(
        containerColor = C.bg,
        bottomBar = { NavBar(tab) { tab = it; tool = null } }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val t = tool
            if (t != null) {
                ToolHost(t) { tool = null }
            } else {
                when (tab) {
                    "home" -> HomeScreen { tool = it }
                    "history" -> HistoryScreen()
                    "ai" -> AiScreen()
                    else -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
fun ToolHost(name: String, onBack: () -> Unit) {
    when (name) {
        "overlay" -> OverlayScreen(onBack)
        "spell" -> SpellScreen(onBack)
        "replies" -> RepliesScreen(onBack)
        "budget" -> BudgetScreen(onBack)
        "bank" -> BankScreen(onBack)
        "calls" -> CallsScreen(onBack)
        else -> Unit
    }
}

@Composable
fun NavBar(tab: String, onTab: (String) -> Unit) {
    NavigationBar(containerColor = C.nav) {
        val items = listOf(
            Triple("home", "Home", Icons.Outlined.Home),
            Triple("history", "History", Icons.Outlined.History),
            Triple("ai", "AI", Icons.Outlined.Bolt),
            Triple("settings", "Settings", Icons.Outlined.Settings)
        )
        items.forEach { (id, label, icon) ->
            NavigationBarItem(
                selected = tab == id,
                onClick = { onTab(id) },
                icon = { Icon(icon, label) },
                label = { Text(label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = C.green,
                    selectedTextColor = C.green,
                    unselectedIconColor = C.muted,
                    unselectedTextColor = C.muted,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
