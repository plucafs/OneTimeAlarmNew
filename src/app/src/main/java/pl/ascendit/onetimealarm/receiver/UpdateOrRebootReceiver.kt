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

/** Restores alarms after a reboot, package update, or exact-alarm permission grant. */
class UpdateOrRebootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Received ${intent.action}")
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        AlarmLogic.initialize(appContext)
        AlarmLogic.restartAllAlarms(appContext) { scheduled ->
            if (!scheduled) {
                Log.w(TAG, "Alarms were not restored; exact-alarm access is unavailable")
            }
            pendingResult.finish()
        }
    }

    companion object {
        private const val TAG = "UpdateOrRebootReceiver"
    }
}
