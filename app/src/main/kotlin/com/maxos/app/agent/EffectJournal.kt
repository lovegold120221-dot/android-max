package com.maxos.app.agent

import android.content.Context
import java.security.MessageDigest
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Lifecycle status of an external side-effecting tool execution. */
@Serializable
enum class EffectStatus {
    PENDING,
    COMPLETED,
    FAILED,
    UNCERTAIN
}

@Serializable
data class EffectEntry(
    val key: String,
    val tool: String,
    val status: EffectStatus,
    val summary: String,
    val timestampMs: Long
)

/**
 * Durable idempotency ledger for side-effecting external actions (`email_send`, `send_sms`,
 * `phone_call`, `routine`). Prevents duplicate execution across retries and crash boundaries while
 * storing only hashed argument fingerprints and short non-secret status summaries.
 */
class EffectJournal(
    private val load: () -> String? = { null },
    private val save: (String) -> Unit = {},
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val windowMs: Long = DEFAULT_WINDOW_MS
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val entries = LinkedHashMap<String, EffectEntry>()

    init {
        load()?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { json.decodeFromString<List<EffectEntry>>(raw) }
                .getOrNull()
                ?.forEach { entries[it.key] = it }
        }
        pruneExpired(clock())
    }

    @Synchronized
    fun check(key: String): EffectEntry? {
        val now = clock()
        pruneExpired(now)
        val entry = entries[key] ?: return null
        return when (entry.status) {
            EffectStatus.PENDING, EffectStatus.COMPLETED, EffectStatus.UNCERTAIN -> entry
            EffectStatus.FAILED -> null
        }
    }

    @Synchronized
    fun begin(key: String, tool: String): Boolean {
        val now = clock()
        pruneExpired(now)
        val existing = entries[key]
        if (existing != null && (existing.status == EffectStatus.PENDING || existing.status == EffectStatus.COMPLETED)) {
            return false
        }
        entries[key] = EffectEntry(key, tool, EffectStatus.PENDING, "in flight", now)
        trimAndPersist()
        return true
    }

    @Synchronized
    fun complete(key: String, tool: String, status: EffectStatus, summary: String) {
        entries[key] = EffectEntry(
            key = key,
            tool = tool,
            status = status,
            summary = summary.take(MAX_SUMMARY),
            timestampMs = clock()
        )
        trimAndPersist()
    }

    @Synchronized
    fun list(): List<EffectEntry> {
        pruneExpired(clock())
        return entries.values.toList()
    }

    @Synchronized
    fun clear() {
        entries.clear()
        save("[]")
    }

    private fun pruneExpired(now: Long) {
        val it = entries.entries.iterator()
        while (it.hasNext()) {
            if (now - it.next().value.timestampMs > windowMs) it.remove()
        }
    }

    private fun trimAndPersist() {
        while (entries.size > MAX_ENTRIES) {
            val oldest = entries.keys.firstOrNull() ?: break
            entries.remove(oldest)
        }
        runCatching { save(json.encodeToString(entries.values.toList())) }
    }

    companion object {
        const val DEFAULT_WINDOW_MS = 10 * 60_000L
        private const val MAX_ENTRIES = 120
        private const val MAX_SUMMARY = 120
        private const val FILE = "maxos_effect_journal"
        private const val KEY_ENTRIES = "entries"

        val SIDE_EFFECT_TOOLS = setOf("email_send", "send_sms", "phone_call", "routine")

        fun keyFor(tool: String, args: JsonObject): String = keyFor(tool, args.entries.associate { (k, v) -> k to v.toString() })

        fun keyFor(tool: String, args: Map<String, String>): String {
            val canonical = buildString {
                append(tool)
                args.toSortedMap().forEach { (k, v) ->
                    append('|').append(k).append('=').append(v)
                }
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }.take(32)
        }

        fun open(context: Context): EffectJournal {
            val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            return EffectJournal(
                load = { prefs.getString(KEY_ENTRIES, null) },
                save = { prefs.edit().putString(KEY_ENTRIES, it).apply() }
            )
        }
    }
}
