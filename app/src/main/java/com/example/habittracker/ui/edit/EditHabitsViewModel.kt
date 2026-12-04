package com.example.habittracker.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.Category
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.HabitType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EditHabitsViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    val habits: StateFlow<List<Habit>> = repository.observeHabits()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val categories: StateFlow<List<Category>> = repository.observeCategories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun addHabit(
        name: String,
        type: HabitType,
        unit: String?,
        categoryId: Long?
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addHabit(
                Habit(
                    name = name.trim(),
                    type = type,
                    unit = if (type == HabitType.NUMBER) unit else null,
                    categoryId = categoryId
                )
            )
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun updateOrder(orderedHabits: List<Habit>) {
        viewModelScope.launch {
            orderedHabits.forEachIndexed { index, habit ->
                if (habit.sortOrder != index) {
                    repository.updateSortOrder(habit.id, index)
                }
            }
        }
    }

    class Factory(
        private val repository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditHabitsViewModel(repository) as T
        }
    }
}