package com.example.habittracker.ui.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.Category
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.launch

data class TableUiState(
    val categories: List<Category> = emptyList(),
    val canGoNext: Boolean = false,
    val weekStart: String = "",
    val weekEnd: String = "",
    val dates: List<LocalDate> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val entriesByHabitAndDate: Map<Pair<Long, String>, HabitEntry> = emptyMap(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class TableViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val weekOffset = MutableStateFlow(0)

    private fun mondayOf(date: LocalDate): LocalDate {
        val dow = date.dayOfWeek.value
        return date.minusDays((dow - 1).toLong())
    }

    val uiState: StateFlow<TableUiState> = combine(
        weekOffset,
        repository.observeHabits(),
        repository.observeCategories(),
        weekOffset.flatMapLatest { offset ->
            val start = mondayOf(today.plusWeeks(offset.toLong()))
            val end = start.plusDays(6)
            repository.observeEntriesBetween(start.toString(), end.toString())
        }
    ) { offset, habits, categories, entries ->
        val start = mondayOf(today.plusWeeks(offset.toLong()))
        val dates = (0L..6L).map { start.plusDays(it) }
        TableUiState(
            weekStart = start.toString(),
            weekEnd = start.plusDays(6).toString(),
            dates = dates,
            habits = habits,
            categories = categories,
            entriesByHabitAndDate = entries.associateBy { it.habitId to it.date },
            canGoNext = offset < 0,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TableUiState()
    )

    fun previousWeek() {
        weekOffset.value -= 1
    }

    fun nextWeek() {
        if (weekOffset.value < 0) weekOffset.value += 1
    }

    fun resetToCurrentWeek() {
        weekOffset.value = 0
    }

    fun toggleHabit(habit: Habit, date: String) {
        viewModelScope.launch {
            val existing = repository.getEntry(habit.id, date)
            when {
                existing == null -> {
                    repository.upsertEntry(
                        HabitEntry(habitId = habit.id, date = date, isDone = true)
                    )
                }
                existing.isDone -> {
                    repository.deleteEntry(habit.id, date)
                }
                else -> {
                    repository.upsertEntry(existing.copy(isDone = true))
                }
            }
        }
    }

    fun setValue(habit: Habit, date: String, value: Double?) {
        viewModelScope.launch {
            repository.upsertEntry(
                HabitEntry(
                    habitId = habit.id,
                    date = date,
                    isDone = true,
                    value = value
                )
            )
        }
    }

    fun clear(habit: Habit, date: String) {
        viewModelScope.launch {
            repository.deleteEntry(habit.id, date)
        }
    }

    class Factory(
        private val repository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TableViewModel(repository) as T
        }
    }
}