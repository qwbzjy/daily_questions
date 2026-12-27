package com.wenbo.dailyquestions.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 每日问题。id 使用 UUID，便于跨设备导入时稳定合并。 */
@Entity(tableName = "questions")
data class Question(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** 每日回顾：一天一条自由文字，日期（epochDay）唯一。 */
@Entity(
    tableName = "daily_reviews",
    indices = [Index(value = ["updated_at"])],
)
data class DailyReview(
    @PrimaryKey @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
