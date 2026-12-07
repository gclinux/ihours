package top.godapp.mytime.ui.model

import top.godapp.mytime.data.Category

/**
 * A renderable group of skills on the Skills screen.
 * [id] is the [Category.id], or null for the "未分类" (uncategorized) pseudo-group.
 */
data class SkillGroup(
    val id: Long?,
    val name: String,
    val skills: List<SkillWithProgress>
) {
    companion object {
        /** Stable id used for the uncategorized group. */
        val UNCATEGORIZED_ID: Long? = null
    }
}

fun Category.toGroup(skills: List<SkillWithProgress>) = SkillGroup(id = id, name = name, skills = skills)
