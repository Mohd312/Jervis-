package com.example.data.service

import com.example.data.model.WebSearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WebResearchClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun searchWebSources(query: String): List<WebSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<WebSearchResult>()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")

        // 1. Live Wikipedia OpenSearch + Extract API for authoritative encyclopedic & technical citations
        try {
            val wikiUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&srlimit=5"
            val req = Request.Builder()
                .url(wikiUrl)
                .header("User-Agent", "JARVIS-Android-Assistant/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val searchArr = json.optJSONObject("query")?.optJSONArray("search") ?: JSONArray()
                        for (i in 0 until searchArr.length()) {
                            val item = searchArr.getJSONObject(i)
                            val title = item.optString("title")
                            val rawSnippet = item.optString("snippet")
                            val cleanSnippet = rawSnippet.replace(Regex("<[^>]*>"), "").trim()
                            val slug = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
                            results.add(
                                WebSearchResult(
                                    title = title,
                                    url = "https://en.wikipedia.org/wiki/$slug",
                                    snippet = cleanSnippet
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to DuckDuckGo query
        }

        // 2. DuckDuckGo Instant Answer JSON API for live web topics & official links
        try {
            val ddgUrl = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val req = Request.Builder()
                .url(ddgUrl)
                .header("User-Agent", "JARVIS-Android-Assistant/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val abstractText = json.optString("AbstractText")
                        val abstractUrl = json.optString("AbstractURL")
                        val heading = json.optString("Heading").ifBlank { query }
                        if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
                            results.add(0, WebSearchResult(heading, abstractUrl, abstractText))
                        }
                        val related = json.optJSONArray("RelatedTopics") ?: JSONArray()
                        for (i in 0 until minOf(related.length(), 4)) {
                            val obj = related.optJSONObject(i) ?: continue
                            val text = obj.optString("Text")
                            val firstUrl = obj.optString("FirstURL")
                            if (text.isNotBlank() && firstUrl.isNotBlank()) {
                                results.add(
                                    WebSearchResult(
                                        title = text.substringBefore(" - ").take(80),
                                        url = firstUrl,
                                        snippet = text
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Return whatever sources were collected
        }

        results.distinctBy { it.url }.take(6)
    }

    suspend fun fetchUrlReadableText(url: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val req = Request.Builder()
            .url(normalized)
            .header("User-Agent", "JARVIS-Android-Assistant/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} while reading $normalized")
            }
            val html = resp.body?.string().orEmpty()
            val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)
            val title = titleMatch?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim()
                ?: normalized
            val stripped = html
                .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
                .replace(Regex("<[^>]+>"), " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(12000)
            title to stripped
        }
    }
}
