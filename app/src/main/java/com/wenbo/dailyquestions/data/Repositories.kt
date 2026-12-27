package com.wenbo.dailyquestions.data

import com.wenbo.dailyquestions.data.db.DailyReview
import com.wenbo.dailyquestions.data.db.Question
import com.wenbo.dailyquestions.data.db.QuestionDao
import com.wenbo.dailyquestions.data.db.ReviewDao
import com.wenbo.dailyquestions.domain.DefaultQuestions
import com.wenbo.dailyquestions.domain.SystemDateProvider
import com.wenbo.dailyquestions.domain.DateProvider
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class QuestionRepository(
    private val dao: QuestionDao,
    private val settings: SettingsRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {

    fun observeAll(): Flow<List<Question>> = dao.observeAll()

    suspend fun getAll(): List<Question> = dao.getAll()

    /** 首次启动写入默认三问；之后用户删光也不会自动复活。 */
    suspend fun ensureSeeded() {
        if (settings.isQuestionsSeeded()) return
        val existing = dao.getAll()
        if (existing.isEmpty()) {
            val time = now()
            dao.upsertAll(
                DefaultQuestions.mapIndexed { index, text ->
                    Question(
                        id = UUID.randomUUID().toString(),
                        text = text,
                        orderIndex = index,
                        createdAt = time,
                        updatedAt = time,
                    )
                },
            )
        }
        settings.markQuestionsSeeded()
    }

    suspend fun add(text: String): Question? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val time = now()
        val order = (dao.maxOrderIndex() ?: -1) + 1
        val question = Question(
            id = UUID.randomUUID().toString(),
            text = trimmed,
            orderIndex = order,
            createdAt = time,
            updatedAt = time,
        )
        dao.upsert(question)
        return question
    }

    suspend fun updateText(id: String, text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val current = dao.getById(id) ?: return false
        if (current.text == trimmed) return false
        dao.update(current.copy(text = trimmed, updatedAt = now()))
        return true
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    /** 按当前列表顺序重排（用于上移/下移）。 */
    suspend fun reorder(ordered: List<Question>) {
        val time = now()
        ordered.forEachIndexed { index, question ->
            if (question.orderIndex != index) {
                dao.update(question.copy(orderIndex = index, updatedAt = time))
            }
        }
    }

    /** 恢复默认三问：替换当前问题列表。 */
    suspend fun resetToDefaults() {
        val time = now()
        dao.deleteAll()
        dao.upsertAll(
            DefaultQuestions.mapIndexed { index, text ->
                Question(
                    id = UUID.randomUUID().toString(),
                    text = text,
                    orderIndex = index,
                    createdAt = time,
                    updatedAt = time,
                )
            },
        )
        settings.markQuestionsSeeded()
    }
}

class ReviewRepository(
    private val dao: ReviewDao,
    private val dateProvider: DateProvider = SystemDateProvider,
    private val now: () -> Long = System::currentTimeMillis,
) {

    fun observeAll(): Flow<List<DailyReview>> = dao.observeAll()

    fun observeByDate(dateEpochDay: Long): Flow<DailyReview?> = dao.observeByDate(dateEpochDay)

    suspend fun getByDate(dateEpochDay: Long): DailyReview? = dao.getByDate(dateEpochDay)

    suspend fun getAll(): List<DailyReview> = dao.getAll()

    suspend fun getNonEmpty(): List<DailyReview> = dao.getNonEmpty()

    /**
     * 保存当天内容。空内容且库中无记录时不创建行；
     * 内容无变化时跳过写入，避免无意义的 updatedAt 抖动。
     */
    suspend fun save(dateEpochDay: Long, content: String): Boolean {
        val existing = dao.getByDate(dateEpochDay)
        if (existing == null && content.isBlank()) return false
        if (existing != null && existing.content == content) return false
        val time = now()
        dao.upsert(
            DailyReview(
                dateEpochDay = dateEpochDay,
                content = content,
                createdAt = existing?.createdAt ?: time,
                updatedAt = time,
            ),
        )
        return true
    }

    suspend fun delete(dateEpochDay: Long) = dao.deleteByDate(dateEpochDay)
}
