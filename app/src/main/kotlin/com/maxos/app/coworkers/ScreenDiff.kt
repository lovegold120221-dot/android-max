package com.maxos.app.coworkers

/** Result of diffing two screen snapshots. */
data class ScreenDelta(
    val text: String,
    val added: Int,
    val removed: Int,
    val changed: Int,
    val usedDiff: Boolean,
    val savedChars: Int
)

/**
 * Compresses `screen_after` by sending only `+ added`, `- removed`, and `~ changed` lines when the
 * same app screen changed modestly. Falls back to the full tree whenever the app switched, a screen
 * is secure, or more than half the screen changed.
 */
object ScreenDiff {
    private const val MIN_LINES_FOR_DIFF = 6
    private const val MAX_CHANGE_RATIO = 0.55
    private const val MAX_DIFF_LINES = 24

    fun compact(before: ScreenRead?, after: ScreenRead): ScreenDelta {
        val full = after.withHints()
        if (before == null || before.secure || after.secure || before.packageName != after.packageName) {
            return ScreenDelta(full, 0, 0, 0, usedDiff = false, savedChars = 0)
        }
        val oldLines = before.text.lines()
        val newLines = after.text.lines()
        if (newLines.size < MIN_LINES_FOR_DIFF || oldLines.isEmpty()) {
            return ScreenDelta(full, 0, 0, 0, usedDiff = false, savedChars = 0)
        }

        val header = newLines.first()
        val oldBody = oldLines.drop(1)
        val newBody = newLines.drop(1)

        val oldById = oldBody.associateBy { idPrefix(it) }
        val newById = newBody.associateBy { idPrefix(it) }
        val oldBodiesNormalized = oldBody.map { VolatileText.normalize(bodyPart(it)) }.toSet()
        val newBodiesNormalized = newBody.map { VolatileText.normalize(bodyPart(it)) }.toSet()

        // Track changes by content (ignoring id shifts and volatile clocks/timers) AND by id updates.
        val added = ArrayList<String>()
        val removed = ArrayList<String>()
        val changed = ArrayList<String>()

        for ((id, line) in newById) {
            val prev = oldById[id]
            val normalizedNew = VolatileText.normalize(bodyPart(line))
            when {
                prev == null && normalizedNew !in oldBodiesNormalized -> added += line
                prev != null && VolatileText.normalize(bodyPart(prev)) != normalizedNew -> changed += line
            }
        }
        for ((id, line) in oldById) {
            val next = newById[id]
            val normalizedOld = VolatileText.normalize(bodyPart(line))
            if (next == null && normalizedOld !in newBodiesNormalized) removed += line
        }

        val totalChanges = added.size + removed.size + changed.size
        if (totalChanges == 0) {
            val text = buildString {
                append(header).append('\n')
                append("(no text change; ").append(newBody.size).append(" elements)")
                after.navigationHint?.let { append('\n').append(it) }
                after.stateHint?.let { append('\n').append(it) }
            }
            val saved = (full.length - text.length).coerceAtLeast(0)
            return ScreenDelta(text, 0, 0, 0, usedDiff = true, savedChars = saved)
        }

        val ratio = totalChanges.toDouble() / maxOf(oldBody.size, newBody.size).coerceAtLeast(1)
        if (ratio > MAX_CHANGE_RATIO || totalChanges > MAX_DIFF_LINES) {
            return ScreenDelta(full, added.size, removed.size, changed.size, usedDiff = false, savedChars = 0)
        }

        val diffText = buildString {
            append(header).append(" (DELTA: +").append(added.size)
                .append(" -").append(removed.size)
                .append(" ~").append(changed.size)
                .append(" of ").append(newBody.size).append(")")
            changed.forEach { append("\n~ ").append(it) }
            added.forEach { append("\n+ ").append(it) }
            removed.take(8).forEach { append("\n- ").append(it) }
            if (removed.size > 8) append("\n- (").append(removed.size - 8).append(" more removed)")
            after.navigationHint?.let { append('\n').append(it) }
            after.stateHint?.let { append('\n').append(it) }
        }
        val saved = full.length - diffText.length
        return if (saved > 20) {
            ScreenDelta(diffText, added.size, removed.size, changed.size, usedDiff = true, savedChars = saved)
        } else {
            ScreenDelta(full, added.size, removed.size, changed.size, usedDiff = false, savedChars = 0)
        }
    }

    /** One-line summary suitable for Operator task history. */
    fun summarize(delta: ScreenDelta): String = when {
        !delta.usedDiff && delta.added == 0 && delta.removed == 0 && delta.changed == 0 -> ""
        delta.added == 0 && delta.removed == 0 && delta.changed == 0 -> "no visible change"
        else -> "+${delta.added} -${delta.removed} ~${delta.changed}"
    }

    private fun idPrefix(line: String): String = line.substringBefore(' ')
    private fun bodyPart(line: String): String = line.substringAfter(' ', "")
}
