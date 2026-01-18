package com.example.holoscope

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.holoscope.calendar.CalenderActivity
import com.example.holoscope.reminders.Myreminders
import com.example.holoscope.workmanager.TwohoursWorker
import com.example.holoscope.workmanager.dailyworker
import pub.devrel.easypermissions.EasyPermissions
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity(), EasyPermissions.PermissionCallbacks {
    val NOTIFICATION_PERMISSION=1002

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val mycalendarv=findViewById<LinearLayout>(R.id.mycalendar)
        val myreminderv=findViewById<LinearLayout>(R.id.myreminder)

        myreminderv.setOnClickListener {
            val intent= Intent(this, Myreminders::class.java)
            startActivity(intent)
        }

        mycalendarv.setOnClickListener {
            val intent= Intent(this, CalenderActivity::class.java)
            startActivity(intent)
        }

      if(!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)){
            requestNotificationPermission()
        }

    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
                EasyPermissions.requestPermissions(
                    this,
                    "This app needs notification permission to show task reminders",
                    NOTIFICATION_PERMISSION,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }

        }
    }


    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onPermissionsGranted(requestCode: Int, perms: List<String>) {
        if (requestCode == NOTIFICATION_PERMISSION) {

            val now = Calendar.getInstance()
            val midnight = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            val initialDelay = midnight.timeInMillis - now.timeInMillis

            val dailyworkerrequest= PeriodicWorkRequest.Builder(dailyworker::class.java,1, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .build()

            val frequentworkerrequest=  PeriodicWorkRequestBuilder<TwohoursWorker>(
                2,
                TimeUnit.HOURS,
            ).build()



            val workmanager= WorkManager.getInstance(this)

            workmanager.enqueueUniquePeriodicWork(
                "dailyWorker",
                ExistingPeriodicWorkPolicy.REPLACE,
                dailyworkerrequest
            )


            workmanager.enqueueUniquePeriodicWork(
                "frequentWorker",
                ExistingPeriodicWorkPolicy.REPLACE,
                frequentworkerrequest
            )

        }
    }


    override fun onPermissionsDenied(requestCode: Int, perms: List<String>) {
        Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }
}
