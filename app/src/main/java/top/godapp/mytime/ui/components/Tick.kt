package top.godapp.mytime.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

/** Returns a value that increments every [intervalMs], useful to force recomposition for live clocks. */
@Composable
fun rememberTick(intervalMs: Long = 1000): Long {
    val tick = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(intervalMs)
            tick.value++
        }
    }
    return tick.value
}
