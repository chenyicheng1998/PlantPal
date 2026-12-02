package com.example.plantpal.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.plantpal.MainActivity
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.domain.ReminderPlanner
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Checks all plants and shows one notification for each plant that needs care. */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val isTest = inputData.getBoolean(KEY_TEST, false)
        val repository = PlantRepository.create(applicationContext)
        val items = repository.plantsWithLogs.first()
        val reminders = ReminderPlanner.dueReminders(items, LocalDate.now())

        reminders.forEach { reminder ->
            show(
                notificationId = reminder.plantId.toInt(),
                text = reminder.message,
                plantId = reminder.plantId
            )
        }

        // For the "Send reminders now" button: always give some feedback.
        if (isTest && reminders.isEmpty()) {
            val text = if (items.isEmpty()) {
                "Reminders work. Add a plant to get care reminders."
            } else {
                "Reminders work. No plant needs care today."
            }
            show(notificationId = TEST_NOTIFICATION_ID, text = text, plantId = null)
        }
        return Result.success()
    }

    // areNotificationsEnabled() also covers the Android 13 notification permission.
    @SuppressLint("MissingPermission")
    private fun show(notificationId: Int, text: String, plantId: Long?) {
        val context = applicationContext
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        createChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            if (plantId != null) putExtra(MainActivity.EXTRA_PLANT_ID, plantId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("PlantPal")
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        manager.notify(notificationId, notification)
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel("care_reminders") // the old channel that never popped up
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Care reminders",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val KEY_TEST = "test"
        private const val CHANNEL_ID = "care_reminders_high"
        private const val TEST_NOTIFICATION_ID = 0 // plant ids start at 1
    }
}