package com.example.holoscope.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.example.holoscope.modals.Task
import com.example.holoscope.usedconstants
import java.time.LocalDate

@Dao
interface TaskDao {

    @Upsert
    suspend fun addtask(task: Task)

    @Query("SELECT * FROM Task ORDER BY date DESC")
    fun getAllTasks(): LiveData<List<Task>>

    @Query("DELETE FROM Task\n" + "WHERE id = :id;")
    suspend fun deleteTask(id: Int)

    @Query("SELECT * FROM task WHERE deadline BETWEEN :start AND :end;")
    fun getTasksByDay(start: Long,end: Long): LiveData<List<Task>>

    @Query("Select * from task Where deadline<=:date")
    fun getMissedDeadlines(date:Long): List<Task>


    @Query("SELECT * FROM task WHERE deadline BETWEEN :start AND :end")
    suspend fun getTodayTasks(start: Long, end: Long): List<Task>

    @Query("SELECT * FROM task WHERE deadline > :time AND deadline <= :time + :window")
    suspend fun getCloseDeadlines(time: Long, window: Long): List<Task>

    @Query("Select * from task where importance = :importantv1 OR importance = :importantv2")
    suspend fun getImportantTasks(importantv1: String,importantv2: String): List<Task>

}