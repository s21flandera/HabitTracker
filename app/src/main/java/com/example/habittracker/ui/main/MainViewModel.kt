package com.example.habittracker.ui.main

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
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MainUiState(
    val date: String = LocalDate.now().toString(),
    val habits: List<Habit> = emptyList(),
    val entriesByHabitId: Map<Long, HabitEntry> = emptyMap(),
    val isLoading: Boolean = true,
    val categories: List<Category> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    private val currentDate = MutableStateFlow(LocalDate.now().toString())

    val uiState: StateFlow<MainUiState> = combine(
        currentDate,
        repository.observeHabits(),
        repository.observeCategories(),
        currentDate.flatMapLatest { date -> repository.observeEntriesForDate(date) }
    ) { date, habits, categories, entries ->
        MainUiState(
            date = date,
            habits = habits,
            categories = categories,
            entriesByHabitId = entries.associateBy { it.habitId },
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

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

    fun setHabitValue(habit: Habit, date: String, value: Double?) {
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

    fun clearHabit(habit: Habit, date: String) {
        viewModelScope.launch {
            repository.deleteEntry(habit.id, date)
        }
    }

    class Factory(
        private val repository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}