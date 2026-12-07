package top.godapp.mytime.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ── 童趣糖果色系 ──
// Light: warm cream background, coral primary, mint & sun accents
private val LightColors = lightColorScheme(
    primary = Color(0xFFFF6B6B),           // 珊瑚红 — 主色，活泼温暖
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0E0),   // 浅粉容器
    onPrimaryContainer = Color(0xFF6B1A1A),
    secondary = Color(0xFF4ECDC4),         // 薄荷绿 — 辅色
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F5F0),
    onSecondaryContainer = Color(0xFF0A3A35),
    tertiary = Color(0xFFFFD93D),           // 阳光黄 — 金币/强调
    onTertiary = Color(0xFF4A3A00),
    background = Color(0xFFFFFBF0),         // 奶油暖白
    surface = Color.White,
    surfaceVariant = Color(0xFFFFF3E0),     // 淡米色
    onSurface = Color(0xFF3D2E1E),         // 暖棕文字
    onSurfaceVariant = Color(0xFF7A6A5A),
    error = Color(0xFFEF5350),
    outline = Color(0xFFD4C4B0),
)

// Dark: cozy night-sky with candy accents
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8A80),           // 暖珊瑚
    onPrimary = Color(0xFF3D0A0A),
    primaryContainer = Color(0xFF5D2222),
    onPrimaryContainer = Color(0xFFFFD0D0),
    secondary = Color(0xFF80CBC4),          // 柔薄荷
    onSecondary = Color(0xFF003734),
    secondaryContainer = Color(0xFF1A4A45),
    onSecondaryContainer = Color(0xFFB0F0E8),
    tertiary = Color(0xFFFFE082),           // 暖黄
    onTertiary = Color(0xFF3D2E00),
    background = Color(0xFF1E1A2E),         // 深紫夜空
    surface = Color(0xFF2A2540),
    surfaceVariant = Color(0xFF363050),
    onSurface = Color(0xFFF0E8D8),
    onSurfaceVariant = Color(0xFFB0A8C0),
    error = Color(0xFFEF9A9A),
    outline = Color(0xFF504868),
)

private val PlayfulShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun IHoursTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = PlayfulShapes,
        content = content
    )
}
