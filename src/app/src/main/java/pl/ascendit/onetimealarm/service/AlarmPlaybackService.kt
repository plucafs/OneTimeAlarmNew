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

package pl.ascendit.onetimealarm.service

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import pl.ascendit.onetimealarm.R
import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.helper.PendingIntentHelper
import pl.ascendit.onetimealarm.logic.AlarmLogic
import pl.ascendit.onetimealarm.logic.SettingsLogic
import pl.ascendit.onetimealarm.logic.SoundLogic
import pl.ascendit.onetimealarm.receiver.NotificationReceiver

class AlarmPlaybackService : Service() {
    private var activeNotificationId: Int? = null

    override fun onCreate() {
        super.onCreate()
        SettingsLogic.load(applicationContext)
        SoundLogic.init(applicationContext)
        NotificationReceiver.createNotificationChannel(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarm()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getLongExtra(EXTRA_ALARM_ID, 0L) ?: 0L
        val datetime = intent?.getStringExtra(EXTRA_ALARM_DATETIME)
        val alarmName = intent?.getStringExtra(EXTRA_ALARM_NAME).orEmpty()
        val parsedDatetime = datetime?.let {
            runCatching { java.time.LocalDateTime.parse(it) }.getOrNull()
        }
        if (alarmId <= 0L || parsedDatetime == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val alarm = Alarm(
            id = alarmId,
            datetime = parsedDatetime,
            name = alarmName
        )
        val notificationId = AlarmLogic.getNotificationId(alarmId)
        val notification = buildNotification(alarm, notificationId)
        activeNotificationId = notificationId
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notificationId, notification)
        }
        SoundLogic.play()
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        SoundLogic.stop()
        activeNotificationId?.let {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(it)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(alarm: Alarm, notificationId: Int): Notification {
        val stopAlarmIntent = PendingIntentHelper.createStopAlarm(this, alarm)
        val buttonIntent = PendingIntentHelper.createButtonReceiver(this, alarm, notificationId)
        val builder = NotificationCompat.Builder(this, NotificationReceiver.CHANNEL_ID).apply {
            setSmallIcon(R.drawable.ic_baseline_alarm_24)
            setContentTitle(alarm.timeStr())
            if (alarm.name.isNotEmpty()) setContentText(alarm.name)
            setCategory(NotificationCompat.CATEGORY_ALARM)
            setPriority(NotificationCompat.PRIORITY_HIGH)
            setOngoing(true)
            setAutoCancel(false)
            setContentIntent(stopAlarmIntent)
            addAction(
                R.drawable.ic_baseline_alarm_off_24,
                getString(R.string.stop_alarm_turn_off_alarm),
                buttonIntent
            )
        }

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            notificationManager.canUseFullScreenIntent()
        ) {
            builder.setFullScreenIntent(stopAlarmIntent, true)
        }
        return builder.build()
    }

    private fun stopAlarm() {
        SoundLogic.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ACTION_STOP = "pl.ascendit.onetimealarm.action.STOP_ALARM"
        private const val ACTION_START = "pl.ascendit.onetimealarm.action.START_ALARM"
        private const val EXTRA_ALARM_ID = "ALARM_ID"
        private const val EXTRA_ALARM_DATETIME = "ALARM_DATETIME"
        private const val EXTRA_ALARM_NAME = "ALARM_NAME"

        fun start(context: Context, alarm: Alarm) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ALARM_ID, alarm.id)
                putExtra(EXTRA_ALARM_DATETIME, alarm.datetime.toString())
                putExtra(EXTRA_ALARM_NAME, alarm.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
