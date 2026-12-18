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

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import pl.ascendit.onetimealarm.databinding.ActivityStopAlarmBinding
import pl.ascendit.onetimealarm.logic.AlarmLogic


class StopAlarmActivity : AppCompatActivity() {
    private val lTag = "StopAlarmActivity"
    private lateinit var binding: ActivityStopAlarmBinding
    private var notificationId: Int? = null
    private var isStoppingAlarm = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d(lTag, "onCreate")

        supportActionBar?.hide()

        val datetimeStr = intent.getStringExtra("ALARM_DATETIME")
        if (datetimeStr == null) {
            Log.e(lTag, "ALARM_DATETIME is null")
            finish()
            return
        }
        val alarmId = intent.getLongExtra("ALARM_ID", 0L)
        notificationId = if (alarmId > 0L) {
            AlarmLogic.getNotificationId(alarmId)
        } else {
            // Notifications created by older releases used the datetime string as their ID.
            AlarmLogic.getNotificationId(datetimeStr)
        }

        val alarmTime24 = intent.getStringExtra("ALARM_TIME24")
        if (alarmTime24 == null) {
            Log.e(lTag, "ALARM_TIME24 is null")
        }

        val alarmName = intent.getStringExtra("ALARM_NAME")
        if (alarmName == null) {
            Log.e(lTag, "ALARM_NAME is null")
        }

        binding = ActivityStopAlarmBinding.inflate(layoutInflater)
        binding.tvTime.text = alarmTime24.orEmpty()
        binding.tvName.text = alarmName.orEmpty()
        binding.sbStopAlarm.setOnSeekBarChangeListener(object :
            android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(
                seekBar: android.widget.SeekBar,
                progress: Int,
                fromUser: Boolean
            ) {
                if (fromUser && progress == seekBar.max) {
                    stopAlarm()
                }
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar) = Unit

            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar) {
                if (!isStoppingAlarm) seekBar.progress = 0
            }
        })

        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, binding.root).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun stopAlarm() {
        if (isStoppingAlarm) return
        isStoppingAlarm = true
        notificationId?.let { AlarmLogic.alarmOff(this, it) }
        finish()
    }
}
