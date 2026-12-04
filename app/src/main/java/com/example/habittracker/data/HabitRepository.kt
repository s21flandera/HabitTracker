package com.example.habittracker.data

import kotlinx.coroutines.flow.Flow

class HabitRepository(
    private val habitDao: HabitDao,
    private val entryDao: HabitEntryDao,
    private val categoryDao: CategoryDao,
    private val taskDao: TaskDao
) {
    // Habits
    fun observeHabits(): Flow<List<Habit>> = habitDao.observeAll()
    suspend fun addHabit(habit: Habit): Long = habitDao.insert(habit)
    suspend fun updateHabit(habit: Habit) = habitDao.update(habit)
    suspend fun deleteHabit(habit: Habit) = habitDao.delete(habit)
    suspend fun updateSortOrder(habitId: Long, order: Int) = habitDao.updateSortOrder(habitId, order)

    // Entries
    fun observeEntriesForDate(date: String): Flow<List<HabitEntry>> = entryDao.observeForDate(date)
    fun observeEntriesBetween(from: String, to: String): Flow<List<HabitEntry>> = entryDao.observeBetween(from, to)
    suspend fun getEntry(habitId: Long, date: String): HabitEntry? = entryDao.getOne(habitId, date)
    suspend fun upsertEntry(entry: HabitEntry) = entryDao.upsert(entry)
    suspend fun deleteEntry(habitId: Long, date: String) = entryDao.delete(habitId, date)

    // Categories
    fun observeCategories(): Flow<List<Category>> = categoryDao.observeAll()
    suspend fun addCategory(category: Category): Long = categoryDao.insert(category)
    suspend fun updateCategory(category: Category) = categoryDao.update(category)
    suspend fun deleteCategory(category: Category) = categoryDao.delete(category)

    // Tasks
    fun observeBacklog(): Flow<List<Task>> = taskDao.observeBacklog()
    fun observeTasksBetween(from: String, to: String): Flow<List<Task>> = taskDao.observeBetween(from, to)
    suspend fun addTask(task: Task): Long = taskDao.insert(task)
    suspend fun updateTask(task: Task) = taskDao.update(task)
    suspend fun deleteTask(task: Task) = taskDao.delete(task)
}