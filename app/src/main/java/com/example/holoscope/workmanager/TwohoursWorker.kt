package com.example.holoscope.workmanager

import NotificationHelper
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.holoscope.database.DatabaseBuilder
import com.example.holoscope.usedconstants


class TwohoursWorker(context: Context,params: WorkerParameters):
    CoroutineWorker(context, params) {

    val db = DatabaseBuilder.getDatabase(applicationContext)
    val taskDao = db.taskDao

    override suspend fun doWork(): Result {

        val CLOSE_DEADLINE_NOTIFICATION = 2004
        val IMPORTANT_NOTIFICATION = 2005

        try {
            val missedtasks=taskDao.getMissedDeadlines(System.currentTimeMillis())
            if(missedtasks.size>0){
                missedtasks.forEach {
                    taskDao.deleteTask(it.id)
                }
            }

            val notificationHelper=NotificationHelper(context = this.applicationContext)

            val now = System.currentTimeMillis()
            val twoHoursMillis = 2 * 60 * 60 * 1000L
            val closeTasks = taskDao.getCloseDeadlines(now, twoHoursMillis)

            if(closeTasks.size>0){
                notificationHelper.sendUrgentNotification(
                    CLOSE_DEADLINE_NOTIFICATION,
                    "Close Deadlines" ,
                    "${closeTasks.fold(""){acc, task -> acc+task.title }}")
            }
            else{
                notificationHelper.cancelNotification(CLOSE_DEADLINE_NOTIFICATION)
            }

            val importanttasks=taskDao.getImportantTasks(usedconstants.importantstring, usedconstants.veryimportantstring)
            if(importanttasks.size>0){
                notificationHelper.sendUrgentNotification(
                    IMPORTANT_NOTIFICATION,
                    "${importanttasks.size} Important Tasks" ,
                    "${importanttasks.fold(""){acc, task -> acc+","+task.title }}")
            }
            else{
                notificationHelper.cancelNotification(IMPORTANT_NOTIFICATION)
            }

            return Result.success()
        }
        catch (e: Exception){
            return Result.retry()
        }

    }



}
