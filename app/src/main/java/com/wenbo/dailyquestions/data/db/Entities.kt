package com.wenbo.dailyquestions.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 每日问题。id 使用 UUID，便于跨设备导入时稳定合并。
 * [dateEpochDay] 表示这组问题“为哪一天准备”：前一天晚上准备的问题，
 * 所属日期是第二天，到了当天即流转为“今天的问题”。
 */
@Entity(
    tableName = "questions",
    indices = [Index(value = ["date_epoch_day", "order_index"])],
)
data class Question(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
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
