package top.godapp.mytime.ui.skills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.data.Category
import top.godapp.mytime.data.Skill
import top.godapp.mytime.data.SkillTotal
import top.godapp.mytime.ui.model.SkillGroup
import top.godapp.mytime.ui.model.SkillWithProgress
import top.godapp.mytime.ui.model.toGroup

class SkillsViewModel(private val repo: AppRepository) : ViewModel() {

    private val categories = repo.categories()
    private val skills = repo.skills()
    private val totals = repo.totalsPerSkill()
    private val todayTotals = repo.todayTotalsPerSkill()

    /** Categories for the picker in the edit dialog. */
    val categoriesState: StateFlow<List<Category>> =
        categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Skills grouped by category. The first group is always the "未分类" (uncategorized)
     * pseudo-group (id = null); real categories follow in their sort order.
     */
    val groups: StateFlow<List<SkillGroup>> = combine(categories, skills, totals, todayTotals) { cats: List<Category>, skillList: List<Skill>, totalList: List<SkillTotal>, todayList: List<SkillTotal> ->
        val map = totalList.associate { it.skillId to it.totalSec }
        val todayMap = todayList.associate { it.skillId to it.totalSec }
        val withProgress: (Skill) -> SkillWithProgress = { s ->
            SkillWithProgress(s, map[s.id] ?: 0L, todayMap[s.id] ?: 0L)
        }

        val uncategorized = SkillGroup(
            id = null,
            name = "未分类",
            skills = skillList.filter { it.categoryId == null }.map(withProgress)
        )
        val categorized = cats.map { cat ->
            cat.toGroup(skillList.filter { it.categoryId == cat.id }.map(withProgress))
        }
        listOf(uncategorized) + categorized
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(skill: Skill) = viewModelScope.launch {
        if (skill.id == 0L) repo.addSkill(skill) else repo.updateSkill(skill)
    }

    fun delete(skill: Skill) = viewModelScope.launch {
        repo.deleteSkill(skill)
    }

    /** Assign a skill to a category (or null to move it back to 未分类). */
    fun moveSkillToCategory(skillId: Long, categoryId: Long?) = viewModelScope.launch {
        repo.moveSkillToCategory(skillId, categoryId)
    }

    fun addCategory(name: String) = viewModelScope.launch {
        repo.addCategory(name)
    }

    fun deleteCategory(category: Category) = viewModelScope.launch {
        repo.deleteCategory(category)
    }
}
