package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.TopicEntity

object ReminderNotificationHelper {

    const val CHANNEL_ID = "nodemind_gap_reminders"
    const val EXTRA_OPEN_GAP_ID = "extra_open_gap_id"
    const val EXTRA_OPEN_TOPIC_ID = "extra_open_topic_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showGapReminderNotification(
        context: Context,
        topic: TopicEntity,
        gap: KnowledgeGapEntity,
        openGapsCount: Int
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_GAP_ID, gap.id)
            putExtra(EXTRA_OPEN_TOPIC_ID, topic.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            gap.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Непонятый вопрос · ${topic.title}"
        val subtitle = if (openGapsCount > 1) {
            "${gap.question}\n\nОткрыто пробелов: $openGapsCount · Сложность ${topic.difficulty}/5"
        } else {
            "${gap.question}\n\nНапишите объяснение для себя, чтобы закрыть этот вопрос."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(gap.question)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(
                (1000 + (gap.id % 500)).toInt(),
                notification
            )
            true
        }.getOrDefault(false)
    }

    fun showEmptyTestNotification(context: Context): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NodeMind · Проверка уведомлений")
            .setContentText("Напоминания работают! Добавьте непонятый вопрос в любую тему, и я буду напоминать о нём.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(999, notification)
            true
        }.getOrDefault(false)
    }
}
