package top.godapp.mytime.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A user-defined group that skills can be organized under (e.g. 语言 / 运动 / 工作).
 * Skills with a null [Skill.categoryId] are shown under the "未分类" pseudo-group.
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Sort order of the group in the list. */
    val orderIndex: Int = 0,
    /** Optional accent color (hex) used for the group header. Null = theme default. */
    val colorHex: String? = null
)
