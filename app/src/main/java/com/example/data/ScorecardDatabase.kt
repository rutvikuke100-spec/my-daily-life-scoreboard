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

        // Default 15 tasks across 4 sections totaling exactly 75 points (20 + 20 + 20 + 15)
        fun defaultSeedTasks(): List<TaskEntity> = listOf(
            // Section A: Health & Energy (20)
            TaskEntity(sectionCode = "A", title = "सकाळी लवकर उठणे व ध्यान / प्राणायाम", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "A", title = "व्यायाम / ३० मिनिटे चालणे / योगा", points = 5, sortOrder = 2),
            TaskEntity(sectionCode = "A", title = "पौष्टिक व संतुलित आहार घेतला", points = 5, sortOrder = 3),
            TaskEntity(sectionCode = "A", title = "पुरेसे पाणी व वेळेवर शांत झोप", points = 5, sortOrder = 4),

            // Section B: Mind, Joy & Relationships (20)
            TaskEntity(sectionCode = "B", title = "कृतज्ञता व सकारात्मक विचारसरणी", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "B", title = "कुटुंब / मित्रांसोबत दर्जेदार वेळ", points = 5, sortOrder = 2),
            TaskEntity(sectionCode = "B", title = "छंद / स्वतःसाठी आनंदी वेळ", points = 5, sortOrder = 3),
            TaskEntity(sectionCode = "B", title = "तणावमुक्त, शांत व हसतमुख मन", points = 5, sortOrder = 4),

            // Section C: Growth & Financial Prosperity (20)
            TaskEntity(sectionCode = "C", title = "आजच्या महत्त्वाच्या कामांचे नियोजन व पूर्णता", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "C", title = "वाचन / नवीन कौशल्य विकास (२०+ मि.)", points = 5, sortOrder = 2),
            TaskEntity(sectionCode = "C", title = "खर्चाची नोंद व बचतीची शिस्त", points = 5, sortOrder = 3),
            TaskEntity(sectionCode = "C", title = "आर्थिक प्रगतीसाठी आजची ठोस कृती", points = 5, sortOrder = 4),

            // Section D: Empowerment & Celebration (15)
            TaskEntity(sectionCode = "D", title = "इतरांना मदत किंवा सक्षम केले", points = 5, sortOrder = 1),
            TaskEntity(sectionCode = "D", title = "आजच्या छोट्या-मोठ्या यशाचा उत्सव साजरा केला", points = 5, sortOrder = 2),
            TaskEntity(sectionCode = "D", title = "माझा जीवनसंकल्प वाचून आजचा स्कोअर तपासला", points = 5, sortOrder = 3)
        )
    }
}
