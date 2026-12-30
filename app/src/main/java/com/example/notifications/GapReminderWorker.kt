package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.NodeMindApplication
import com.example.data.preferences.UserSettings
import java.util.Calendar
import java.util.concurrent.TimeUnit

class GapReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NodeMindApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsRepository.getSettingsOnce()

        if (!settings.remindersEnabled) {
            return Result.success()
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (ReminderScheduler.isWithinQuietHours(currentHour, settings.quietHoursStart, settings.quietHoursEnd)) {
            return Result.success()
        }

        val gap = container.knowledgeRepository.getNextGapForReminder() ?: return Result.success()
        val topic = container.knowledgeRepository.getTopicById(gap.topicId) ?: return Result.success()
        val openCount = container.knowledgeRepository.getOpenGapsCount()

        val shown = ReminderNotificationHelper.showGapReminderNotification(
            context = applicationContext,
            topic = topic,
            gap = gap,
            openGapsCount = openCount
        )
        if (shown) {
            container.knowledgeRepository.recordPushReminder(gap)
        }
        return Result.success()
    }
}

class ReminderScheduler(private val context: Context) {

    fun syncSchedule(settings: UserSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.remindersEnabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val intervalMinutes = calculateIntervalMinutes(
            remindersPerDay = settings.remindersPerDay,
            quietStart = settings.quietHoursStart,
            quietEnd = settings.quietHoursEnd
        )

        val request = PeriodicWorkRequestBuilder<GapReminderWorker>(
            intervalMinutes,
            TimeUnit.MINUTES
        ).build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    suspend fun triggerTestReminderNow(): String {
        val app = context.applicationContext as? NodeMindApplication
            ?: return "Не удалось инициализировать приложение"
        if (!ReminderNotificationHelper.hasNotificationPermission(context)) {
            return "Разрешение на уведомления не выдано"
        }
        val gap = app.container.knowledgeRepository.getNextGapForReminder()
        if (gap == null) {
            val sent = ReminderNotificationHelper.showEmptyTestNotification(context)
            return if (sent) "Тестовый пуш отправлен (активных пробелов пока нет)" else "Не удалось показать уведомление"
        }
        val topic = app.container.knowledgeRepository.getTopicById(gap.topicId)
            ?: return "Тема для пробела не найдена"
        val openCount = app.container.knowledgeRepository.getOpenGapsCount()
        val sent = ReminderNotificationHelper.showGapReminderNotification(
            context = context,
            topic = topic,
            gap = gap,
            openGapsCount = openCount
        )
        if (sent) {
            app.container.knowledgeRepository.recordPushReminder(gap)
            return "Напоминание отправлено: «${gap.question.take(40)}»"
        }
        return "Не удалось показать уведомление"
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "nodemind_gap_reminders_periodic"

        fun isWithinQuietHours(currentHour: Int, quietStart: Int, quietEnd: Int): Boolean {
            if (quietStart == quietEnd) return false
            return if (quietStart < quietEnd) {
                currentHour in quietStart until quietEnd
            } else {
                currentHour >= quietStart || currentHour < quietEnd
            }
        }

        fun calculateIntervalMinutes(
            remindersPerDay: Int,
            quietStart: Int,
            quietEnd: Int
        ): Long {
            val quietDuration = when {
                quietStart == quietEnd -> 0
                quietStart < quietEnd -> quietEnd - quietStart
                else -> (24 - quietStart) + quietEnd
            }
            val activeHours = (24 - quietDuration).coerceAtLeast(4)
            val rawMinutes = (activeHours * 60L) / remindersPerDay.coerceIn(2, 8)
            return rawMinutes.coerceIn(60L, 720L)
        }
    }
}
