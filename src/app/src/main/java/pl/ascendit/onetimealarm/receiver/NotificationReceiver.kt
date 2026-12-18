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

package pl.ascendit.onetimealarm.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import pl.ascendit.onetimealarm.R
import pl.ascendit.onetimealarm.logic.AlarmLogic
import pl.ascendit.onetimealarm.service.AlarmPlaybackService
import java.time.LocalDateTime

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        AlarmLogic.initialize(appContext)

        val alarmId = if (intent.hasExtra(EXTRA_ALARM_ID)) {
            intent.getLongExtra(EXTRA_ALARM_ID, 0L).takeIf { it > 0L }
        } else {
            null
        }
        val datetime = intent.getStringExtra(EXTRA_ALARM_DATETIME)
            ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

        if (alarmId == null && datetime == null) {
            Log.e(TAG, "Alarm broadcast has neither a valid ID nor datetime")
            pendingResult.finish()
            return
        }

        AlarmLogic.handleAlarmFired(appContext, alarmId, datetime) { alarm ->
            try {
                if (alarm == null) {
                    Log.e(TAG, "Fired alarm could not be found in the database")
                } else {
                    AlarmPlaybackService.start(appContext, alarm)
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Could not start alarm playback", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NotificationReceiver"
        private const val EXTRA_ALARM_ID = "ALARM_ID"
        private const val EXTRA_ALARM_DATETIME = "ALARM_DATETIME"
        const val CHANNEL_ID = "otaalarmchannel"

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    setSound(null, null)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }
}
