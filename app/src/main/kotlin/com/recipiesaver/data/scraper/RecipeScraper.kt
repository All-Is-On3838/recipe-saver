package com.recipiesaver.data.scraper

import android.util.Log
import com.recipiesaver.domain.ScrapedRecipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.DataNode
import java.util.concurrent.TimeUnit

class RecipeScraper {
    companion object {
        private const val TAG = "RecipeScraper"
        private fun logW(msg: String) = try { Log.w(TAG, msg) } catch (_: Throwable) { }
        private fun logD(msg: String) = try { Log.d(TAG, msg) } catch (_: Throwable) { }
        private fun logE(msg: String, t: Throwable? = null) = try { if (t != null) Log.e(TAG, msg, t) else Log.e(TAG, msg) } catch (_: Throwable) { }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true  // Tolerate trailing commas, etc.
    }

    suspend fun scrape(url: String): ScrapedRecipe? = withContext(Dispatchers.IO) {
        try {
            val host = try { java.net.URL(url).host } catch (_: Exception) { null }
            val referer = host?.let { "https://$it/" }
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                // Don't request br - OkHttp doesn't decode Brotli by default, would get binary garbage
                .apply { referer?.let { header("Referer", it) } }
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                logW("Scrape failed: HTTP ${response.code} for $url")
                return@withContext null
            }

            val html = response.body?.string() ?: run {
                logW("Scrape failed: empty body for $url")
                return@withContext null
            }
            logD("Fetched ${html.length} chars from $url")
            parseFromHtml(html)
        } catch (e: Exception) {
            logE("Scrape failed for $url", e)
            null
        }
    }

    /** Exposed for testing with HTML fixtures. Parses recipe from HTML without network fetch. */
    internal fun parseFromHtml(html: String): ScrapedRecipe? {
        val doc = Jsoup.parse(html)
        val scriptTags = doc.select("script[type=application/ld+json]")
        logD("Found ${scriptTags.size} JSON-LD script tags")

        for ((i, element) in scriptTags.withIndex()) {
            val jsonStr = getScriptContent(element)
            logD("Script $i: ${jsonStr.length} chars, has Recipe: ${jsonStr.contains("\"@type\":\"Recipe\"") || jsonStr.contains("\"@type\": \"Recipe\"")}")
            if (jsonStr.isNotBlank()) {
                val recipe = parseRecipeJsonLd(jsonStr)
                if (recipe != null) {
                    logD("Parsed recipe: ${recipe.title}")
                    return recipe
                }
            }
        }
        logW("No recipe found in ${scriptTags.size} JSON-LD blocks")
        return null
    }

    /** Extracts script content; data() can be empty on some Android/HTML combinations */
    private fun getScriptContent(element: org.jsoup.nodes.Element): String {
        val data = element.data()
        if (data.isNotBlank()) return data
        val fromDataNodes = element.dataNodes().joinToString("") { it.wholeData }
        if (fromDataNodes.isNotBlank()) return fromDataNodes
        return element.html()
    }

    private fun parseRecipeJsonLd(jsonStr: String): ScrapedRecipe? {
        return try {
            val element = json.parseToJsonElement(jsonStr)
            val recipeObj = findRecipeObject(element)
            if (recipeObj == null) {
                logD("No Recipe object in JSON-LD (has @graph: ${jsonStr.contains("\"@graph\"")})")
                return null
            }
            parseRecipeObject(recipeObj)
        } catch (e: Exception) {
            logD("JSON-LD parse error: ${e.message}")
            null
        }
    }

    private fun findRecipeObject(element: JsonElement): JsonObject? {
        return when (element) {
            is JsonObject -> {
                when {
                    hasRecipeType(element) -> element
                    else -> {
                        // Check @graph first (common for Yoast, Rank Math, WP Recipe Maker)
                        element["@graph"]?.jsonArray?.forEach { item ->
                            if (item is JsonObject && hasRecipeType(item)) {
                                return item
                            }
                        }
                        // Recursively check mainEntity, about (Recipe may be nested)
                        element["mainEntity"]?.let { findRecipeObject(it) }
                            ?: element["about"]?.let { findRecipeObject(it) }
                            ?: null
                    }
                }
            }
            is JsonArray -> element.firstNotNullOfOrNull { findRecipeObject(it) }
            else -> null
        }
    }

    /** Handles @type as string or array (e.g. ["Recipe", "HowTo"]) */
    private fun hasRecipeType(obj: JsonObject): Boolean {
        val typeEl = obj["@type"] ?: return false
        return when (typeEl) {
            is JsonPrimitive -> typeEl.content == "Recipe"
            is JsonArray -> typeEl.any { it.jsonPrimitive.content == "Recipe" }
            else -> false
        }
    }

    private fun parseRecipeObject(obj: JsonObject): ScrapedRecipe? {
        val title = decodeHtmlEntities(obj["name"]?.jsonPrimitive?.content ?: return null)
        val ingredients = parseStringList(obj["recipeIngredient"]).map { decodeHtmlEntities(it) }
        val directions = parseInstructions(obj["recipeInstructions"]).map { decodeHtmlEntities(it) }
        val imageUrl = parseImage(obj["image"])?.let { decodeHtmlEntities(it) }

        return ScrapedRecipe(
            title = title,
            ingredients = ingredients,
            directions = directions,
            imageUrl = imageUrl
        )
    }

    /**
     * Decodes HTML entities (e.g. &#8211; &#8217; &#215;) to their Unicode characters.
     * Recipe sites often embed these in JSON-LD data.
     */
    private fun decodeHtmlEntities(text: String): String {
        return try {
            org.jsoup.parser.Parser.unescapeEntities(text, false)
        } catch (e: Exception) {
            text
        }
    }

    private fun parseStringList(element: JsonElement?): List<String> {
        if (element == null) return emptyList()
        return when (element) {
            is JsonArray -> element.mapNotNull { it.jsonPrimitive.content }
            else -> element.jsonPrimitive.content?.let { listOf(it) } ?: emptyList()
        }
    }

    private fun parseInstructions(element: JsonElement?): List<String> {
        if (element == null) return emptyList()
        return extractInstructionSteps(element)
    }

    /** Extracts step text from HowToStep, HowToSection, ItemList, ListItem, or plain strings */
    private fun extractInstructionSteps(element: JsonElement): List<String> {
        return when (element) {
            is JsonArray -> element.flatMap { extractInstructionSteps(it) }
            is JsonObject -> {
                when {
                    element["text"] != null -> element["text"]?.jsonPrimitive?.content?.let { listOf(it) } ?: emptyList()
                    element["itemListElement"] != null -> (element["itemListElement"] as? JsonArray)
                        ?.flatMap { extractInstructionSteps(it) } ?: emptyList()
                    element["item"] != null -> extractInstructionSteps(element["item"]!!)
                    element["steps"] != null -> (element["steps"] as? JsonArray)
                        ?.flatMap { extractInstructionSteps(it) } ?: emptyList()
                    else -> emptyList()
                }
            }
            else -> element.jsonPrimitive.content?.let { listOf(it) } ?: emptyList()
        }
    }

    private fun parseImage(element: JsonElement?): String? {
        if (element == null) return null
        return when (element) {
            is JsonArray -> element.firstOrNull()?.let {
                when (it) {
                    is JsonObject -> it["url"]?.jsonPrimitive?.content
                    else -> it.jsonPrimitive.content
                }
            }
            is JsonObject -> element["url"]?.jsonPrimitive?.content
            else -> element.jsonPrimitive.content
        }
    }
}
