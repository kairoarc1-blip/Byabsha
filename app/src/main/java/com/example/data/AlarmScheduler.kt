package com.example.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

private const val SCHEDULER_TAG = "AlarmScheduler"

/**
 * Schedules real Android AlarmManager background alarms for Opening & Closing times
 * so alarms still ring and notify users even when Byabsha is minimized or closed.
 */
object AlarmScheduler {
    const val ACTION_TRIGGER_ALARM = "com.example.action.TRIGGER_BYABSHA_ALARM"
    const val EXTRA_ALARM_TYPE = "extra_alarm_type"
    const val EXTRA_ALARM_TIME = "extra_alarm_time"
    const val EXTRA_TRIGGERED_ALARM_TYPE = "extra_triggered_alarm_type"

    private const val CHANNEL_ID = "byabsha_alarm_channel_v2"
    private const val REQ_OPENING = 4101
    private const val REQ_CLOSING = 4102
    const val NOTIF_ID_OPENING = 5101
    const val NOTIF_ID_CLOSING = 5102

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Opening & Closing Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Rings at your daily Opening and Closing times."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 250L, 500L, 250L, 500L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(alarmUri, attrs)
        }
        nm.createNotificationChannel(channel)
    }

    fun scheduleDailyAlarms(context: Context, profile: BusinessProfile) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        if (!profile.onboardingCompleted || !profile.alarmEnabled) {
            cancelAll(appContext)
            return
        }
        scheduleSingleAlarm(
            context = appContext,
            alarmType = ActiveAlarmType.OPENING,
            timeHhMm = profile.dailyOpeningTime,
            requestCode = REQ_OPENING
        )
        scheduleSingleAlarm(
            context = appContext,
            alarmType = ActiveAlarmType.CLOSING,
            timeHhMm = profile.dailyClosingTime,
            requestCode = REQ_CLOSING
        )
    }

    private fun scheduleSingleAlarm(
        context: Context,
        alarmType: ActiveAlarmType,
        timeHhMm: String,
        requestCode: Int
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val normalized = FormatUtils.normalizeClosingTime(timeHhMm)
            ?: if (alarmType == ActiveAlarmType.OPENING) "09:00" else "21:00"
        val hour = normalized.substringBefore(":").toIntOrNull() ?: 9
        val minute = normalized.substringAfter(":").toIntOrNull() ?: 0

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, ByabshaAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_TYPE, alarmType.name)
            putExtra(EXTRA_ALARM_TIME, normalized)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
            Log.d(SCHEDULER_TAG, "Scheduled ${alarmType.name} alarm at $normalized (${cal.time})")
        } catch (se: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            Log.w(SCHEDULER_TAG, "Exact alarm denied, fell back to inexact: ${se.message}")
        } catch (e: Exception) {
            Log.w(SCHEDULER_TAG, "Failed to schedule ${alarmType.name} alarm: ${e.message}")
        }
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(REQ_OPENING, REQ_CLOSING).forEach { reqCode ->
            val intent = Intent(context, ByabshaAlarmReceiver::class.java).apply {
                action = ACTION_TRIGGER_ALARM
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
        cancelNotification(context, ActiveAlarmType.OPENING)
        cancelNotification(context, ActiveAlarmType.CLOSING)
    }

    fun cancelNotification(context: Context, alarmType: ActiveAlarmType) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(if (alarmType == ActiveAlarmType.OPENING) NOTIF_ID_OPENING else NOTIF_ID_CLOSING)
    }

    fun showAlarmNotification(
        context: Context,
        alarmType: ActiveAlarmType,
        timeHhMm: String,
        language: AppLanguage,
        businessName: String
    ) {
        ensureNotificationChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val s = AppStrings(language)
        val title = if (alarmType == ActiveAlarmType.OPENING) s.alarmOpeningHeadline else s.alarmClosingHeadline
        val formattedTime = FormatUtils.formatTime12h(timeHhMm)
        val body = if (businessName.isNotBlank()) "$businessName · $formattedTime" else formattedTime

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TRIGGERED_ALARM_TYPE, alarmType.name)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            if (alarmType == ActiveAlarmType.OPENING) NOTIF_ID_OPENING else NOTIF_ID_CLOSING,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(alarmUri)
            .setVibrate(longArrayOf(0L, 500L, 250L, 500L, 250L, 500L))
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()
            .apply {
                flags = flags or Notification.FLAG_INSISTENT
            }

        try {
            nm.notify(
                if (alarmType == ActiveAlarmType.OPENING) NOTIF_ID_OPENING else NOTIF_ID_CLOSING,
                notification
            )
        } catch (se: SecurityException) {
            Log.w(SCHEDULER_TAG, "Notification permission missing: ${se.message}")
        }
    }
}
