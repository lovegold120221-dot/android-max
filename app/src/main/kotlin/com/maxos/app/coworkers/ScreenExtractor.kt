package com.maxos.app.coworkers

import com.maxos.app.access.SensitiveApps
import com.maxos.app.storage.MemoryStore
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Safe on-device structured extractor for cross-app data transfer (prices, list rows, form fields,
 * links, selected controls). Never runs on secure/sensitive/password screens and masks secrets.
 */
object ScreenExtractor {
    private val PRICE = Regex("(?:₱|\\$|€|£|PHP|USD)\\s?\\d[\\d,]*(?:\\.\\d{1,2})?", RegexOption.IGNORE_CASE)
    private val NUMBER = Regex("\\b\\d[\\d,]*(?:\\.\\d+)?%?\\b")
    private val URL = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    private val OTP_WORDS = Regex("\\b(otp|code|pin|verification|cvv|passcode)\\b", RegexOption.IGNORE_CASE)
    private const val MAX_ITEMS = 40
    private const val ROW_TOLERANCE_PX = 28

    val MODES = setOf("items", "fields", "prices", "numbers", "links", "selected", "errors")

    fun extract(read: ScreenRead, mode: String, filter: String? = null): Result<JsonObject> {
        if (read.secure || SensitiveApps.isSensitive(read.packageName)) {
            return Result.failure(SecurityException("Can't extract data from a protected or private app."))
        }
        val m = mode.lowercase().trim()
        if (m !in MODES) return Result.failure(IllegalArgumentException("Unknown mode $mode. Use one of: ${MODES.joinToString()}."))
        val q = filter?.trim()?.takeIf { it.isNotEmpty() }

        val payload = when (m) {
            "items" -> extractRows(read, q)
            "fields" -> extractFields(read, q)
            "prices" -> extractMatches(read, PRICE, "prices", q)
            "numbers" -> extractMatches(read, NUMBER, "numbers", q, skipSecrets = true)
            "links" -> extractMatches(read, URL, "links", q)
            "selected" -> extractSelected(read)
            else -> extractErrors(read)
        }
        return Result.success(payload)
    }

    private fun extractRows(read: ScreenRead, filter: String?): JsonObject {
        val visible = read.index.entries.filter { (_, n) -> !n.password && n.label.isNotEmpty() && !n.editable }
        // Group nodes sharing a similar vertical band into structured rows.
        val rows = ArrayList<MutableList<Pair<String, UiNode>>>()
        for (entry in visible.sortedBy { it.value.top }) {
            val row = rows.firstOrNull { kotlin.math.abs(it.first().second.centerY - entry.value.centerY) <= ROW_TOLERANCE_PX }
            if (row != null) row += entry.toPair() else rows += mutableListOf(entry.toPair())
        }
        val filtered = rows.mapNotNull { row ->
            val sorted = row.sortedBy { it.second.left }
            val parts = sorted.map { clean(it.second.label) }.filter { it.isNotEmpty() }
            if (parts.isEmpty()) return@mapNotNull null
            val joined = parts.joinToString(" | ")
            if (filter != null && !joined.contains(filter, ignoreCase = true)) return@mapNotNull null
            Triple(sorted.first().first, joined, sorted.any { it.second.clickable })
        }.take(MAX_ITEMS)
        return buildJsonObject {
            put("mode", "items")
            put("count", filtered.size)
            putJsonArray("items") {
                filtered.forEach { (id, text, clk) ->
                    addJsonObject {
                        put("id", id)
                        put("text", text.take(140))
                        if (clk) put("clickable", true)
                    }
                }
            }
        }
    }

    private fun extractFields(read: ScreenRead, filter: String?): JsonObject {
        val values = read.index.values
        val fields = read.index.entries.filter { (_, n) -> n.editable }.mapNotNull { (id, n) ->
            val name = n.hint ?: FieldFinder.labelFor(n, values) ?: ""
            if (filter != null && !name.contains(filter, ignoreCase = true)) return@mapNotNull null
            Triple(id, name, n)
        }.take(MAX_ITEMS)
        return buildJsonObject {
            put("mode", "fields")
            put("count", fields.size)
            putJsonArray("fields") {
                fields.forEach { (id, name, n) ->
                    addJsonObject {
                        put("id", id)
                        put("label", name.take(60))
                        if (n.password) {
                            put("password", true)
                        } else {
                            put("value", clean(n.label).take(120))
                        }
                        n.errorText?.let { put("error", it.take(80)) }
                        if (!n.enabled) put("enabled", false)
                    }
                }
            }
        }
    }

    private fun extractMatches(read: ScreenRead, regex: Regex, key: String, filter: String?, skipSecrets: Boolean = false): JsonObject {
        val hits = LinkedHashSet<String>()
        for ((_, n) in read.index) {
            if (n.password || n.label.isEmpty()) continue
            if (skipSecrets && (OTP_WORDS.containsMatchIn(n.label) || MemoryStore.isSecret(n.label))) continue
            if (filter != null && !n.label.contains(filter, ignoreCase = true)) continue
            regex.findAll(n.label).forEach { m ->
                val v = clean(m.value)
                if (v.isNotEmpty() && hits.size < MAX_ITEMS) hits += v
            }
        }
        return buildJsonObject {
            put("mode", key)
            put("count", hits.size)
            putJsonArray(key) { hits.forEach { add(it) } }
        }
    }

    private fun extractSelected(read: ScreenRead): JsonObject {
        val items = read.index.entries.filter { (_, n) -> !n.password && (n.checked || n.selected) }.take(MAX_ITEMS)
        return buildJsonObject {
            put("mode", "selected")
            put("count", items.size)
            putJsonArray("items") {
                items.forEach { (id, n) ->
                    addJsonObject {
                        put("id", id)
                        put("label", clean(n.label).take(80))
                        if (n.checked) put("checked", true)
                        if (n.selected) put("selected", true)
                    }
                }
            }
        }
    }

    private fun extractErrors(read: ScreenRead): JsonObject {
        val items = read.index.entries.filter { (_, n) -> !n.password && n.hasError }.take(MAX_ITEMS)
        return buildJsonObject {
            put("mode", "errors")
            put("count", items.size)
            putJsonArray("errors") {
                items.forEach { (id, n) ->
                    addJsonObject {
                        put("id", id)
                        put("label", clean(n.label).take(60))
                        put("error", n.errorText.orEmpty().take(120))
                    }
                }
            }
        }
    }

    private fun clean(s: String): String {
        val trimmed = s.replace(Regex("\\s+"), " ").trim()
        return if (MemoryStore.isSecret(trimmed)) "[redacted]" else trimmed
    }
}
