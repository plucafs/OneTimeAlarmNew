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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import pl.ascendit.onetimealarm.logic.AlarmLogic
import pl.ascendit.onetimealarm.service.AlarmPlaybackService

/* Receives when Button is pressed on notification */
class ButtonReceiver : BroadcastReceiver() {
    val lTag = "ButtonReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        val intNotificationId =
            intent.getIntExtra("NOTIFICATION_ID", Int.MIN_VALUE)
        val notificationId = when {
            intNotificationId != Int.MIN_VALUE -> intNotificationId
            intent.hasExtra("ALARM_ID") ->
                AlarmLogic.getNotificationId(intent.getLongExtra("ALARM_ID", 0L))
            else ->
                intent.getStringExtra("NOTIFICATION_ID")?.toIntOrNull() ?: Int.MIN_VALUE
        }
        if (notificationId == Int.MIN_VALUE) {
            Log.e(lTag, "notificationId is missing or invalid")
            return
        }

        val action = intent.getStringExtra("ACTION")
        if (action == "off" || action == AlarmPlaybackService.ACTION_STOP) {
            Log.d(lTag, "alarm turned off")
            AlarmLogic.alarmOff(context, notificationId)
        } else if (action == null) {
            Log.e(lTag, "action is null")
            return
        } else {
            Log.e(lTag, "action has unknown value: ${action}")
            return
        }
    }

}
