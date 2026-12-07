package top.godapp.mytime.ui.model

import top.godapp.mytime.data.Skill

data class SkillWithProgress(
    val skill: Skill,
    val totalSec: Long,
    /** Seconds invested on the current local day (0 when not available). */
    val todaySec: Long = 0L
) {
    val totalHours: Double get() = totalSec / 3600.0
    val progress: Float
        get() = (totalHours / skill.targetHours.toDouble()).toFloat().coerceIn(0f, 1f)
}
