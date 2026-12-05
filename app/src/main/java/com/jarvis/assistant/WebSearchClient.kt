package com.jarvis.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

data class WebSearchResult(
    val title: String,
    val snippet: String,
    val url: String,
    val pageText: String
)

class WebSearchClient {
    suspend fun search(query: String, limit: Int = 5): List<WebSearchResult> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Search query is empty" }
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val connection = (URL("https://html.duckduckgo.com/html/?q=$encoded").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            require(code in 200..299) { "Search service returned HTTP $code" }
            val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val document = Jsoup.parse(html)
            val results = document.select(".result").mapNotNull { result ->
                val anchor = result.selectFirst(".result__a") ?: return@mapNotNull null
                val title = anchor.text().trim()
                val url = normalizeResultUrl(anchor.attr("href"))
                val snippet = result.selectFirst(".result__snippet")?.text()?.trim().orEmpty()
                if (title.isBlank() || url.isBlank()) null else WebSearchResult(title, snippet, url, "")
            }.distinctBy { it.url }.take(limit)
            results.mapIndexed { index, result ->
                if (index >= 3) result else result.copy(pageText = fetchPageText(result.url))
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchPageText(url: String): String {
        return try {
            val page = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                .timeout(6_000)
                .maxBodySize(1_000_000)
                .get()
            page.select("script,style,nav,footer,header,aside,noscript,form").remove()
            page.select("article,main").ifEmpty { page.select("body") }
                .firstOrNull()
                ?.select("p,li")
                ?.eachText()
                ?.filter { it.length > 40 }
                ?.take(18)
                ?.joinToString(" ")
                ?.take(5_000)
                .orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun normalizeResultUrl(raw: String): String {
        if (raw.isBlank()) return ""
        return try {
            val uri = java.net.URI(raw)
            val redirect = uri.rawQuery.orEmpty().split("&").firstOrNull { it.startsWith("uddg=") }
            val decoded = if (redirect != null) URLDecoder.decode(redirect.substringAfter("uddg="), "UTF-8") else raw
            val target = java.net.URI(decoded)
            if (target.scheme == "https" || target.scheme == "http") target.toString() else ""
        } catch (_: Exception) {
            ""
        }
    }
}
