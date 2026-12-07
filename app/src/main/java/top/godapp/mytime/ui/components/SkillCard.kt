package top.godapp.mytime.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.godapp.mytime.data.Skill
import top.godapp.mytime.ui.model.SkillWithProgress

@Composable
fun SkillCard(
    skill: Skill,
    totalSec: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Seconds already invested today on this skill; drives the remaining time. */
    todaySec: Long = 0L
) {
    val swp = SkillWithProgress(skill, totalSec)
    val goalSec = skill.dailyGoalMinutes.coerceAtLeast(1) * 60L
    val remainingSec = (goalSec - todaySec).coerceAtLeast(0L)
    // Round up so a nearly-finished goal never shows "剩余 0 分钟" while still unmet.
    val remainingMin = (remainingSec + 59L) / 60L
    val reached = todaySec >= goalSec
    val goalGreen = if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF4CAF50)
    val cardShape = RoundedCornerShape(20.dp)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkillIcon(skill)
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.size(8.dp))
                LinearProgressIndicator(
                    progress = { swp.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "%.1f / %d h · %d%%".format(
                        swp.totalHours,
                        skill.targetHours.toInt(),
                        (swp.progress * 100).toInt()
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.size(2.dp))
                Text(
                    text = if (reached) {
                        "🌟 今日目标 ${skill.dailyGoalMinutes} 分钟 · 已达标！"
                    } else {
                        "🎯 今日目标 ${skill.dailyGoalMinutes} 分钟 · 还差 $remainingMin 分钟"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (reached) goalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
