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

import android.content.Context
import android.content.Context.VIBRATOR_SERVICE
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Vibrator
import android.util.Log

object SoundLogic {
    private const val TAG = "SoundLogic"
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun init(context: Context) {
        val appContext = context.applicationContext
        val uri = RingtoneManager.getActualDefaultRingtoneUri(
            appContext,
            RingtoneManager.TYPE_ALARM
        ) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        ringtone = uri?.let { RingtoneManager.getRingtone(appContext, it) }?.apply {
            audioAttributes = this@SoundLogic.audioAttributes
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                isLooping = true
            }
        }
        vibrator = appContext.getSystemService(VIBRATOR_SERVICE) as? Vibrator
    }

    fun play() {
        if (SettingsLogic.soundOn) {
            val player = ringtone
            if (player == null) {
                Log.e(TAG, "Alarm ringtone is unavailable")
            } else if (!player.isPlaying) {
                player.play()
            }
        }
        if (SettingsLogic.vibrateOn) {
            vibrator?.vibrate(longArrayOf(0, 500, 500), 0, audioAttributes)
        }
    }

    fun stop() {
        ringtone?.stop()
        vibrator?.cancel()
    }
}
