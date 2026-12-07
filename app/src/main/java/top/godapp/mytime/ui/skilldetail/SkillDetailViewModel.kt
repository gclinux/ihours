package top.godapp.mytime.ui.skilldetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.data.Session
import top.godapp.mytime.data.Skill
import java.time.LocalDate
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SkillDetailViewModel(
    private val repo: AppRepository,
    private val skillId: Long
) : ViewModel() {

    private val _skill = MutableStateFlow<Skill?>(null)
    val skill: StateFlow<Skill?> = _skill.asStateFlow()

    /** Single source of truth for every number on this screen. */
    private val _sessions = MutableStateFlow<List<Session>>(emptyList())
    val sessions: StateFlow<List<Session>> = _sessions.asStateFlow()

    /** Derived from the same snapshot as the calendar / day list, so they can never disagree. */
    private val _totalSec = MutableStateFlow(0L)
    val totalSec: StateFlow<Long> = _totalSec.asStateFlow()

    init {
        refresh()
    }

    /**
     * Re-read the skill and all its sessions from the database.
     * Called on entry, after every local write, and whenever the screen returns
     * to the foreground (which is when a focus/stopwatch session has just been
     * persisted by TimerManager). Avoids relying on Room Flow invalidation timing.
     */
    fun refresh() = viewModelScope.launch {
        _skill.value = repo.getSkill(skillId)
        val list = repo.sessionsOnce(skillId)
        _sessions.value = list
        _totalSec.value = list.sumOf { it.durationSec }
    }

    fun deleteSkill() = viewModelScope.launch {
        _skill.value?.let { repo.deleteSkill(it) }
    }

    fun deleteSession(session: Session) = viewModelScope.launch {
        repo.deleteSession(session)
        refresh()
    }

    /** 补录：在指定日期的指定时刻起记录 minutes 分钟。 */
    fun addSessionOnDay(
        day: LocalDate,
        hour: Int,
        minute: Int,
        minutes: Int,
        note: String = ""
    ) = viewModelScope.launch {
        // Use the same Calendar/default-timezone path as TimeUtils.localDateOf(),
        // so a written record always lands on the exact day the user selected.
        val cal = Calendar.getInstance().apply {
            clear()
            set(day.year, day.monthValue - 1, day.dayOfMonth, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val sec = (minutes.coerceAtLeast(1) * 60).toLong()
        repo.addSession(
            Session(
                skillId = skillId,
                startEpoch = start,
                endEpoch = start + sec * 1000,
                durationSec = sec,
                note = note
            )
        )
        refresh()
    }

    /** 当前是否已设置补录密码。 */
    fun recordPasswordSet(): Boolean = repo.getRecordPassword() != null

    /** 校验补录密码是否正确（未设置密码时视为通过）。 */
    fun verifyRecordPassword(input: String): Boolean = repo.verifyRecordPassword(input)
}
