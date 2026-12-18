package com.redmibandpro.apple.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.redmibandpro.apple.MainActivity
import java.util.Calendar

/** All notifications are local on the phone. They are NOT forwarded to the band (band notification
 *  forwarding requires Gadgetbridge as the BLE owner, which this direct-BLE app does not use). */
object Notifications {
    private const val CHANNEL_DAILY = "bandpro_daily"
    private const val CHANNEL_GOAL = "bandpro_goal"
    private const val CHANNEL_MOVE = "bandpro_move"
    private const val CHANNEL_BREATH = "bandpro_breath"
    private const val CHANNEL_BEDTIME = "bandpro_bedtime"
    private const val CHANNEL_BRIEFING = "bandpro_briefing"
    private const val CHANNEL_SMART = "bandpro_smart"
    private const val ID_DAILY = 1001
    private const val ID_GOAL = 1002
    private const val ID_MOVE = 1003
    private const val ID_BREATH = 1004
    private const val ID_BEDTIME = 1005
    private const val ID_BRIEFING = 1006
    private const val ID_SMART = 1007

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_DAILY, "Daily summary", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Evening summary of steps, sleep and heart rate"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_GOAL, "Goal reached", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "When you reach your daily step goal"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_MOVE, "Movement break", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminder to stand up and move after sitting too long"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_BREATH, "Breathing break", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Guided breathing reminder"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_BEDTIME, "Bedtime reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Wind-down and bedtime reminder"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_BRIEFING, "Morning briefing", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Morning summary of sleep, readiness and resting heart rate"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_SMART, "Smart alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Notable changes from your recent baseline"
            },
        )
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun post(context: Context, id: Int, channel: String, title: String, text: String) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun postMovementBreak(context: Context) {
        post(context, ID_MOVE, CHANNEL_MOVE, "Movement break", "You have been sitting for a while. Stand up and stretch for a minute.")
    }

    fun postBreathingReminder(context: Context) {
        post(context, ID_BREATH, CHANNEL_BREATH, "Breathing break", "Take a moment to breathe. Open the app for a guided breathing exercise.")
    }

    fun postBedtimeReminder(context: Context) {
        post(context, ID_BEDTIME, CHANNEL_BEDTIME, "Bedtime reminder", "Time to wind down. A regular bedtime helps you get enough sleep.")
    }

    fun showDailySummary(context: Context, health: HealthData) {
        val day = health.today()
        val sleep = health.latestSleep()
        val parts = ArrayList<String>()
        parts += "Steps: ${day?.totalSteps ?: 0}"
        if (day?.totalActiveKcal != null) parts += "Active kcal: ${day.totalActiveKcal}"
        if (day?.standingHours != null) parts += "Standing: ${day.standingHours} h"
        if (sleep != null) parts += "Last sleep: ${sleep.asleepMin / 60}h ${sleep.asleepMin % 60}m"
        post(context, ID_DAILY, CHANNEL_DAILY, "Band Pro daily summary", parts.joinToString(" · "))
    }

    /** Post once per day when the step goal is reached. */
    fun noteGoalIfReached(context: Context, health: HealthData, goalSteps: Int = 8000) {
        val steps = health.today()?.totalSteps ?: return
        if (steps < goalSteps) return
        val prefs = context.getSharedPreferences("band_notify", Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now().toString()
        if (prefs.getString("goal_day", null) == today) return
        prefs.edit().putString("goal_day", today).apply()
        post(context, ID_GOAL, CHANNEL_GOAL, "Step goal reached", "You reached $steps steps today. Well done.")
    }

    /** Post the morning briefing at most once per day, only when there is at least one real line. */
    fun showMorningBriefing(context: Context, health: HealthData) {
        val briefing = runCatching { HealthInsights.morningBriefing(health) }.getOrNull() ?: return
        if (briefing.lines.isEmpty() && briefing.alerts.isEmpty()) return
        val prefs = context.getSharedPreferences("band_notify", Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now().toString()
        if (prefs.getString("briefing_day", null) == today) return
        prefs.edit().putString("briefing_day", today).apply()
        val text = buildString {
            append(briefing.lines.joinToString("\n"))
            if (briefing.alerts.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append(briefing.alerts.take(3).joinToString("\n") { "• ${it.title}: ${it.detail}" })
            }
        }
        post(context, ID_BRIEFING, CHANNEL_BRIEFING, "Morning briefing", text)
    }

    /** Post notable warning alerts at most once per day per set of alerts. */
    fun notifySmartAlerts(context: Context, health: HealthData) {
        val alerts = runCatching { HealthInsights.smartAlerts(health) }.getOrNull() ?: return
        val warnings = alerts.filter { it.tone == Tone.WARN }.take(3)
        if (warnings.isEmpty()) return
        val prefs = context.getSharedPreferences("band_notify", Context.MODE_PRIVATE)
        val signature = java.time.LocalDate.now().toString() + ":" + warnings.joinToString(",") { it.id }
        if (prefs.getString("alerts_sig", null) == signature) return
        prefs.edit().putString("alerts_sig", signature).apply()
        val title = if (warnings.size == 1) warnings.first().title else "Smart alerts"
        val text = warnings.joinToString("\n") { if (warnings.size == 1) it.detail else "• ${it.title}: ${it.detail}" }
        post(context, ID_SMART, CHANNEL_SMART, title, text)
    }

    fun scheduleMorningBriefing(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, MorningBriefingReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        manager.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pending)
    }

    fun scheduleDaily(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, DailySummaryReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        manager.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pending)
    }
}

class DailySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runCatching {
            val health = HealthStore(context).load()
            Notifications.showDailySummary(context, health)
        }
    }
}

class MorningBriefingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runCatching {
            val health = HealthStore(context).load()
            Notifications.showMorningBriefing(context, health)
            Notifications.notifySmartAlerts(context, health)
        }
    }
}
