package com.raphael.assistant.data.remote

import com.raphael.assistant.data.model.WebSearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Lightweight web research using DuckDuckGo's public instant-answer endpoint (no API key).
 * This is intentionally simple and keyless; users can add richer providers via MCP/plugins later.
 */
class WebSearchClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, limit: Int = 6): Result<List<WebSearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(query, Charsets.UTF_8.name())
            val url = "https://api.duckduckgo.com/?q=$q&format=json&no_html=1&skip_disambig=1"
            val req = Request.Builder().url(url).header("User-Agent", "RAPHAEL/1.0").get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Search HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                parse(body, limit)
            }
        }
    }

    private fun parse(body: String, limit: Int): List<WebSearchResult> {
        val root = JSONObject(body)
        val out = mutableListOf<WebSearchResult>()

        val abstractText = root.optString("AbstractText").orEmpty()
        val abstractUrl = root.optString("AbstractURL").orEmpty()
        val heading = root.optString("Heading").orEmpty().ifBlank { "Summary" }
        if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
            out += WebSearchResult(heading, abstractUrl, abstractText)
        }

        fun collectTopics(arr: org.json.JSONArray) {
            for (i in 0 until arr.length()) {
                if (out.size >= limit) return
                val item = arr.optJSONObject(i) ?: continue
                if (item.has("Topics")) {
                    collectTopics(item.optJSONArray("Topics") ?: continue)
                    continue
                }
                val text = item.optString("Text").orEmpty()
                val url = item.optString("FirstURL").orEmpty()
                if (text.isNotBlank() && url.isNotBlank()) {
                    val title = text.substringBefore(" - ").ifBlank { text.take(60) }
                    out += WebSearchResult(title = title, url = url, snippet = text)
                }
            }
        }
        collectTopics(root.optJSONArray("RelatedTopics") ?: org.json.JSONArray())
        return out.take(limit)
    }
}
