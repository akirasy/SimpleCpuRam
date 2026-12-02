package tea.akirasy.simplecpuram

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DEFAULT_INTERVAL_SEC = 10L

@Composable
@Preview
fun App(intervalSec: Long = DEFAULT_INTERVAL_SEC) {
    val safeInterval = intervalSec.coerceAtLeast(1L)
    val sampler = remember { SystemMonitorSampler() }
    var snapshot by remember { mutableStateOf<SystemSnapshot?>(null) }

    LaunchedEffect(safeInterval) {
        withContext(Dispatchers.IO) { sampler.sampleInitial() }
        while (true) {
            delay(safeInterval * 1000L)
            snapshot = withContext(Dispatchers.IO) { sampler.sampleNext() }
        }
    }

    MaterialTheme {
        val mono = FontFamily.Monospace
        val bgColor = Color(0xFF121212)
        val textColor = Color(0xFFE0E0E0)
        val dimColor = Color(0xFFA0A0A0)

        Column(
            modifier = Modifier.fillMaxSize().background(bgColor).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val current = snapshot
            if (current == null) {
                Text(
                    text = "Sampling initial CPU ticks (${safeInterval}s)...",
                    color = dimColor,
                    fontFamily = mono,
                    fontSize = 13.sp
                )
                return@MaterialTheme
            }

            Text(
                text = "** ${current.timestamp} **  interval: ${safeInterval}s",
                color = textColor,
                fontFamily = mono,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "=========== RAM & SWAP ==============", color = dimColor, fontFamily = mono, fontSize = 13.sp
            )
            Text(
                text = "RAM   ${formatBar(current.ram.percent)} ${formatPct(current.ram.percent)}",
                color = textColor,
                fontFamily = mono,
                fontSize = 13.sp
            )
            Text(
                text = formatGiBLine(current.ram), color = dimColor, fontFamily = mono, fontSize = 13.sp
            )
            Text(
                text = "SWP   ${formatBar(current.swap.percent)} ${formatPct(current.swap.percent)}",
                color = textColor,
                fontFamily = mono,
                fontSize = 13.sp
            )
            Text(
                text = formatGiBLine(current.swap), color = dimColor, fontFamily = mono, fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "============== CPU ==================", color = dimColor, fontFamily = mono, fontSize = 13.sp
            )

            current.cores.forEach { core ->
                val label = core.name.padEnd(5, ' ')
                Row(horizontalArrangement = Arrangement.Start) {
                    Text(
                        text = "$label ${formatBar(core.percent)} ${formatPct(core.percent)}",
                        color = textColor,
                        fontFamily = mono,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}