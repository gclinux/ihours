package top.godapp.mytime.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import top.godapp.mytime.util.TimeUtils

/** Snapshot of the global coin settings. The daily goal itself lives on each Skill. */
data class CoinState(
    val coins: Int = 0,
    val monthEarned: Int = 0,
    val dailyGoalReward: Int = 10
)

class AppRepository(private val db: AppDatabase, private val appContext: Context) {

    companion object {
        private const val DEFAULT_DAILY_GOAL_REWARD = 10
        /** Fallback for sessions whose skill no longer exists. */
        private const val FALLBACK_DAILY_GOAL_MIN = 10

        private const val KEY_COINS = "coins"
        private const val KEY_MONTH_EARNED = "coin_month_earned"
        private const val KEY_AWARDED_DAYS = "coin_awarded_days"
        private const val KEY_DAILY_GOAL_REWARD = "daily_goal_reward"
    }

    private val settingsPrefs = appContext.getSharedPreferences("ihours_settings", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Guards every read-modify-write of the coin prefs (sessions can be written
     *  from the timer coroutine and the UI coroutine at the same time). */
    private val coinLock = Any()

    // ---- 补录密码 ----
    /** 补录密码；未设置时返回 null。长度 4-8 位字符串。 */
    fun getRecordPassword(): String? =
        settingsPrefs.getString("record_pw", null)?.takeIf { it.isNotBlank() }

    fun setRecordPassword(password: String?) {
        settingsPrefs.edit().putString("record_pw", password).apply()
    }

    /** 校验补录密码（未设置密码时视为通过）。 */
    fun verifyRecordPassword(input: String): Boolean {
        val pw = getRecordPassword() ?: return true
        return input == pw
    }

    // ---- 金币 / 每日目标 ----

    private val _coinState = MutableStateFlow(readCoinState())
    val coinState: StateFlow<CoinState> = _coinState.asStateFlow()

    private fun publishCoins() {
        _coinState.value = readCoinState()
    }

    private fun readCoinState(): CoinState = CoinState(
        coins = coins(),
        monthEarned = readMonthEarned(currentMonthKey()),
        dailyGoalReward = dailyGoalReward()
    )

    fun coins(): Int = settingsPrefs.getInt(KEY_COINS, 0).coerceAtLeast(0)

    fun dailyGoalReward(): Int =
        settingsPrefs.getInt(KEY_DAILY_GOAL_REWARD, DEFAULT_DAILY_GOAL_REWARD).coerceAtLeast(0)

    private fun currentMonthKey(): String =
        TimeUtils.localDateOf(System.currentTimeMillis()).toString().take(7) // yyyy-MM

    /** Month ledger is stored as "yyyy-MM:amount;yyyy-MM:amount". */
    private fun monthLedger(): MutableMap<String, Int> =
        (settingsPrefs.getString(KEY_MONTH_EARNED, "") ?: "")
            .split(';')
            .mapNotNull { part ->
                val kv = part.split(':')
                val key = kv.getOrNull(0)
                val value = kv.getOrNull(1)?.toIntOrNull()
                if (key.isNullOrBlank() || value == null) null else key to value
            }
            .toMap().toMutableMap()

    private fun writeMonthLedger(map: Map<String, Int>) {
        settingsPrefs.edit()
            .putString(KEY_MONTH_EARNED, map.entries.joinToString(";") { "${it.key}:${it.value}" })
            .apply()
    }

    private fun readMonthEarned(monthKey: String): Int = monthLedger()[monthKey] ?: 0

    private fun addMonthEarned(monthKey: String, amount: Int) {
        if (amount <= 0) return
        val map = monthLedger()
        map[monthKey] = (map[monthKey] ?: 0) + amount
        writeMonthLedger(map)
    }

    /**
     * Keys that already received a daily-goal reward.
     * Current format: "skillId|yyyy-MM-dd".
     * Legacy format (before goals became per-skill): "yyyy-MM-dd". Those entries
     * are still honoured so switching to per-skill goals never double-pays a day.
     */
    private fun awardedDays(): MutableSet<String> =
        (settingsPrefs.getString(KEY_AWARDED_DAYS, "") ?: "")
            .split(',')
            .filter { it.isNotBlank() }
            .toMutableSet()

    /**
     * Award coins for every (skill, local day) pair whose accumulated practice
     * time reaches THAT SKILL's own dailyGoalMinutes. Timing, focus and 补录 are
     * all covered because this recomputes from the sessions table. Each pair is
     * awarded at most once: lowering a skill's goal retroactively rewards newly
     * qualifying days, while raising it never claws back coins already granted.
     */
    suspend fun syncDailyGoalRewards() {
        val sessions = db.sessionDao().getAllOnce()
        val skills = db.skillDao().getAllOnce()
        synchronized(coinLock) {
            val reward = dailyGoalReward()
            val goalMinBySkill = skills.associate { it.id to it.dailyGoalMinutes }
            val bySkillDay = mutableMapOf<String, Long>()
            val daySkills = mutableMapOf<String, MutableSet<Long>>()
            for (s in sessions) {
                val day = TimeUtils.localDateOf(s.startEpoch).toString()
                bySkillDay["${s.skillId}|$day"] =
                    (bySkillDay["${s.skillId}|$day"] ?: 0L) + s.durationSec
                daySkills.getOrPut(day) { mutableSetOf() }.add(s.skillId)
            }

            val awarded = awardedDays()
            var gained = 0
            var changed = false

            // One-time upgrade of the old "yyyy-MM-dd" records (reward was once
            // per day) into per-skill keys, so a newly added skill can still earn
            // a reward for a historical day that another skill already covered.
            val legacyDays = awarded.filter { !it.contains('|') }
            if (legacyDays.isNotEmpty()) {
                for (day in legacyDays) {
                    awarded.remove(day)
                    daySkills[day]?.forEach { skillId -> awarded.add("$skillId|$day") }
                }
                changed = true
            }

            if (reward > 0) {
                for ((key, sec) in bySkillDay) {
                    val parts = key.split('|', limit = 2)
                    val skillId = parts[0].toLongOrNull() ?: continue
                    val day = parts.getOrElse(1) { "" }
                    val goalMin = (goalMinBySkill[skillId] ?: FALLBACK_DAILY_GOAL_MIN).coerceAtLeast(1)
                    val goalSec = goalMin * 60L
                    if (sec >= goalSec && key !in awarded) {
                        awarded.add(key)
                        gained += reward
                        changed = true
                        addMonthEarned(day.take(7), reward)
                    }
                }
            }
            if (changed) {
                settingsPrefs.edit()
                    .putString(KEY_AWARDED_DAYS, awarded.joinToString(","))
                    .putInt(KEY_COINS, coins() + gained)
                    .apply()
            }
            publishCoins()
        }
    }

    /** Save the coin reward for completing a skill's daily goal (goal minutes are per-skill). */
    suspend fun setDailyGoalReward(reward: Int) {
        settingsPrefs.edit()
            .putInt(KEY_DAILY_GOAL_REWARD, reward.coerceAtLeast(0))
            .apply()
        publishCoins()
        syncDailyGoalRewards()
    }

    /** 使用金币：余额不足或数量非法时返回 false，不扣款。 */
    fun useCoins(amount: Int): Boolean = synchronized(coinLock) {
        val current = coins()
        if (amount <= 0 || amount > current) {
            false
        } else {
            settingsPrefs.edit().putInt(KEY_COINS, current - amount).apply()
            publishCoins()
            true
        }
    }

    /** 奖励金币：一键增加「完成每日目标奖励金币数」，并计入本月获得金币。 */
    fun rewardCoins(): Int = synchronized(coinLock) {
        val amount = dailyGoalReward()
        if (amount > 0) {
            settingsPrefs.edit().putInt(KEY_COINS, coins() + amount).apply()
            addMonthEarned(currentMonthKey(), amount)
            publishCoins()
            amount
        } else {
            0
        }
    }

    // ---- Skills ----
    fun skills(): Flow<List<Skill>> = db.skillDao().observeAll()
    suspend fun getSkill(id: Long): Skill? = db.skillDao().getById(id)
    suspend fun addSkill(skill: Skill): Long = db.skillDao().insert(skill)
    suspend fun updateSkill(skill: Skill) {
        db.skillDao().update(skill)
        // Editing a skill can lower its daily goal, making historical days qualify.
        syncDailyGoalRewards()
    }
    suspend fun deleteSkill(skill: Skill) = db.skillDao().delete(skill)
    suspend fun totalTargetHours(): Double = db.skillDao().totalTargetHours()

    // ---- Sessions ----
    fun sessionsForSkill(skillId: Long): Flow<List<Session>> =
        db.sessionDao().observeForSkill(skillId)

    fun sessionsForSkillBetween(skillId: Long, from: Long, to: Long): Flow<List<Session>> =
        db.sessionDao().observeForSkillBetween(skillId, from, to)

    suspend fun totalSecForSkillBetween(skillId: Long, from: Long, to: Long): Long =
        db.sessionDao().totalSecForSkillBetween(skillId, from, to)

    /** Writing a session also reconciles the daily-goal reward (including 补录). */
    suspend fun addSession(session: Session): Long {
        val id = db.sessionDao().insert(session)
        syncDailyGoalRewards()
        return id
    }

    suspend fun deleteSession(session: Session) = db.sessionDao().delete(session)

    /** One-shot snapshot of a skill's sessions, for deterministic refresh. */
    suspend fun sessionsOnce(skillId: Long): List<Session> =
        db.sessionDao().getForSkillOnce(skillId)

    fun dailyTotals(): Flow<List<DailyTotal>> = db.sessionDao().observeDailyTotals()
    fun totalsPerSkill(): Flow<List<SkillTotal>> =
        db.sessionDao().observeTotalsPerSkill()

    /**
     * Today's invested seconds per skill. The local-day window is recomputed on
     * every collection, so re-entering a screen (or crossing midnight) refreshes
     * it instead of keeping yesterday's boundary forever.
     */
    fun todayTotalsPerSkill(): Flow<List<SkillTotal>> = flow {
        val from = TimeUtils.todayStart()
        emitAll(db.sessionDao().observeTotalsPerSkillBetween(from, from + 86_400_000L))
    }
    fun dailyTotalsForSkill(skillId: Long): Flow<List<DailyTotal>> =
        db.sessionDao().observeDailyTotalsForSkill(skillId)

    suspend fun totalSecForSkill(skillId: Long): Long = db.sessionDao().totalSecForSkill(skillId)
    suspend fun totalSecBetween(from: Long, to: Long): Long =
        db.sessionDao().totalSecBetween(from, to)

    suspend fun activeDays(): Int = db.sessionDao().activeDays()

    // ---- Categories ----
    fun categories(): Flow<List<Category>> = db.categoryDao().observeAll()

    suspend fun addCategory(name: String): Long {
        val order = db.categoryDao().nextOrderIndex()
        return db.categoryDao().insert(Category(name = name.trim().ifBlank { "未命名分类" }, orderIndex = order))
    }

    suspend fun deleteCategory(category: Category) = db.categoryDao().delete(category)

    suspend fun moveSkillToCategory(skillId: Long, categoryId: Long?) =
        db.skillDao().setCategory(skillId, categoryId)

    init {
        // On first launch (and on every cold start) reconcile historical days too,
        // so 补录 records already in the database are rewarded exactly once.
        scope.launch { syncDailyGoalRewards() }
    }
}
