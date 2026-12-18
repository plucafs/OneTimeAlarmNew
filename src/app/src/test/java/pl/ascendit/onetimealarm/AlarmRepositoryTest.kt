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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.ascendit.onetimealarm.data.alarm.Alarm
import pl.ascendit.onetimealarm.data.alarm.AlarmDao
import pl.ascendit.onetimealarm.logic.AlarmRepository
import pl.ascendit.onetimealarm.logic.AlarmScheduler
import java.time.LocalDateTime

class AlarmRepositoryTest {
    @Test
    fun addPersistsBeforeScheduling() {
        val events = mutableListOf<String>()
        val dao = FakeAlarmDao(events)
        val repository = AlarmRepository(dao, FakeAlarmScheduler(events))
        val alarm = Alarm(datetime = LocalDateTime.of(2026, 12, 16, 12, 30))

        repository.add(alarm)

        assertEquals(1L, alarm.id)
        assertEquals(listOf("persist:1", "schedule:1"), events)
    }

    @Test
    fun updateCancelsSameIdentityBeforeSchedulingReplacement() {
        val events = mutableListOf<String>()
        val dao = FakeAlarmDao(events)
        val previous = Alarm(
            id = 1L,
            datetime = LocalDateTime.of(2026, 12, 16, 12, 30),
            name = "Old name"
        )
        dao.rows[previous.id] = previous
        val repository = AlarmRepository(dao, FakeAlarmScheduler(events))

        repository.update(previous.copy(name = "New name"))

        assertEquals(
            listOf("cancel:1", "persist:1", "schedule:1"),
            events
        )
        assertEquals("New name", dao.get(1L)?.name)
    }

    @Test
    fun consumeCancelsAndRemovesAlarmById() {
        val events = mutableListOf<String>()
        val dao = FakeAlarmDao(events)
        val alarm = Alarm(
            id = 2L,
            datetime = LocalDateTime.of(2026, 12, 16, 13, 30),
            name = "Reminder"
        )
        dao.rows[alarm.id] = alarm
        val repository = AlarmRepository(dao, FakeAlarmScheduler(events))

        val consumed = repository.consume(alarm.id, alarm.datetime)

        assertEquals(alarm, consumed)
        assertFalse(dao.rows.containsKey(alarm.id))
        assertEquals(listOf("cancel:2", "delete:2"), events)
    }

    @Test
    fun rescheduleLeavesAlarmsUntouchedWithoutExactAlarmAccess() {
        val events = mutableListOf<String>()
        val dao = FakeAlarmDao(events)
        dao.rows[1L] = Alarm(
            id = 1L,
            datetime = LocalDateTime.of(2026, 12, 16, 13, 30)
        )
        val scheduler = FakeAlarmScheduler(events, canSchedule = false)
        val repository = AlarmRepository(dao, scheduler)

        assertFalse(repository.rescheduleAll())
        assertTrue(events.isEmpty())
    }

    private class FakeAlarmDao(
        private val events: MutableList<String>
    ) : AlarmDao {
        val rows = mutableMapOf<Long, Alarm>()
        private var nextId = 1L

        override fun getAll(): List<Alarm> = rows.values.toList()

        override fun get(id: Long): Alarm? = rows[id]?.copy()

        override fun getByDatetime(datetime: LocalDateTime): Alarm? =
            rows.values.firstOrNull { it.datetime == datetime }?.copy()

        override fun add(alarm: Alarm): Long {
            val id = nextId++
            rows[id] = alarm.copy(id = id)
            events += "persist:$id"
            return id
        }

        override fun update(alarm: Alarm) {
            rows[alarm.id] = alarm.copy()
            events += "persist:${alarm.id}"
        }

        override fun delete(alarm: Alarm) {
            rows.remove(alarm.id)
            events += "delete:${alarm.id}"
        }
    }

    private class FakeAlarmScheduler(
        private val events: MutableList<String>,
        private val canSchedule: Boolean = true
    ) : AlarmScheduler {
        override fun canScheduleExactAlarms(): Boolean = canSchedule

        override fun schedule(alarm: Alarm): Boolean {
            events += "schedule:${alarm.id}"
            return canSchedule
        }

        override fun cancel(alarm: Alarm) {
            events += "cancel:${alarm.id}"
        }

        override fun cancelLegacy(alarm: Alarm) {
            events += "cancel-legacy:${alarm.id}"
        }
    }
}
