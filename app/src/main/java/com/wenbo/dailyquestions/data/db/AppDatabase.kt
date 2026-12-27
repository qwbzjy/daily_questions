package com.wenbo.dailyquestions.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Question::class, DailyReview::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao

    abstract fun reviewDao(): ReviewDao

    companion object {

        /**
         * v1 -> v2：问题从“全局列表”变为“按日期准备”。
         * 旧问题归入变更当天，作为“今天的问题”，避免直接丢失。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val today = java.time.LocalDate.now().toEpochDay()
                db.execSQL(
                    "ALTER TABLE questions ADD COLUMN date_epoch_day INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL("UPDATE questions SET date_epoch_day = $today")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_questions_date_epoch_day_order_index " +
                        "ON questions (date_epoch_day, order_index)",
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "daily_questions.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
