package top.godapp.mytime.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A skill / project the user is investing time into (e.g. 背单词, 练琴, Coding).
 * Inspired by the "10,000 hours to mastery" concept in .iHour.
 */
@Entity(tableName = "skills")
data class Skill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Emoji used as the skill icon, e.g. "\uD83D\uDCBB" for coding. */
    val icon: String = "\uD83D\uDCDA",
    /** Hex color string, e.g. "#2F5BEA". */
    val colorHex: String = "#2F5BEA",
    /** Target investment in hours (default 10000 per the 一万小时 rule). */
    val targetHours: Double = 10000.0,
    /** Epoch millis when the skill was created. */
    val createdAt: Long = System.currentTimeMillis(),
    /** Sort order in the list. */
    val orderIndex: Int = 0,
    /** Soft-delete flag. */
    val archived: Boolean = false,
    /** Group this skill belongs to, or null for the "未分类" group. */
    @ColumnInfo(name = "categoryId")
    val categoryId: Long? = null,
    /**
     * This skill's own daily practice goal, in minutes. Reaching it on a given
     * day (timing, focus or 补录 combined) earns the configured coin reward.
     * The `defaultValue` must stay in sync with MIGRATION_3_4's SQL.
     */
    @ColumnInfo(name = "dailyGoalMinutes", defaultValue = "10")
    val dailyGoalMinutes: Int = 10
)
