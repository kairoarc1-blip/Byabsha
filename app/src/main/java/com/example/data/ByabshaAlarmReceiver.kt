package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives scheduled Opening/Closing alarm broadcasts and BOOT_COMPLETED events so alarms
 * keep ringing with notification sound + vibration even when the app is closed or restarted.
 */
class ByabshaAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val profile = PreferencesStore(appContext).profileFlow.first()
                when (action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        AlarmScheduler.scheduleDailyAlarms(appContext, profile)
                    }
                    AlarmScheduler.ACTION_TRIGGER_ALARM -> {
                        if (profile.onboardingCompleted && profile.alarmEnabled) {
                            val typeName = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TYPE)
                            val alarmType = if (typeName == ActiveAlarmType.OPENING.name) {
                                ActiveAlarmType.OPENING
                            } else {
                                ActiveAlarmType.CLOSING
                            }
                            val timeHhMm = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TIME)
                                ?: if (alarmType == ActiveAlarmType.OPENING) profile.dailyOpeningTime else profile.dailyClosingTime

                            AlarmScheduler.showAlarmNotification(
                                context = appContext,
                                alarmType = alarmType,
                                timeHhMm = timeHhMm,
                                language = profile.language,
                                businessName = profile.businessName
                            )
                            // Immediately schedule tomorrow's occurrence
                            AlarmScheduler.scheduleDailyAlarms(appContext, profile)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
