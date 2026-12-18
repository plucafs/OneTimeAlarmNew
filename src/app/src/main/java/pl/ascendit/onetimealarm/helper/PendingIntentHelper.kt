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

package pl.ascendit.onetimealarm.helper

import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_MUTABLE
import android.app.PendingIntent.FLAG_NO_CREATE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.Context
import android.content.Intent
import pl.ascendit.onetimealarm.MainActivity
import pl.ascendit.onetimealarm.StopAlarmActivity
import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.service.AlarmPlaybackService
import pl.ascendit.onetimealarm.receiver.ButtonReceiver
import pl.ascendit.onetimealarm.receiver.NotificationReceiver

object PendingIntentHelper {
    private const val ACTION_ALARM_FIRE =
        "pl.ascendit.onetimealarm.action.FIRE_ALARM"
    private const val EXTRA_ALARM_ID = "ALARM_ID"
    private const val EXTRA_ALARM_DATETIME = "ALARM_DATETIME"
    private const val EXTRA_ALARM_TIME24 = "ALARM_TIME24"
    private const val EXTRA_ALARM_NAME = "ALARM_NAME"
    private const val EXTRA_NOTIFICATION_ID = "NOTIFICATION_ID"
    private const val EXTRA_ACTION = "ACTION"

    fun createStopAlarm(context: Context, alarm: Alarm) : PendingIntent {
        val intent = Intent(context, StopAlarmActivity::class.java)
        intent.putExtra(EXTRA_ALARM_ID, alarm.id)
        intent.putExtra(EXTRA_ALARM_DATETIME, alarm.datetime.toString())
        intent.putExtra(EXTRA_ALARM_TIME24, alarm.timeStr())
        intent.putExtra(EXTRA_ALARM_NAME, alarm.name)
        return PendingIntent.getActivity(
            context,
            requestCode(alarm.id),
            intent,
            FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
        )
    }

    fun createNotificationReceiver(context: Context, alarm: Alarm) : PendingIntent {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_ALARM_FIRE
        }
        intent.putExtra(EXTRA_ALARM_ID, alarm.id)
        intent.putExtra(EXTRA_ALARM_DATETIME, alarm.datetime.toString())
        return PendingIntent.getBroadcast(
            context,
            requestCode(alarm.id),
            intent,
            FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
        )
    }

    fun findLegacyNotificationReceiver(context: Context, alarm: Alarm) : PendingIntent? {
        val intent = Intent(context, NotificationReceiver::class.java)
        intent.putExtra(EXTRA_ALARM_DATETIME, alarm.datetime.toString())
        val legacyRequestCode = "nreciever${alarm.datetime}".hashCode()
        return PendingIntent.getBroadcast(
            context,
            legacyRequestCode,
            intent,
            FLAG_NO_CREATE or FLAG_MUTABLE
        )
    }

    fun createShowAlarms(context: Context, alarm: Alarm) : PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        intent.putExtra(EXTRA_ALARM_ID, alarm.id)
        return PendingIntent.getActivity(
            context,
            requestCode(alarm.id),
            intent,
            FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
        )
    }

    fun createButtonReceiver(context: Context, alarm: Alarm, notificationId: Int) : PendingIntent {
        val intent = Intent(context, ButtonReceiver::class.java)
        intent.putExtra(EXTRA_ALARM_ID, alarm.id)
        intent.putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        intent.putExtra(EXTRA_ACTION, AlarmPlaybackService.ACTION_STOP)
        return PendingIntent.getBroadcast(
            context,
            requestCode(alarm.id),
            intent,
            FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE
        )
    }

    internal fun requestCode(alarmId: Long): Int = alarmId.toInt()

    fun notificationId(alarmId: Long): Int = alarmId.toInt()

    fun legacyNotificationId(datetimeStr: String): Int {
        return "notification${datetimeStr}".hashCode()
    }
}
