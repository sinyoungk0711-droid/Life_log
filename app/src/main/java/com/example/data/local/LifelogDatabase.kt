package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalProfileEntity::class,
        LocalBlogPostEntity::class,
        LocalWeeklyReportEntity::class,
        LocalAgentMessageEntity::class,
        LocalEditorialConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LifelogDatabase : RoomDatabase() {
    abstract fun lifelogDao(): LifelogDao

    companion object {
        @Volatile
        private var INSTANCE: LifelogDatabase? = null

        fun getInstance(context: Context): LifelogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifelogDatabase::class.java,
                    "lifelog_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
