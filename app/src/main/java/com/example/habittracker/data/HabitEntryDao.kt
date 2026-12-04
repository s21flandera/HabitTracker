package com.example.habittracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitEntryDao {

    @Query("SELECT * FROM habit_entries WHERE date = :date")
    fun observeForDate(date: String): Flow<List<HabitEntry>>

    @Query("SELECT * FROM habit_entries WHERE date BETWEEN :from AND :to")
    fun observeBetween(from: String, to: String): Flow<List<HabitEntry>>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getOne(habitId: Long, date: String): HabitEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HabitEntry)

    @Query("DELETE FROM habit_entries WHERE habitId = :habitId AND date = :date")
    suspend fun delete(habitId: Long, date: String)
}