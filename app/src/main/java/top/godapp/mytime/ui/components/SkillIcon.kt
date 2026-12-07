package top.godapp.mytime.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.godapp.mytime.data.Skill
import top.godapp.mytime.util.parseColor

@Composable
fun SkillIcon(skill: Skill, size: Dp = 48.dp) {
    val fontSize = (size.value * 0.5f).coerceAtLeast(12f)
    val shape = RoundedCornerShape(size.value * 0.3f)
    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation = 2.dp, shape = shape, clip = false)
            .clip(shape)
            .background(parseColor(skill.colorHex)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = skill.icon,
            fontSize = fontSize.sp,
            textAlign = TextAlign.Center
        )
    }
}
