package top.godapp.mytime.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single time-investment record for a skill.
 */
@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillId: Long,
    /** Epoch millis when the session started. */
    val startEpoch: Long,
    /** Epoch millis when the session ended. */
    val endEpoch: Long,
    /** Total invested seconds (excludes any paused time). */
    val durationSec: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
