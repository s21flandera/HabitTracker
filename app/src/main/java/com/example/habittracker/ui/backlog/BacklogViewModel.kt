package com.example.habittracker.ui.backlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.Category
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BacklogViewModel(
    private val repository: HabitRepository
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = repository.observeBacklog()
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

    fun addTask(title: String, categoryId: Long?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                Task(
                    title = title.trim(),
                    categoryId = categoryId
                )
            )
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isDone = !task.isDone))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun addTask(title: String, categoryId: Long?, dueDate: String?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                Task(
                    title = title.trim(),
                    categoryId = categoryId,
                    dueDate = dueDate
                )
            )
        }
    }

    fun scheduleTask(task: Task, dueDate: String) {
        viewModelScope.launch {
            repository.updateTask(task.copy(dueDate = dueDate))
        }
    }

    val scheduledTasks: StateFlow<List<Task>> = repository.observeScheduled()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    class Factory(
        private val repository: HabitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BacklogViewModel(repository) as T
        }
    }
}