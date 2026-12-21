package com.maxos.app.brains

import java.util.Collections
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class CircuitState {
    CLOSED,
    OPEN,
    HALF_OPEN
}

data class CircuitStatus(
    val providerKey: String,
    val state: CircuitState,
    val consecutiveFailures: Int,
    val openUntilMs: Long,
    val lastError: String? = null
)

/**
 * Per-provider circuit breaker preventing repeated latency stalls when a provider fails consecutively.
 */
class ProviderHealthTracker(
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val failureThreshold: Int = 3,
    private val cooldownMs: Long = 60_000L
) {
    private data class Entry(
        var consecutiveFailures: Int = 0,
        var openUntilMs: Long = 0L,
        var halfOpenProbeInFlight: Boolean = false,
        var lastError: String? = null
    )

    private val entries = Collections.synchronizedMap(LinkedHashMap<String, Entry>())

    @Synchronized
    fun canAttempt(providerKey: String): Boolean {
        val e = entries[providerKey] ?: return true
        val now = clock()
        if (e.openUntilMs <= 0L) return true
        if (now < e.openUntilMs) return false
        return if (!e.halfOpenProbeInFlight) {
            e.halfOpenProbeInFlight = true
            true
        } else {
            false
        }
    }

    @Synchronized
    fun recordSuccess(providerKey: String) {
        entries.remove(providerKey)
    }

    @Synchronized
    fun recordFailure(providerKey: String, error: String? = null, openImmediately: Boolean = false) {
        val e = entries.getOrPut(providerKey) { Entry() }
        e.halfOpenProbeInFlight = false
        e.consecutiveFailures++
        e.lastError = error?.take(160)
        if (openImmediately || e.consecutiveFailures >= failureThreshold) {
            e.openUntilMs = clock() + cooldownMs
        }
    }

    @Synchronized
    fun status(providerKey: String): CircuitStatus {
        val e = entries[providerKey] ?: return CircuitStatus(providerKey, CircuitState.CLOSED, 0, 0L)
        val now = clock()
        val state = when {
            e.openUntilMs <= 0L -> CircuitState.CLOSED
            now < e.openUntilMs -> CircuitState.OPEN
            else -> CircuitState.HALF_OPEN
        }
        return CircuitStatus(providerKey, state, e.consecutiveFailures, e.openUntilMs, e.lastError)
    }

    @Synchronized
    fun reset(providerKey: String? = null) {
        if (providerKey == null) entries.clear() else entries.remove(providerKey)
    }
}

/** Computes bounded jittered/capped exponential backoff for transient HTTP/network errors. */
object BackoffPolicy {
    fun delayMs(attempt: Int, baseMs: Long = 250L, maxMs: Long = 4_000L): Long {
        if (attempt <= 0) return baseMs.coerceAtMost(maxMs)
        val shifted = baseMs * (1L shl attempt.coerceAtMost(6))
        return shifted.coerceIn(baseMs, maxMs)
    }

    fun isRetryableStatus(http: Int): Boolean = http == 429 || http == 408 || http == 500 || http == 502 || http == 503 || http == 504
}

@Serializable
data class UsageAggregate(
    val key: String,
    val requests: Int = 0,
    val errors: Int = 0,
    val fallbacks: Int = 0,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val totalTokens: Long = 0L,
    val estimatedCostUsd: Double = 0.0,
    val p50LatencyMs: Long = 0L,
    val p95LatencyMs: Long = 0L,
    val p99LatencyMs: Long = 0L,
    val lastLatencyMs: Long = 0L
)

@Serializable
data class ProviderTelemetryReport(
    val generatedAtMs: Long,
    val byProvider: List<UsageAggregate>,
    val byModel: List<UsageAggregate>
)

/**
 * Thread-safe in-memory store tracking per-provider and per-model request counts, latency percentiles,
 * token usage, cost estimates, and fallback events.
 */
class ProviderUsageStore(private val clock: () -> Long = { System.currentTimeMillis() }) {
    private class Bucket {
        var requests = 0
        var errors = 0
        var fallbacks = 0
        var inputTokens = 0L
        var outputTokens = 0L
        var totalTokens = 0L
        var costUsd = 0.0
        var lastLatencyMs = 0L
        val latencies = ArrayList<Long>()
    }

    private val providerBuckets = LinkedHashMap<String, Bucket>()
    private val modelBuckets = LinkedHashMap<String, Bucket>()
    private val json = Json { prettyPrint = true }

    @Synchronized
    fun recordCall(
        providerKey: String,
        modelId: String,
        latencyMs: Long,
        ok: Boolean,
        inputTokens: Long = 0L,
        outputTokens: Long = 0L,
        pricePerMillion: Double = 0.0
    ) {
        val total = inputTokens + outputTokens
        val cost = if (pricePerMillion > 0.0 && total > 0L) (total / 1_000_000.0) * pricePerMillion else 0.0
        apply(providerBuckets.getOrPut(providerKey) { Bucket() }, latencyMs, ok, inputTokens, outputTokens, total, cost)
        apply(modelBuckets.getOrPut(modelId) { Bucket() }, latencyMs, ok, inputTokens, outputTokens, total, cost)
    }

    @Synchronized
    fun recordFallback(providerKey: String, modelId: String) {
        providerBuckets.getOrPut(providerKey) { Bucket() }.fallbacks++
        modelBuckets.getOrPut(modelId) { Bucket() }.fallbacks++
    }

    @Synchronized
    fun byProvider(): List<UsageAggregate> = providerBuckets.map { (k, b) -> toAggregate(k, b) }

    @Synchronized
    fun byModel(): List<UsageAggregate> = modelBuckets.map { (k, b) -> toAggregate(k, b) }

    @Synchronized
    fun reset() {
        providerBuckets.clear()
        modelBuckets.clear()
    }

    @Synchronized
    fun exportJson(): String = json.encodeToString(
        ProviderTelemetryReport(
            generatedAtMs = clock(),
            byProvider = byProvider(),
            byModel = byModel()
        )
    )

    private fun apply(
        b: Bucket,
        latencyMs: Long,
        ok: Boolean,
        inTok: Long,
        outTok: Long,
        totTok: Long,
        cost: Double
    ) {
        b.requests++
        if (!ok) b.errors++
        b.inputTokens += inTok.coerceAtLeast(0L)
        b.outputTokens += outTok.coerceAtLeast(0L)
        b.totalTokens += totTok.coerceAtLeast(0L)
        b.costUsd += cost.coerceAtLeast(0.0)
        val clamped = latencyMs.coerceAtLeast(0L)
        b.lastLatencyMs = clamped
        b.latencies += clamped
        if (b.latencies.size > 200) b.latencies.removeAt(0)
    }

    private fun toAggregate(key: String, b: Bucket): UsageAggregate {
        val sorted = b.latencies.sorted()
        return UsageAggregate(
            key = key,
            requests = b.requests,
            errors = b.errors,
            fallbacks = b.fallbacks,
            inputTokens = b.inputTokens,
            outputTokens = b.outputTokens,
            totalTokens = b.totalTokens,
            estimatedCostUsd = b.costUsd,
            p50LatencyMs = percentile(sorted, 0.50),
            p95LatencyMs = percentile(sorted, 0.95),
            p99LatencyMs = percentile(sorted, 0.99),
            lastLatencyMs = b.lastLatencyMs
        )
    }

    private fun percentile(sorted: List<Long>, ratio: Double): Long {
        if (sorted.isEmpty()) return 0L
        val idx = ((sorted.size - 1) * ratio).toInt().coerceIn(0, sorted.lastIndex)
        return sorted[idx]
    }
}
