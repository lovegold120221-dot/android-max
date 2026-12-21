package com.maxos.app.storage

/** User-owned spending limits. Default ₱150/day and ₱2,000/month. Never changed by a tool or voice. */
class SpendingCap(
    private val load: (String) -> Float?,
    private val save: (String, Float) -> Unit,
    private val now: () -> Long = { System.currentTimeMillis() }
) {
    var daily: Float
        get() = load(DAY) ?: 150f
        set(value) {
            save(DAY, value.coerceIn(0f, 100_000f))
        }
    var monthly: Float
        get() = load(MONTH) ?: 2_000f
        set(value) {
            save(MONTH, value.coerceIn(0f, 1_000_000f))
        }

    private var spentDay = 0f
    private var spentMonth = 0f
    private var day = -1L
    private var month = -1

    fun state(): String {
        roll()
        return when {
            spentDay >= daily || spentMonth >= monthly -> "stop"
            spentDay >= daily * .8f || spentMonth >= monthly * .8f -> "warn"
            else -> "ok"
        }
    }

    fun add(php: Float) {
        roll()
        spentDay += php.coerceAtLeast(0f)
        spentMonth += php.coerceAtLeast(0f)
    }

    private fun roll() {
        val date = java.time.Instant.ofEpochMilli(now()).atZone(java.time.ZoneId.systemDefault())
        val d = date.toLocalDate().toEpochDay()
        val m: Int = date.year * 12 + date.monthValue
        if (d != day) {
            day = d
            spentDay = 0f
        }
        if (m != month) {
            month = m
            spentMonth = 0f
        }
    }

    companion object {
        const val DAY = "spend_day_limit"
        const val MONTH = "spend_month_limit"
        fun open(context: android.content.Context) = SpendingCap(
            { key -> context.getSharedPreferences("maxos_limits", android.content.Context.MODE_PRIVATE).getFloat(key, -1f).takeIf { it >= 0 } },
            { key, value -> context.getSharedPreferences("maxos_limits", android.content.Context.MODE_PRIVATE).edit().putFloat(key, value).apply() }
        )
    }
}
