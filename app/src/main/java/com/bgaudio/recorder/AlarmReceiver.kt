package com.bgaudio.recorder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            reschedulePendingTasks(context)
            return
        }
        val taskId = intent.getLongExtra("task_id", 0L)
        val notificationId = taskId.toInt()
        val action = intent.getStringExtra("task_action")
        if (action == "done" || action == "snooze") {
            updateTask(context, taskId, action == "snooze")
            return
        }
        val title = intent.getStringExtra("task_title") ?: "Task reminder"
        val channelId = "task_reminders"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Audible reminders for tasks and appointments"
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 700, 300, 700)
            }
            nm.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, TaskPlannerActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val doneIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra("task_id", taskId)
            putExtra("task_action", "done")
        }
        val snoozeIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra("task_id", taskId)
            putExtra("task_action", "snooze")
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            notificationId + 1_000_000,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 2_000_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Task Reminder — time to act")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .addAction(android.R.drawable.ic_lock_idle_alarm, "Snooze 10 min", snoozePending)
            .addAction(android.R.drawable.checkbox_on_background, "Done", donePending)
            .build()
        nm.notify(notificationId, notification)
    }

    private fun reschedulePendingTasks(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        TaskStore.load(context)
            .filter { !it.done && it.dueAtMs > System.currentTimeMillis() }
            .forEach { task ->
                val pendingIntent = taskPendingIntent(context, task.id, task.title)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !alarmManager.canScheduleExactAlarms()
                ) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        task.dueAtMs,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        task.dueAtMs,
                        pendingIntent
                    )
                }
            }
    }

    private fun updateTask(context: Context, taskId: Long, snooze: Boolean) {
        val tasks = TaskStore.load(context)
        val index = tasks.indexOfFirst { it.id == taskId }
        if (index < 0) return
        val task = tasks[index]
        if (snooze) {
            val snoozed = task.copy(dueAtMs = System.currentTimeMillis() + 10 * 60_000L)
            tasks[index] = snoozed
            TaskStore.save(context, tasks)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozed.dueAtMs,
                taskPendingIntent(context, snoozed.id, snoozed.title)
            )
        } else {
            tasks[index] = task.copy(done = true)
            TaskStore.save(context, tasks)
        }
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(taskId.toInt())
    }

    companion object {
        fun taskPendingIntent(context: Context, id: Long, title: String): PendingIntent {
            val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
                putExtra("task_id", id)
                putExtra("task_title", title)
            }
            return PendingIntent.getBroadcast(
                context,
                id.toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
