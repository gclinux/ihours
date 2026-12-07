package top.godapp.mytime.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Skill::class, Session::class, Category::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun skillDao(): SkillDao
    abstract fun sessionDao(): SessionDao
    abstract fun categoryDao(): CategoryDao
}

/** v1 -> v2: add the categories table and a nullable categoryId column on skills. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                orderIndex INTEGER NOT NULL,
                colorHex TEXT
            )
            """.trimIndent()
        )
        db.execSQL("ALTER TABLE skills ADD COLUMN categoryId INTEGER")
    }
}

/** v2 -> v3: no structural change. The Room schema hash changed only because the
 *  `categoryId` column dropped its (unused) defaultValue annotation, so we bump the
 *  version with an empty migration to keep existing databases valid. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Intentionally empty: the actual SQL schema is identical.
    }
}

/** v3 -> v4: each skill gets its own daily goal in minutes.
 *  The DEFAULT must match Skill.dailyGoalMinutes' @ColumnInfo(defaultValue),
 *  otherwise Room's post-migration schema validation fails at startup. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE skills ADD COLUMN dailyGoalMinutes INTEGER NOT NULL DEFAULT 10"
        )
    }
}
