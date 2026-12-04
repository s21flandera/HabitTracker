package com.example.habittracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dueDate IS NULL ORDER BY id DESC")
    fun observeBacklog(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE dueDate BETWEEN :from AND :to")
    fun observeBetween(from: String, to: String): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE dueDate IS NOT NULL AND isDone = 0 ORDER BY dueDate ASC")
    fun observeScheduled(): Flow<List<Task>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)
}