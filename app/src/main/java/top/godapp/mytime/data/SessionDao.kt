package top.godapp.mytime.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * One row = one local-day bucket of total invested seconds.
 * dayStart is the UTC midnight epoch for the bucket.
 */
data class DailyTotal(
    val dayStart: Long,
    val totalSec: Long
)

data class SkillTotal(val skillId: Long, val totalSec: Long)

@Dao
interface SessionDao {

    @Query(
        """SELECT skillId AS skillId, COALESCE(SUM(durationSec), 0) AS totalSec
           FROM sessions GROUP BY skillId"""
    )
    fun observeTotalsPerSkill(): Flow<List<SkillTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: Session): Long

    @Delete
    suspend fun delete(session: Session)

    @Query("SELECT * FROM sessions WHERE skillId = :skillId ORDER BY startEpoch DESC")
    fun observeForSkill(skillId: Long): Flow<List<Session>>

    /** One-shot load for the given skill. Used so the detail screen can refresh
     *  deterministically after a write instead of relying on invalidation timing. */
    @Query(
        """SELECT id, skillId, startEpoch, endEpoch, durationSec,
                  COALESCE(note, '') AS note, COALESCE(createdAt, 0) AS createdAt
           FROM sessions WHERE skillId = :skillId ORDER BY startEpoch DESC"""
    )
    suspend fun getForSkillOnce(skillId: Long): List<Session>

    /** One-shot load of every session, used to reconcile daily-goal coin rewards. */
    @Query(
        """SELECT id, skillId, startEpoch, endEpoch, durationSec,
                  COALESCE(note, '') AS note, COALESCE(createdAt, 0) AS createdAt
           FROM sessions"""
    )
    suspend fun getAllOnce(): List<Session>

    @Query(
        """SELECT * FROM sessions
           WHERE skillId = :skillId AND startEpoch >= :from AND startEpoch < :to
           ORDER BY startEpoch ASC"""
    )
    fun observeForSkillBetween(skillId: Long, from: Long, to: Long): Flow<List<Session>>

    @Query(
        """SELECT COALESCE(SUM(durationSec), 0) FROM sessions
           WHERE skillId = :skillId AND startEpoch >= :from AND startEpoch < :to"""
    )
    suspend fun totalSecForSkillBetween(skillId: Long, from: Long, to: Long): Long

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM sessions WHERE skillId = :skillId")
    suspend fun totalSecForSkill(skillId: Long): Long

    /** Per-skill totals inside a local-day window; used to compute today's
     *  remaining time towards each skill's own daily goal. */
    @Query(
        """SELECT skillId AS skillId, COALESCE(SUM(durationSec), 0) AS totalSec
           FROM sessions WHERE startEpoch >= :from AND startEpoch < :to
           GROUP BY skillId"""
    )
    fun observeTotalsPerSkillBetween(from: Long, to: Long): Flow<List<SkillTotal>>

    @Query(
        """SELECT (startEpoch / 86400000) * 86400000 AS dayStart,
                  COALESCE(SUM(durationSec), 0) AS totalSec
           FROM sessions GROUP BY dayStart ORDER BY dayStart ASC"""
    )
    fun observeDailyTotals(): Flow<List<DailyTotal>>

    @Query(
        """SELECT (startEpoch / 86400000) * 86400000 AS dayStart,
                  COALESCE(SUM(durationSec), 0) AS totalSec
           FROM sessions WHERE skillId = :skillId GROUP BY dayStart ORDER BY dayStart ASC"""
    )
    fun observeDailyTotalsForSkill(skillId: Long): Flow<List<DailyTotal>>

    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM sessions WHERE startEpoch >= :from AND startEpoch < :to")
    suspend fun totalSecBetween(from: Long, to: Long): Long

    @Query("SELECT COUNT(DISTINCT (startEpoch / 86400000)) FROM sessions")
    suspend fun activeDays(): Int
}
