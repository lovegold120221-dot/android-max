package com.maxos.app.coworkers

import kotlin.math.abs

/**
 * Stable identity fingerprint of a UI target across screen refreshes so stale ids (`n12`)
 * and slightly changed labels can be self-healed deterministically without tapping blindly.
 */
data class TargetSignature(
    val viewId: String?,
    val label: String,
    val role: String,
    val centerX: Int,
    val centerY: Int,
    val interactive: Boolean
) {
    companion object {
        fun of(node: UiNode): TargetSignature = TargetSignature(
            viewId = node.viewId?.takeIf { it.isNotBlank() },
            label = if (node.password) "" else node.label,
            role = node.className.substringAfterLast('.'),
            centerX = node.centerX,
            centerY = node.centerY,
            interactive = node.interactive
        )
    }
}

/**
 * Self-healing multi-strategy target matcher:
 * 1) Exact viewId match
 * 2) Exact label match
 * 3) Token overlap / substring match
 * 4) Common mobile control synonyms (English + Taglish basics)
 * 5) Spatial proximity + role match for [rebind] of stale node references
 *
 * Always refuses to guess when multiple candidates tie with equal top confidence.
 */
object TargetMatcher {
    private val TOKEN = Regex("[\\p{L}\\d]{2,}")
    private const val NEAR_PX = 160

    private val SYNONYM_GROUPS = listOf(
        setOf("search", "find", "lookup", "hanap", "maghanap"),
        setOf("send", "post", "submit", "reply", "ipadala"),
        setOf("close", "dismiss", "cancel", "skip", "not now", "maybe later", "got it", "no thanks", "isara"),
        setOf("ok", "okay", "confirm", "done", "save", "apply", "i-save"),
        setOf("next", "continue", "proceed", "susunod"),
        setOf("back", "navigate up", "return", "previous", "bumalik"),
        setOf("settings", "preferences", "options", "more", "menu"),
        setOf("sign in", "log in", "login", "signin"),
        setOf("sign up", "register", "create account", "join"),
        setOf("delete", "remove", "trash", "discard", "bura"),
        setOf("share", "forward", "export"),
        setOf("edit", "modify", "rename", "change"),
        setOf("add", "new", "create", "plus", "compose")
    )

    private val SYNONYMS: Map<String, Set<String>> = buildMap {
        for (group in SYNONYM_GROUPS) {
            for (term in group) put(term, group - term)
        }
    }

    /** Attempts fuzzy/synonym resolution after exact/contains matching returned NotFound. */
    fun fallbackResolve(target: String, index: Map<String, UiNode>): Resolution {
        val want = normalize(target)
        if (want.isEmpty()) return Resolution.NotFound

        val synonyms = SYNONYMS[want].orEmpty()
        if (synonyms.isNotEmpty()) {
            val synHits = index.filter { (_, n) ->
                !n.password && n.interactive && n.label.isNotEmpty() && normalize(n.label) in synonyms
            }
            pickBest(synHits)?.let { return it }
        }

        val wantTokens = tokens(want)
        if (wantTokens.isEmpty()) return Resolution.NotFound

        val scored = index.entries.mapNotNull { (id, n) ->
            if (n.password || n.label.isEmpty()) return@mapNotNull null
            val candTokens = tokens(normalize(n.label))
            if (candTokens.isEmpty()) return@mapNotNull null
            val overlap = wantTokens.intersect(candTokens).size
            if (overlap == 0) return@mapNotNull null
            val recall = overlap.toDouble() / wantTokens.size
            val precision = overlap.toDouble() / candTokens.size
            // Require meaningful overlap so unrelated long sentences don't match.
            if (recall < 0.6 && overlap < 2) return@mapNotNull null
            val score = (recall * 0.7 + precision * 0.3) + (if (n.interactive) 0.15 else 0.0) + (if (n.enabled) 0.05 else 0.0)
            Triple(id, n, score)
        }.sortedByDescending { it.third }

        if (scored.isEmpty()) return Resolution.NotFound
        val top = scored.first().third
        val ties = scored.filter { abs(it.third - top) < 0.05 }
        return if (ties.size == 1) {
            Resolution.Found(ties.first().first, ties.first().second)
        } else {
            // Prefer a single interactive match among ties.
            val interactive = ties.filter { it.second.interactive }
            if (interactive.size == 1) {
                Resolution.Found(interactive.first().first, interactive.first().second)
            } else {
                Resolution.Ambiguous(ties.take(5).map { "${it.first} \"${it.second.label.take(30)}\"" })
            }
        }
    }

    /** Re-binds a stale [TargetSignature] onto a newer [index]. Returns the matching id or null if ambiguous/missing. */
    fun rebind(sig: TargetSignature, index: Map<String, UiNode>): String? {
        // 1. Exact viewId + label (or viewId alone if unique and same role).
        if (sig.viewId != null) {
            val byId = index.entries.filter { (_, n) -> n.viewId == sig.viewId && n.interactive == sig.interactive && !n.password }
            byId.singleOrNull { sig.label.isEmpty() || normalize(it.value.label) == normalize(sig.label) }?.let { return it.key }
            if (byId.size == 1) {
                val only = byId.single()
                if (sig.role.isEmpty() || only.value.className.substringAfterLast('.') == sig.role) {
                    return only.key
                }
            }
        }
        // 2. Exact label + matching role (or unique interactive label).
        if (sig.label.isNotEmpty()) {
            val want = normalize(sig.label)
            val byLabel = index.entries.filter { (_, n) -> !n.password && normalize(n.label) == want }
            byLabel.singleOrNull()?.let { return it.key }
            byLabel.filter { it.value.className.substringAfterLast('.') == sig.role && it.value.interactive == sig.interactive }
                .singleOrNull()?.let { return it.key }
            // Disambiguate repeated rows by nearest position.
            if (byLabel.size > 1 && (sig.centerX > 0 || sig.centerY > 0)) {
                val nearest = byLabel.minByOrNull { (_, n) -> dist(sig.centerX, sig.centerY, n.centerX, n.centerY) }
                if (nearest != null && dist(sig.centerX, sig.centerY, nearest.value.centerX, nearest.value.centerY) <= NEAR_PX) {
                    return nearest.key
                }
            }
        }
        // 3. Same role + very close coordinates (for icon-only buttons with no label/viewId).
        if (sig.label.isEmpty() && sig.interactive) {
            val nearby = index.entries.filter { (_, n) ->
                !n.password && n.interactive && n.className.substringAfterLast('.') == sig.role &&
                    dist(sig.centerX, sig.centerY, n.centerX, n.centerY) <= NEAR_PX / 2
            }
            nearby.singleOrNull()?.let { return it.key }
        }
        return null
    }

    private fun pickBest(hits: Map<String, UiNode>): Resolution? {
        if (hits.isEmpty()) return null
        val one = hits.entries.singleOrNull() ?: hits.entries.singleOrNull { it.value.enabled && it.value.clickable }
        return if (one != null) {
            Resolution.Found(one.key, one.value)
        } else {
            Resolution.Ambiguous(hits.keys.take(5).map { "$it \"${hits.getValue(it).label.take(30)}\"" })
        }
    }

    private fun dist(x1: Int, y1: Int, x2: Int, y2: Int): Int = abs(x1 - x2) + abs(y1 - y2)
    internal fun normalize(s: String): String = s.lowercase().trim { !it.isLetterOrDigit() }.replace(Regex("\\s+"), " ")
    private fun tokens(s: String): Set<String> = TOKEN.findAll(s).map { it.value }.toSet()
}
