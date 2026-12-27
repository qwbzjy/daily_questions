package com.wenbo.dailyquestions.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {

    @Query("SELECT * FROM questions ORDER BY date_epoch_day ASC, order_index ASC, created_at ASC")
    fun observeAll(): Flow<List<Question>>

    @Query("SELECT * FROM questions WHERE date_epoch_day = :epochDay ORDER BY order_index ASC, created_at ASC")
    fun observeByDate(epochDay: Long): Flow<List<Question>>

    @Query("SELECT * FROM questions ORDER BY date_epoch_day ASC, order_index ASC, created_at ASC")
    suspend fun getAll(): List<Question>

    @Query("SELECT DISTINCT date_epoch_day FROM questions ORDER BY date_epoch_day DESC")
    fun observeQuestionDays(): Flow<List<Long>>

    @Query("SELECT * FROM questions WHERE date_epoch_day = :epochDay ORDER BY order_index ASC, created_at ASC")
    suspend fun getByDate(epochDay: Long): List<Question>

    @Query("SELECT COUNT(*) FROM questions WHERE date_epoch_day = :epochDay")
    suspend fun countByDate(epochDay: Long): Int

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getById(id: String): Question?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(question: Question)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(questions: List<Question>)

    @Update
    suspend fun update(question: Question)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM questions")
    suspend fun deleteAll()

    @Query("SELECT MAX(order_index) FROM questions WHERE date_epoch_day = :epochDay")
    suspend fun maxOrderIndex(epochDay: Long): Int?

    @Query("DELETE FROM questions WHERE date_epoch_day = :epochDay")
    suspend fun deleteByDate(epochDay: Long)
}

@Dao
interface ReviewDao {

    @Query("SELECT * FROM daily_reviews ORDER BY date_epoch_day DESC")
    fun observeAll(): Flow<List<DailyReview>>

    @Query("SELECT * FROM daily_reviews WHERE date_epoch_day = :epochDay")
    fun observeByDate(epochDay: Long): Flow<DailyReview?>

    @Query("SELECT * FROM daily_reviews WHERE date_epoch_day = :epochDay")
    suspend fun getByDate(epochDay: Long): DailyReview?

    @Query("SELECT * FROM daily_reviews ORDER BY date_epoch_day ASC")
    suspend fun getAll(): List<DailyReview>

    /** 只导出有实际内容的回顾。 */
    @Query("SELECT * FROM daily_reviews WHERE TRIM(content) != '' ORDER BY date_epoch_day ASC")
    suspend fun getNonEmpty(): List<DailyReview>

    @Query("SELECT COUNT(*) FROM daily_reviews")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: DailyReview)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reviews: List<DailyReview>)

    @Query("DELETE FROM daily_reviews WHERE date_epoch_day = :epochDay")
    suspend fun deleteByDate(epochDay: Long)

    @Query("DELETE FROM daily_reviews")
    suspend fun deleteAll()
}
