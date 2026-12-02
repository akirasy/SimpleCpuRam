package tea.akirasy.simplecpuram

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application

fun main(args: Array<String>) = application {
    val intervalSec = args.firstOrNull()?.toLongOrNull()?.coerceAtLeast(1L) ?: 10L

    Window(
        onCloseRequest = ::exitApplication,
        title = "SimpleCpuRam",
        state = WindowState(size = DpSize(width = 360.dp, height = 420.dp))
    ) {
        App(intervalSec = intervalSec)
    }
}