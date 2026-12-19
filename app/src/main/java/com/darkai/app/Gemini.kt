package com.darkai.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Source(val title: String, val url: String)
data class Snippet(val title: String, val url: String, val text: String)
data class AiReply(val text: String, val sources: List<Source>, val error: String?)

object Gemini {
    const val MODEL = "gemini-3.5-flash-lite"
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    private fun post(url: String, key: String, body: String): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 15000
        c.readTimeout = 40000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        c.outputStream.use { it.write(body.toByteArray()) }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        return Pair(code, text)
    }

    suspend fun ask(prompt: String, system: String = "", grounding: Boolean = false): AiReply =
        withContext(Dispatchers.IO) {
            val key = Store.apiKey
            if (key.isBlank()) {
                return@withContext AiReply("", emptyList(), "Add your Gemini API key in Settings first.")
            }
            try {
                val part = JSONObject().put("text", prompt)
                val content = JSONObject().put("role", "user").put("parts", JSONArray().put(part))
                val body = JSONObject().put("contents", JSONArray().put(content))
                if (system.isNotBlank()) {
                    val sp = JSONObject().put("text", system)
                    body.put("systemInstruction", JSONObject().put("parts", JSONArray().put(sp)))
                }
                if (grounding) {
                    body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                }
                val (code, raw) = post(BASE + MODEL + ":generateContent", key, body.toString())
                when {
                    code == 429 -> AiReply("", emptyList(), "Rate limit reached. Wait a minute and try again.")
                    code == 400 || code == 401 || code == 403 ->
                        AiReply("", emptyList(), "Gemini rejected the request ($code). Check your API key in Settings.")
                    code == 404 -> AiReply("", emptyList(), "Gemini model not found. The model name in Gemini.kt may need changing.")
                    code !in 200..299 -> AiReply("", emptyList(), "Gemini error $code. Try again later.")
                    else -> parse(raw)
                }
            } catch (e: IOException) {
                AiReply("", emptyList(), "No internet connection.")
            } catch (e: Exception) {
                AiReply("", emptyList(), "Something went wrong: ${e.message}")
            }
        }

    private fun parse(raw: String): AiReply {
        val root = JSONObject(raw)
        val cands = root.optJSONArray("candidates")
        if (cands == null || cands.length() == 0) {
            return AiReply("", emptyList(), "Gemini returned no answer. Try rephrasing.")
        }
        val cand = cands.getJSONObject(0)
        val parts = cand.optJSONObject("content")?.optJSONArray("parts")
        val sb = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text", ""))
        }
        val srcs = mutableListOf<Source>()
        val chunks = cand.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
        if (chunks != null) {
            for (i in 0 until chunks.length()) {
                val w = chunks.getJSONObject(i).optJSONObject("web") ?: continue
                val u = w.optString("uri", "")
                if (u.isNotEmpty()) srcs.add(Source(w.optString("title", u), u))
            }
        }
        val t = sb.toString().trim()
        return if (t.isEmpty()) AiReply("", srcs, "Gemini returned an empty answer.") else AiReply(t, srcs, null)
    }

    suspend fun searchWeb(q: String): List<Snippet> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.duckduckgo.com/?q=" + URLEncoder.encode(q, "UTF-8") +
                "&format=json&no_html=1&skip_disambig=1"
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 10000
            c.readTimeout = 10000
            c.setRequestProperty("User-Agent", "DarkAI/1.0")
            val raw = c.inputStream.bufferedReader().use { it.readText() }
            val o = JSONObject(raw)
            val out = mutableListOf<Snippet>()
            val abs = o.optString("AbstractText", "")
            if (abs.isNotEmpty()) {
                out.add(Snippet(o.optString("Heading", "Answer"), o.optString("AbstractURL", ""), abs))
            }
            collectTopics(o.optJSONArray("RelatedTopics"), out)
            out.take(5)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun collectTopics(arr: JSONArray?, out: MutableList<Snippet>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val nested = t.optJSONArray("Topics")
            if (nested != null) {
                collectTopics(nested, out)
            } else {
                val text = t.optString("Text", "")
                val u = t.optString("FirstURL", "")
                if (text.isNotEmpty()) out.add(Snippet(text.take(60), u, text))
            }
        }
    }

    suspend fun chat(question: String, history: String, useWeb: Boolean): AiReply {
        val system = "You are DARK AI, a helpful assistant inside a phone app. Keep answers clear and fairly short."
        val base = if (history.isBlank()) question else "Earlier chat:\n$history\n\nNew question: $question"
        if (!useWeb) return ask(base, system)
        if (Store.grounding.value) return ask(base, system, grounding = true)
        val snips = searchWeb(question)
        if (snips.isEmpty()) {
            val r = ask(base, system)
            return if (r.error == null) {
                r.copy(text = r.text + "\n\n(Live web search found nothing, so this may be out of date.)")
            } else r
        }
        val ctx = snips.joinToString("\n") { "- ${it.text} (${it.url})" }
        val r = ask("$base\n\nLive web snippets:\n$ctx\n\nUse the snippets if they help.", system)
        return r.copy(sources = snips.filter { it.url.isNotEmpty() }.map { Source(it.title, it.url) })
    }

    suspend fun suggestReply(received: String): AiReply = ask(
        "Message I received: \"$received\"\nWrite one short reply from me.",
        "You write short text message replies in a ${Store.tone.value.lowercase()} tone. Reply with only the message text."
    )
}
