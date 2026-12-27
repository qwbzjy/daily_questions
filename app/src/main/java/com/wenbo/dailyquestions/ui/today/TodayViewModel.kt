package com.wenbo.dailyquestions.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wenbo.dailyquestions.data.QuestionRepository
import com.wenbo.dailyquestions.data.db.Question
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(
    private val repository: QuestionRepository,
) : ViewModel() {

    val questions: StateFlow<List<Question>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun moveUp(question: Question, all: List<Question>) = move(question, all, -1)

    fun moveDown(question: Question, all: List<Question>) = move(question, all, 1)

    fun delete(question: Question) {
        viewModelScope.launch { repository.delete(question.id) }
    }

    /** 行内快速编辑（今日页的长按菜单里提供简单改名）。 */
    fun rename(question: Question, text: String) {
        viewModelScope.launch { repository.updateText(question.id, text) }
    }

    private fun move(question: Question, all: List<Question>, delta: Int) {
        val index = all.indexOfFirst { it.id == question.id }
        val target = index + delta
        if (index < 0 || target !in all.indices) return
        val reordered = all.toMutableList().apply {
            val item = removeAt(index)
            add(target, item)
        }
        viewModelScope.launch { repository.reorder(reordered) }
    }
}
