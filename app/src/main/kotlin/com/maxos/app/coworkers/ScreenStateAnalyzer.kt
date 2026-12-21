package com.maxos.app.coworkers

/** High-level UI state signals detected deterministically from a [ScreenRead]. */
data class ScreenState(
    val isLoading: Boolean = false,
    val isDialog: Boolean = false,
    val dismissCandidate: String? = null,
    val errorCount: Int = 0,
    val firstError: String? = null,
    val disabledCount: Int = 0,
    val scrollableCount: Int = 0,
    val inputCount: Int = 0,
    val structuralHash: Int = 0
) {
    /** Compact advisory line for tool responses; null when the screen looks plain/normal. */
    fun hint(): String? {
        val parts = buildList {
            if (isLoading) add("loading")
            if (isDialog) add(if (dismissCandidate != null) "dialog (dismiss: $dismissCandidate)" else "dialog")
            if (errorCount > 0) add(if (firstError != null) "errors: $errorCount (\"${firstError.take(40)}\")" else "errors: $errorCount")
            if (disabledCount > 0) add("disabled: $disabledCount")
        }
        return if (parts.isEmpty()) null else "STATE " + parts.joinToString(" · ")
    }
}

object VolatileText {
    private val TIME_RE = Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s*[AP]M)?\\b", RegexOption.IGNORE_CASE)
    private val DURATION_RE = Regex("\\b\\d+\\s*[hms](?:\\s+\\d+\\s*[ms])?\\b", RegexOption.IGNORE_CASE)
    private val PERCENT_RE = Regex("\\b\\d{1,3}(?:\\.\\d+)?%")
    private val SIZE_RE = Regex("\\b\\d+(?:\\.\\d+)?\\s*(?:KB|MB|GB|TB|B/s|KB/s|MB/s)\\b", RegexOption.IGNORE_CASE)

    /** Strips volatile clocks, countdowns, percentages, and transfer sizes without erasing stable numbers like item indices. */
    fun normalize(text: String): String = text
        .replace(TIME_RE, "[TIME]")
        .replace(DURATION_RE, "[DUR]")
        .replace(PERCENT_RE, "[PCT]")
        .replace(SIZE_RE, "[SIZE]")
}

/**
 * Inspects a formatted screen to spot loading spinners, modal popups with safe dismiss labels,
 * validation errors, and structural fingerprints. Security rule: NEVER suggests auto-dismissing
 * permission, payment, account, or security dialogs.
 */
object ScreenStateAnalyzer {
    private val LOADING_WORDS = Regex("\\b(loading|please wait|refreshing|connecting|updating|syncing)\\b", RegexOption.IGNORE_CASE)
    private val SAFE_DISMISS = setOf(
        "not now", "maybe later", "skip", "dismiss", "got it", "no thanks", "no, thanks", "later", "close", "remind me later"
    )
    private val UNSAFE_DIALOG_WORDS = Regex(
        "\\b(allow|deny|permission|accessibility|payment|pay|purchase|charge|delete|uninstall|reset|password|otp|verify|bank|transfer|sign in|log in)\\b",
        RegexOption.IGNORE_CASE
    )
    private val DIALOG_CLASSES = setOf("AlertDialog", "Dialog", "PopupWindow", "BottomSheetDialog")

    fun analyze(read: ScreenRead): ScreenState {
        if (read.secure || read.index.isEmpty()) return ScreenState()
        val nodes = read.index.values
        val isLoading = nodes.any { n ->
            n.className.endsWith("ProgressBar") ||
                (!n.interactive && !n.password && LOADING_WORDS.containsMatchIn(n.label))
        }
        val errors = nodes.mapNotNull { it.errorText?.takeIf { e -> e.isNotBlank() } }
        val disabledCount = nodes.count { it.interactive && !it.enabled }
        val scrollableCount = nodes.count { it.scrollable }
        val inputCount = nodes.count { it.editable }

        val combinedText = nodes.joinToString(" ") { if (it.password) "" else it.label }
        val unsafeDialog = UNSAFE_DIALOG_WORDS.containsMatchIn(combinedText)
        val hasDialogClass = nodes.any { n -> DIALOG_CLASSES.any { n.className.endsWith(it) } }
        val safeDismissEntry = if (unsafeDialog) {
            null
        } else {
            read.index.entries.firstOrNull { (_, n) ->
                n.clickable && n.enabled && !n.password && TargetMatcher.normalize(n.label) in SAFE_DISMISS
            }
        }
        val isDialog = hasDialogClass || (safeDismissEntry != null && read.index.size <= 24)
        val dismissLabel = safeDismissEntry?.let { (id, n) -> "$id \"${n.label.take(24)}\"" }

        // Structural hash ignores volatile clocks, timers, percentages, and dynamic digits to detect real screen changes & loops.
        val structural = read.index.values.map { n ->
            val kind = when {
                n.editable -> "I"
                n.clickable -> "B"
                n.scrollable -> "S"
                else -> "T"
            }
            val clean = if (n.password) "" else VolatileText.normalize(n.label).replace(Regex("\\d+"), "#").take(24)
            "$kind:$clean:${n.checked}:${n.selected}"
        }.hashCode()

        return ScreenState(
            isLoading = isLoading,
            isDialog = isDialog,
            dismissCandidate = dismissLabel,
            errorCount = errors.size,
            firstError = errors.firstOrNull(),
            disabledCount = disabledCount,
            scrollableCount = scrollableCount,
            inputCount = inputCount,
            structuralHash = structural
        )
    }
}
