package com.darkai.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Expense(val title: String, val whenText: String, val amount: Double, val cat: String)
data class Draft(val app: String, val who: String, val received: String, val reply: String, val time: Long)
data class Txn(val id: String, val merchant: String, val date: String, val amount: Double, val status: String, val bank: String)
data class HistoryItem(val kind: String, val text: String, val time: Long)
data class MissedCall(val who: String, val whenText: String, val summary: String)

fun money(v: Double): String = String.format(Locale.US, "%,.0f", v)

interface Pref { fun load() }

class BoolPref(private val key: String, private val def: Boolean) : Pref {
    private val st = mutableStateOf(def)
    override fun load() { st.value = Store.prefs.getBoolean(key, def) }
    var value: Boolean
        get() = st.value
        set(v) { st.value = v; Store.prefs.edit().putBoolean(key, v).apply() }
}

class IntPref(private val key: String, private val def: Int) : Pref {
    private val st = mutableStateOf(def)
    override fun load() { st.value = Store.prefs.getInt(key, def) }
    var value: Int
        get() = st.value
        set(v) { st.value = v; Store.prefs.edit().putInt(key, v).apply() }
}

class StrPref(private val key: String, private val def: String) : Pref {
    private val st = mutableStateOf(def)
    override fun load() { st.value = Store.prefs.getString(key, def) ?: def }
    var value: String
        get() = st.value
        set(v) { st.value = v; Store.prefs.edit().putString(key, v).apply() }
}

object Store {
    lateinit var prefs: SharedPreferences
    private lateinit var secure: SharedPreferences
    private var ready = false

    val overlayOn = BoolPref("overlayOn", false)
    val bubbleSize = IntPref("bubbleSize", 60)
    val bubbleOpacity = IntPref("bubbleOpacity", 80)
    val allowWhatsApp = BoolPref("allowWA", true)
    val allowTikTok = BoolPref("allowTT", true)
    val allowChrome = BoolPref("allowCH", false)

    val spellOn = BoolPref("spellOn", true)
    val autoFix = BoolPref("autoFix", false)
    val warnBeforeSend = BoolPref("warn", true)

    val repliesOn = BoolPref("repliesOn", true)
    val tone = StrPref("tone", "Casual")

    val monthlyLimit = StrPref("limit", "25000")
    val bankScanOn = BoolPref("bankOn", true)

    val callOn = BoolPref("callOn", false)
    val callDelay = IntPref("callDelay", 10)
    val greeting = StrPref("greeting", "Hey, I am busy right now. Leave a message and I will get back to you.")

    val webSearch = BoolPref("webSearch", true)
    val grounding = BoolPref("grounding", false)

    private val allPrefs: List<Pref> = listOf(
        overlayOn, bubbleSize, bubbleOpacity, allowWhatsApp, allowTikTok, allowChrome,
        spellOn, autoFix, warnBeforeSend, repliesOn, tone, monthlyLimit, bankScanOn,
        callOn, callDelay, greeting, webSearch, grounding
    )

    val expenses = mutableStateListOf<Expense>()
    val drafts = mutableStateListOf<Draft>()
    val txns = mutableStateListOf<Txn>()
    val history = mutableStateListOf<HistoryItem>()
    val fixes = mutableStateListOf<String>()
    val words = mutableStateListOf<String>()
    val missed = mutableStateListOf<MissedCall>()

    var apiKey: String
        get() = if (ready) secure.getString("apiKey", "") ?: "" else ""
        set(v) { secure.edit().putString("apiKey", v.trim()).apply() }

    fun init(ctx: Context) {
        if (ready) return
        val app = ctx.applicationContext
        prefs = app.getSharedPreferences("darkai", Context.MODE_PRIVATE)
        secure = try {
            val mk = MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                app, "darkai_secure", mk,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            app.getSharedPreferences("darkai_secure_fallback", Context.MODE_PRIVATE)
        }
        allPrefs.forEach { it.load() }
        loadAll()
        ready = true
    }

    fun nowText(): String = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(D
