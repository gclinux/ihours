package top.godapp.mytime

import android.app.Application
import androidx.room.Room
import top.godapp.mytime.data.AppDatabase
import top.godapp.mytime.data.AppRepository
import top.godapp.mytime.data.MIGRATION_1_2
import top.godapp.mytime.data.MIGRATION_2_3
import top.godapp.mytime.data.MIGRATION_3_4
import top.godapp.mytime.timer.TimerManager

class IHoursApplication : Application() {

    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "ihours.db"
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .fallbackToDestructiveMigration()
            .build()
        repository = AppRepository(db, this)
        TimerManager.init(this, repository)
    }
}
