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

import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.data.alarm.AlarmDao
import java.time.LocalDateTime

/**
 * Serial database/scheduler operations. Callers are responsible for dispatching these
 * operations off the main thread.
 */
internal class AlarmRepository(
    private val alarms: AlarmDao,
    private val scheduler: AlarmScheduler
) {
    fun add(alarm: Alarm) {
        alarm.id = alarms.add(alarm)
        scheduler.schedule(alarm)
    }

    fun update(alarm: Alarm) {
        val previous = alarms.get(alarm.id) ?: return

        // A PendingIntent has the same identity when only the alarm's text/time changes.
        // Cancel first so this cannot cancel the replacement after it has been scheduled.
        scheduler.cancel(previous)
        alarms.update(alarm)
        scheduler.schedule(alarm)
    }

    fun delete(alarm: Alarm) {
        val stored = alarms.get(alarm.id) ?: alarm
        scheduler.cancel(stored)
        alarms.delete(stored)
    }

    fun consume(alarmId: Long?, datetime: LocalDateTime?): Alarm? {
        val alarm = when {
            alarmId != null -> alarms.get(alarmId)
            datetime != null -> alarms.getByDatetime(datetime)
            else -> null
        } ?: return null

        scheduler.cancel(alarm)
        alarms.delete(alarm)
        return alarm
    }

    fun rescheduleAll(): Boolean {
        if (!scheduler.canScheduleExactAlarms()) return false

        var allScheduled = true
        for (alarm in alarms.getAll()) {
            scheduler.cancelLegacy(alarm)
            if (!scheduler.schedule(alarm)) allScheduled = false
        }
        return allScheduled
    }

    fun hasAlarms(): Boolean = alarms.getAll().isNotEmpty()
}

internal interface AlarmScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun schedule(alarm: Alarm): Boolean
    fun cancel(alarm: Alarm)
    fun cancelLegacy(alarm: Alarm)
}
