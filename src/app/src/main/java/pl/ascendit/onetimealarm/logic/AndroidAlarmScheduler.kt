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

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.util.Log
import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.helper.PendingIntentHelper
import pl.ascendit.onetimealarm.helper.TimeHelper

internal class AndroidAlarmScheduler(context: Context) : AlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager =
        appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExactAlarms(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
    }

    override fun schedule(alarm: Alarm): Boolean {
        if (!canScheduleExactAlarms()) {
            Log.w(TAG, "Exact-alarm access is not granted; leaving alarm ${alarm.id} saved but unscheduled")
            return false
        }

        return try {
            val operation = PendingIntentHelper.createNotificationReceiver(appContext, alarm)
            val showIntent = PendingIntentHelper.createShowAlarms(appContext, alarm)
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(
                    TimeHelper.toEpochMilli(alarm.datetime),
                    showIntent
                ),
                operation
            )
            true
        } catch (exception: SecurityException) {
            Log.e(TAG, "Unable to schedule exact alarm ${alarm.id}", exception)
            false
        }
    }

    override fun cancel(alarm: Alarm) {
        alarmManager.cancel(PendingIntentHelper.createNotificationReceiver(appContext, alarm))
        cancelLegacy(alarm)
    }

    override fun cancelLegacy(alarm: Alarm) {
        PendingIntentHelper.findLegacyNotificationReceiver(appContext, alarm)?.let {
            alarmManager.cancel(it)
        }
    }

    companion object {
        private const val TAG = "AndroidAlarmScheduler"
    }
}
