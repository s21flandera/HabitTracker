package com.example.habittracker

import android.app.Application
import com.example.habittracker.data.AppDatabase
import com.example.habittracker.data.HabitRepository

class App : Application() {

    val database: AppDatabase by lazy { AppDatabase.get(this) }

    val repository: HabitRepository by lazy {
        val db = database
        HabitRepository(
            habitDao = db.habitDao(),
            entryDao = db.habitEntryDao(),
            categoryDao = db.categoryDao(),
            taskDao = db.taskDao()
        )
    }
}