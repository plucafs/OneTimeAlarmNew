/*
 * Copyright (c) 2022 Ascendit Sp. z o. o.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see https://www.gnu.org/licenses/
 *
 */

package pl.ascendit.onetimealarm.logic

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.app.AlarmManager
import android.app.NotificationManager
import pl.ascendit.onetimealarm.able.Loadable
import pl.ascendit.onetimealarm.able.Updatable
import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.data.alarm.AlarmDatabase
import pl.ascendit.onetimealarm.helper.PendingIntentHelper
import pl.ascendit.onetimealarm.service.AlarmPlaybackService
import java.time.LocalDateTime
import java.util.concurrent.Executors

object AlarmLogic {
    private const val TAG = "AlarmLogic"
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "alarm-database").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var repository: AlarmRepository? = null

    var loadable: Loadable? = null
    var updatable: Updatable? = null

    fun initialize(context: Context) {
        if (repository != null) return

        synchronized(this) {
            if (repository == null) {
                val database = AlarmDatabase.open(context.applicationContext)
                repository = AlarmRepository(
                    database.alarms,
                    AndroidAlarmScheduler(context.applicationContext)
                )
            }
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
            manager.canScheduleExactAlarms()
    }

    fun addAlarm(context: Context, alarm: Alarm) {
        initialize(context)
        updatable?.add(alarm)
        ioExecutor.execute {
            try {
                repository?.add(alarm)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to save alarm $alarm", exception)
                refreshAlarmList()
            }
        }
    }

    fun updateAlarm(context: Context, newAlarm: Alarm) {
        initialize(context)
        updatable?.replace(newAlarm)
        ioExecutor.execute {
            try {
                repository?.update(newAlarm)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to update alarm $newAlarm", exception)
                refreshAlarmList()
            }
        }
    }

    fun deleteAlarm(context: Context, alarm: Alarm) {
        initialize(context)
        updatable?.remove(alarm)
        ioExecutor.execute {
            try {
                repository?.delete(alarm)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to delete alarm $alarm", exception)
                refreshAlarmList()
            }
        }
    }

    /**
     * Resolves and consumes the alarm on the database executor before the receiver returns.
     * [onComplete] is invoked on that executor and must finish any BroadcastReceiver
     * PendingResult it owns.
     */
    fun handleAlarmFired(
        context: Context,
        alarmId: Long?,
        datetime: LocalDateTime?,
        onComplete: (Alarm?) -> Unit
    ) {
        initialize(context)
        ioExecutor.execute {
            val alarm = try {
                repository?.consume(alarmId, datetime)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to consume fired alarm", exception)
                null
            }

            if (alarm != null) {
                mainHandler.post {
                    updatable?.remove(alarm)
                    loadable?.loadData()
                }
            }

            onComplete(alarm)
        }
    }

    fun restartAllAlarms(context: Context, onComplete: (Boolean) -> Unit = {}) {
        initialize(context)
        ioExecutor.execute {
            val scheduled = try {
                repository?.rescheduleAll() ?: false
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to restore alarms", exception)
                false
            }
            onComplete(scheduled)
        }
    }

    fun hasAlarms(context: Context, onResult: (Boolean) -> Unit) {
        initialize(context)
        ioExecutor.execute {
            val result = try {
                repository?.hasAlarms() ?: false
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to inspect saved alarms", exception)
                false
            }
            mainHandler.post { onResult(result) }
        }
    }

    private fun refreshAlarmList() {
        mainHandler.post { loadable?.loadData() }
    }

    fun getNotificationId(alarmId: Long): Int =
        PendingIntentHelper.notificationId(alarmId)

    /** Kept for notifications created by older releases. */
    fun getNotificationId(datetimeStr: String): Int =
        PendingIntentHelper.legacyNotificationId(datetimeStr)

    fun alarmOff(context: Context, notificationId: Int) {
        val appContext = context.applicationContext
        SoundLogic.stop()
        appContext.stopService(Intent(appContext, AlarmPlaybackService::class.java))
        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notificationId)
    }
}
