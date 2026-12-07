package top.godapp.mytime.util

import androidx.compose.ui.graphics.Color

fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    Color(0xFF2F5BEA)
}
