package com.wenbo.dailyquestions.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.dailyquestions.data.QuestionRepository
import com.wenbo.dailyquestions.data.ReviewRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** 历史时间线上的某一天：那天的题目与回顾。 */
data class HistoryDay(
    val dateEpochDay: Long,
    val questions: List<String>,
    val review: String?,
) {
    val hasReview: Boolean get() = !review.isNullOrBlank()
    val hasQuestions: Boolean get() = questions.isNotEmpty()
}

class HistoryViewModel(
    questionRepository: QuestionRepository,
    reviewRepository: ReviewRepository,
) : ViewModel() {

    /** 按日期倒序；只包含“有题目”或“有回顾”的日期。 */
    val days: StateFlow<List<HistoryDay>> = combine(
        questionRepository.observeAll(),
        reviewRepository.observeAll(),
    ) { questions, reviews ->
        buildHistoryDays(questions, reviews)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** 把问题与回顾合并成按日期倒序的时间线。 */
fun buildHistoryDays(
    questions: List<com.wenbo.dailyquestions.data.db.Question>,
    reviews: List<com.wenbo.dailyquestions.data.db.DailyReview>,
): List<HistoryDay> {
    val questionsByDay = questions
        .filter { it.text.isNotBlank() }
        .groupBy { it.dateEpochDay }
        .mapValues { (_, list) -> list.sortedBy { it.orderIndex }.map { it.text } }
    val reviewsByDay = reviews
        .filter { it.content.isNotBlank() }
        .associateBy { it.dateEpochDay }

    return (questionsByDay.keys + reviewsByDay.keys)
        .sortedDescending()
        .map { day ->
            HistoryDay(
                dateEpochDay = day,
                questions = questionsByDay[day].orEmpty(),
                review = reviewsByDay[day]?.content,
            )
        }
}
