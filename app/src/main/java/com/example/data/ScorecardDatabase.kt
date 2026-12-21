package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class, DailyRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ScorecardDatabase : RoomDatabase() {
    abstract fun scorecardDao(): ScorecardDao

    companion object {
        @Volatile
        private var INSTANCE: ScorecardDatabase? = null

        fun getInstance(context: Context): ScorecardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScorecardDatabase::class.java,
                    "jivansankalp_scorecard.db"
                ).build().also { INSTANCE = it }
            }
        }

        // Default 14 editable task slots across 5 categories totaling exactly 75 points:
        // Cat 1: 9+7+5+5+5+5+5 = 41
        // Cat 2: 5+5 = 10
        // Cat 3: 5+5 = 10
        // Cat 4: 5+4 = 9
        // Cat 5: 5 = 5
        // Total: 41 + 10 + 10 + 9 + 5 = 75
        fun defaultSeedTasks(): List<TaskEntity> = listOf(
            // Category 1 (7 items = 41 pts)
            TaskEntity(sectionCode = "A", title = "कार्य १", points = 9, sortOrder = 1),
            TaskEntity(sectionCode = "A", title = "कार्य २", points = 7, sortOrder = 2),
            TaskEntity(sectionCode = "A", title = "कार्य ३", points = 5, sortOrder = 3),
            TaskEntity(sectionCode = "A", title = "कार्य ४", points = 5, sortOrder = 4),
            TaskEntity(sectionCode = "A", title = "कार्य ५", points = 5, sortOrder = 5),
            TaskEntity(sectionCode = "A", title = "कार्य ६", points = 5, sortOrder = 6),
            TaskEntity(sectionCode = "A", title = "कार्य ७", points = 5, sortOrder = 7),

            // Category 2 (2 items = 10 pts)
            TaskEntity(sectionCode = "B", title = "कार्य १", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "B", title = "कार्य २", points = 5, sortOrder = 2),

            // Category 3 (2 items = 10 pts)
            TaskEntity(sectionCode = "C", title = "कार्य १", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "C", title = "कार्य २", points = 5, sortOrder = 2),

            // Category 4 (2 items = 9 pts)
            TaskEntity(sectionCode = "D", title = "कार्य १", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "D", title = "कार्य २", points = 4, sortOrder = 2),

            // Category 5 (1 item = 5 pts)
            TaskEntity(sectionCode = "E", title = "कार्य १", points = 5, sortOrder = 1)
        )
    }
}
