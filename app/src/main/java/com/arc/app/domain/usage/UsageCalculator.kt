package com.arc.app.domain.usage

/** Timestamps are UTC milliseconds. An activity key combines its package and class. */
data class UsageEvent(
    val timeMs: Long,
    val packageName: String,
    val activity: String,
    val type: Type,
) {
    enum class Type { RESUME, PAUSE, SCREEN_OFF }
}

data class UsageSummary(val byPackageMs: Map<String, Long>, val observedForegroundMs: Long)

/** Counts observed resumed activity intervals and their union within [startMs, endMs). */
object UsageCalculator {
    fun calculate(startMs: Long, endMs: Long, events: List<UsageEvent>): UsageSummary {
        require(endMs >= startMs)
        val active = mutableSetOf<Pair<String, String>>()
        val totals = mutableMapOf<String, Long>()
        var total = 0L
        var cursor = startMs

        fun accrue(until: Long) {
            val end = until.coerceIn(startMs, endMs)
            if (end <= cursor) return
            val duration = end - cursor
            val packages = active.map { it.first }.toSet()
            for (name in packages) totals[name] = (totals[name] ?: 0L) + duration
            if (packages.isNotEmpty()) total += duration
            cursor = end
        }

        for (event in events.sortedBy { it.timeMs }) {
            if (event.timeMs >= endMs) break
            if (event.timeMs >= startMs) accrue(event.timeMs)
            val key = event.packageName to event.activity
            when (event.type) {
                UsageEvent.Type.RESUME -> active.add(key)
                UsageEvent.Type.PAUSE -> active.remove(key)
                UsageEvent.Type.SCREEN_OFF -> active.clear()
            }
        }
        accrue(endMs)
        return UsageSummary(totals, total)
    }
}
