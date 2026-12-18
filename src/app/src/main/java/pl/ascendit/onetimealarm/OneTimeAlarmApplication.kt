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

package pl.ascendit.onetimealarm

import android.app.Application
import pl.ascendit.onetimealarm.data.alarm.AlarmDatabase
import pl.ascendit.onetimealarm.logic.AlarmLogic
import pl.ascendit.onetimealarm.logic.SettingsLogic
import pl.ascendit.onetimealarm.logic.SoundLogic
import pl.ascendit.onetimealarm.receiver.NotificationReceiver

class OneTimeAlarmApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmDatabase.open(this)
        AlarmLogic.initialize(this)
        SettingsLogic.load(this)
        SoundLogic.init(this)
        NotificationReceiver.createNotificationChannel(this)
    }
}
