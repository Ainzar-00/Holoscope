package com.example.holoscope.workmanager

import NotificationHelper
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.holoscope.database.DatabaseBuilder
import java.util.concurrent.TimeUnit


class dailyworker(context: Context,params: WorkerParameters):
    CoroutineWorker(context, params) {

    val db = DatabaseBuilder.getDatabase(applicationContext)
    val taskDao = db.taskDao

    override suspend fun doWork(): Result {
        try {
            val now = System.currentTimeMillis()
            val tomorrow = now + TimeUnit.DAYS.toMillis(1)

            val tasksOfTheDay = taskDao.getTodayTasks(now, tomorrow)

            val notificationHelper=NotificationHelper(context = this.applicationContext)

            if(tasksOfTheDay.size>0){
                notificationHelper.sendRegularNotification(
                    id=2003,
                    "Today Tasks",
                    text = "you have ${tasksOfTheDay.size} task today!!"
                )
            }

            return Result.success()
        }
        catch (e: Exception){
            return Result.retry()
        }
    }

}

