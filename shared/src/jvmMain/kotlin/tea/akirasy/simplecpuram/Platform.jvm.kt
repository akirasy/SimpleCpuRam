package tea.akirasy.simplecpuram

import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

actual fun currentTimestamp(): String = LocalTime.now().format(timeFormatter)

private data class CpuTicks(
    val active: Long, val total: Long
)

actual class SystemMonitorSampler actual constructor() {
    private var prevTicks: Map<String, CpuTicks> = emptyMap()

    actual fun sampleInitial() {
        prevTicks = readCpuTicks()
    }

    actual fun sampleNext(): SystemSnapshot {
        val currTicks = readCpuTicks()
        val (ram, swap) = readMemory()
        val cores = computeCoreDeltas(prevTicks, currTicks)
        prevTicks = currTicks
        return SystemSnapshot(
            timestamp = currentTimestamp(), ram = ram, swap = swap, cores = cores
        )
    }

    private fun readCpuTicks(): Map<String, CpuTicks> {
        val result = LinkedHashMap<String, CpuTicks>()
        File("/proc/stat").useLines { lines ->
            for (line in lines) {
                if (!line.startsWith("cpu")) continue
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 9) continue
                val coreName = parts[0]
                if (!coreName.matches(Regex("cpu\\d+"))) continue

                val user = parts[1].toLongOrNull() ?: 0L
                val nice = parts[2].toLongOrNull() ?: 0L
                val system = parts[3].toLongOrNull() ?: 0L
                val idle = parts[4].toLongOrNull() ?: 0L
                val iowait = parts[5].toLongOrNull() ?: 0L
                val irq = parts[6].toLongOrNull() ?: 0L
                val softirq = parts[7].toLongOrNull() ?: 0L
                val steal = parts[8].toLongOrNull() ?: 0L

                val active = user + nice + system
                val total = active + idle + iowait + irq + softirq + steal
                result[coreName] = CpuTicks(active = active, total = total)
            }
        }
        return result
    }

    private fun computeCoreDeltas(
        prev: Map<String, CpuTicks>, curr: Map<String, CpuTicks>
    ): List<CoreUsage> {
        return curr.map { (core, now) ->
            val before = prev[core]
            val pct = if (before != null) {
                val da = (now.active - before.active).toDouble()
                val dt = (now.total - before.total).toDouble()
                if (dt > 0.0) ((da / dt) * 100.0).coerceIn(0.0, 100.0) else 0.0
            } else {
                0.0
            }
            CoreUsage(name = core, percent = pct)
        }
    }

    private fun readMemory(): Pair<MemUsage, MemUsage> {
        var memTotalKiB = 0L
        var memAvailKiB = 0L
        var swapTotalKiB = 0L
        var swapFreeKiB = 0L

        File("/proc/meminfo").useLines { lines ->
            for (line in lines) {
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 2) continue
                val value = parts[1].toLongOrNull() ?: 0L
                when (parts[0]) {
                    "MemTotal:" -> memTotalKiB = value
                    "MemAvailable:" -> memAvailKiB = value
                    "SwapTotal:" -> swapTotalKiB = value
                    "SwapFree:" -> swapFreeKiB = value
                }
            }
        }

        val kibPerGiB = 1048576.0
        val memUsedKiB = (memTotalKiB - memAvailKiB).coerceAtLeast(0L)
        val memPct = if (memTotalKiB > 0L) (memUsedKiB.toDouble() / memTotalKiB.toDouble()) * 100.0 else 0.0

        val swapUsedKiB = (swapTotalKiB - swapFreeKiB).coerceAtLeast(0L)
        val swapPct = if (swapTotalKiB > 0L) (swapUsedKiB.toDouble() / swapTotalKiB.toDouble()) * 100.0 else 0.0

        val ram = MemUsage(
            usedGiB = memUsedKiB / kibPerGiB, totalGiB = memTotalKiB / kibPerGiB, percent = memPct
        )
        val swap = MemUsage(
            usedGiB = swapUsedKiB / kibPerGiB, totalGiB = swapTotalKiB / kibPerGiB, percent = swapPct
        )
        return ram to swap
    }
}