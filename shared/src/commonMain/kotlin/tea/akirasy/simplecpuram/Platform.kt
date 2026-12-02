package tea.akirasy.simplecpuram

import kotlin.math.roundToInt

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

data class CoreUsage(
    val name: String, val percent: Double
)

data class MemUsage(
    val usedGiB: Double, val totalGiB: Double, val percent: Double
)

data class SystemSnapshot(
    val timestamp: String, val ram: MemUsage, val swap: MemUsage, val cores: List<CoreUsage>
)

expect fun currentTimestamp(): String

expect class SystemMonitorSampler() {
    fun sampleInitial()
    fun sampleNext(): SystemSnapshot
}

internal fun formatBar(percent: Double, width: Int = 20): String {
    val clamped = percent.coerceIn(0.0, 100.0)
    val filled = ((clamped / 100.0) * width).roundToInt().coerceIn(0, width)
    val stars = "*".repeat(filled)
    val dashes = "-".repeat(width - filled)
    return "[$stars$dashes]"
}

internal fun formatPct(percent: Double): String {
    val clamped = percent.coerceIn(0.0, 100.0)
    val tenths = (clamped * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = tenths % 10
    val wholeStr = whole.toString().padStart(3, ' ')
    return "$wholeStr.$frac%"
}

internal fun formatGiBLine(mem: MemUsage): String {
    fun fmt1(v: Double): String {
        val t = (v * 10.0).roundToInt()
        return "${t / 10}.${t % 10}"
    }
    return "      [${fmt1(mem.usedGiB)} / ${fmt1(mem.totalGiB)} GiB]"
}