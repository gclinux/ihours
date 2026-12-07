package top.godapp.mytime.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillDao {

    @Query("SELECT * FROM skills WHERE archived = 0 ORDER BY orderIndex ASC, createdAt ASC")
    fun observeAll(): Flow<List<Skill>>

    @Query("SELECT * FROM skills WHERE id = :id")
    suspend fun getById(id: Long): Skill?

    /** One-shot load of every skill (including archived), used to read each
     *  skill's daily goal when reconciling coin rewards. */
    @Query("SELECT * FROM skills")
    suspend fun getAllOnce(): List<Skill>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(skill: Skill): Long

    @Update
    suspend fun update(skill: Skill)

    @Delete
    suspend fun delete(skill: Skill)

    @Query("SELECT COALESCE(SUM(targetHours), 0) FROM skills WHERE archived = 0")
    suspend fun totalTargetHours(): Double

    @Query("UPDATE skills SET categoryId = :categoryId WHERE id = :skillId")
    suspend fun setCategory(skillId: Long, categoryId: Long?)

    @Query("SELECT * FROM skills WHERE categoryId = :categoryId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeByCategory(categoryId: Long): Flow<List<Skill>>

    @Query("SELECT * FROM skills WHERE categoryId IS NULL ORDER BY orderIndex ASC, createdAt ASC")
    fun observeUncategorized(): Flow<List<Skill>>
}
