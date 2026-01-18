package com.example.holoscope.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.holoscope.modals.Task

@Database(
    entities = [Task::class],
    version = 4
)
abstract class HeloScopeDb: RoomDatabase() {

    abstract val taskDao:TaskDao

}