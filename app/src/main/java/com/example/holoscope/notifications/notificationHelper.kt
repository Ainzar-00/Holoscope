import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.holoscope.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "task_reminder_channel"
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for tasks"
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("RemoteViewLayout", "MissingPermission")
    fun sendUrgentNotification(
        id: Int,
        mainTitle: String,
        subtitle: String,
        taskCount: Int = 0,
        clickIntent: Intent? = null,
        persistent: Boolean =false
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
            }

            val pendingIntent = clickIntent?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }

            val remote = try {
                RemoteViews(context.packageName, R.layout.notification_urgent).apply {
                    setTextViewText(R.id.appName, "Holoscope")
                    setTextViewText(R.id.mainTitle, mainTitle)
                    setTextViewText(R.id.subtitle, subtitle)
                    setImageViewResource(R.id.appIcon, R.drawable.ic_check)
                }
            } catch (e: Exception) {
                sendRegularNotification(id, mainTitle, subtitle, clickIntent)
                return
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setCustomContentView(remote)
                .setCustomBigContentView(remote)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(!persistent)
                .setOngoing(persistent)
                .setContentTitle(mainTitle)
                .setContentText(subtitle)

            pendingIntent?.let { builder.setContentIntent(it) }

            NotificationManagerCompat.from(context).notify(id, builder.build())

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    fun sendRegularNotification(
        id: Int,
        title: String,
        text: String,
        clickIntent: Intent? = null
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return
                }
            }

            val pendingIntent = clickIntent?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)

            pendingIntent?.let { builder.setContentIntent(it) }

            NotificationManagerCompat.from(context).notify(id, builder.build())

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelNotification(id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }
}