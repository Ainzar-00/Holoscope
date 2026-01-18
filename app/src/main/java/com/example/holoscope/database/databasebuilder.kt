package com.example.holoscope.database


import android.content.Context
import androidx.room.Room

object DatabaseBuilder {

    @Volatile
    private var INSTANCE: HeloScopeDb? = null

    fun getDatabase(context: Context): HeloScopeDb {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                HeloScopeDb::class.java,
                "heloscope_db"
            )
                .fallbackToDestructiveMigration() // optional for version changes
                .build()
            INSTANCE = instance
            instance
        }
    }
}
