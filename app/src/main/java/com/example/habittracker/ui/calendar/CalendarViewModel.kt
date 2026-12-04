package com.example.habittracker.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.Category
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.Task
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CalendarUiState(
    val monthLabel: String = "",
    val month: YearMonth = YearMonth.now(),
    val weeks: List<List<LocalDate>> = emptyList(),
    val tasksByDate: Map<String, List<Task>> = emptyMap(),
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val monthOffset = MutableStateFlow(0)
    private val today = LocalDate.now()

    private fun buildMonthGrid(yearMonth: YearMonth): List<List<LocalDate>> {
        val firstOfMonth = yearMonth.atDay(1)
        val lastOfMonth = yearMonth.atEndOfMonth()
        val firstMonday = firstOfMonth.minusDays((firstOfMonth.dayOfWeek.value - 1).toLong())
        val lastSunday = lastOfMonth.plusDays((7 - lastOfMonth.dayOfWeek.value).toLong())

        val result = mutableListOf<List<LocalDate>>()
        var current = firstMonday
        while (!current.isAfter(lastSunday)) {
            result.add((0L..6L).map { current.plusDays(it) })
            current = current.plusWeeks(1)
        }
        return result
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        monthOffset,
        monthOffset.flatMapLatest { offset ->
            val month = YearMonth.from(today).plusMonths(offset.toLong())
            val from = month.atDay(1).minusDays(7).toString()
            val to = month.atEndOfMonth().plusDays(7).toString()
            repository.observeTasksBetween(from, to)
        },
        repository.observeCategories()
    ) { offset, tasks, categories ->
        val month = YearMonth.from(today).plusMonths(offset.toLong())
        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        CalendarUiState(
            monthLabel = month.format(formatter),
            month = month,
            weeks = buildMonthGrid(month),
            tasksByDate = tasks.groupBy { it.dueDate ?: "" },
            categories = categories,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    val backlogTasks: StateFlow<List<Task>> = repository.observeBacklog()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun previousMonth() { monthOffset.value -= 1 }
    fun nextMonth() { monthOffset.value += 1 }
    fun resetToCurrentMonth() { monthOffset.value = 0 }

    fun addTaskForDate(title: String, categoryId: Long?, date: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                Task(title = title.trim(), categoryId = categoryId, dueDate = date)
            )
        }
    }

    fun scheduleExistingTask(task: Task, date: String) {
        viewModelScope.launch {
            repository.updateTask(task.copy(dueDate = date))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isDone = !task.isDone))
        }
    }

    class Factory(
        private val repository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(repository) as T
        }
    }
}