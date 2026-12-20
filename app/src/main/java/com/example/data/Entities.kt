package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sectionCode: String,
    val title: String,
    val points: Int,
    val sortOrder: Int = 0,
    val isCustom: Boolean = false
)

@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey val dateKey: String,
    val userName: String = "",
    val checkedTaskIdsJson: String = "[]",
    val manualSubtotalsJson: String = "{}",
    val manualGrandTotal: String = "",
    val actualGrandTotal: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
