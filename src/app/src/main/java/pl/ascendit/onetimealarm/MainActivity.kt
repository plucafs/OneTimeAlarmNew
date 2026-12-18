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

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import pl.ascendit.onetimealarm.able.Navigable
import pl.ascendit.onetimealarm.fragment.AboutFragment
import pl.ascendit.onetimealarm.fragment.AlarmFragment
import pl.ascendit.onetimealarm.fragment.SettingsFragment
import pl.ascendit.onetimealarm.logic.AlarmLogic

class MainActivity : AppCompatActivity(), Navigable {
    private lateinit var alarmFragment: AlarmFragment
    private lateinit var settingsFragment: SettingsFragment
    private var aboutFragment: AboutFragment? = null
    private var notificationSettingsDialogVisible = false
    private var exactAlarmDialogShown = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) showNotificationSettingsDialog()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (level > 0) {
                    navigate(Navigable.Destination.Alarm)
                } else {
                    finish()
                }
            }
        })

        AlarmLogic.initialize(applicationContext)

        alarmFragment = AlarmFragment()
        alarmFragment.onAdapterCreated = {
            AlarmLogic.updatable = it
        }

        AlarmLogic.loadable = alarmFragment

        settingsFragment = SettingsFragment()
        settingsFragment.register(this)

        navigate(Navigable.Destination.Alarm)
        requestNotificationPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        if (AlarmLogic.canScheduleExactAlarms(applicationContext)) {
            exactAlarmDialogShown = false
            AlarmLogic.restartAllAlarms(applicationContext)
        } else {
            AlarmLogic.hasAlarms(applicationContext) { hasAlarms ->
                if (hasAlarms && !exactAlarmDialogShown && !isFinishing) {
                    showExactAlarmPermissionDialog()
                }
            }
        }
    }

    override fun onDestroy() {
        AlarmLogic.updatable = null
        AlarmLogic.loadable = null
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val preferences = PreferenceManager.getDefaultSharedPreferences(this)
        if (!preferences.getBoolean(NOTIFICATION_PERMISSION_REQUESTED, false)) {
            preferences.edit().putBoolean(NOTIFICATION_PERMISSION_REQUESTED, true).apply()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showNotificationSettingsDialog() {
        if (notificationSettingsDialogVisible || isFinishing) return
        notificationSettingsDialogVisible = true
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.notification_permission_title)
            .setMessage(R.string.notification_permission_message)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
                startActivity(intent)
                notificationSettingsDialogVisible = false
            }
            .setNegativeButton(R.string.dialog_cancel) { dialog, _ ->
                notificationSettingsDialogVisible = false
                dialog.dismiss()
            }
            .setOnCancelListener { notificationSettingsDialogVisible = false }
            .show()
    }

    private fun showExactAlarmPermissionDialog() {
        exactAlarmDialogShown = true
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.exact_alarm_permission_title)
            .setMessage(R.string.exact_alarm_permission_missing)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    // Options
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val inflater = MenuInflater(this)
        inflater.inflate(R.menu.menu, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.settings -> {
                navigate(Navigable.Destination.Settings)
                true
            }
            R.id.about -> {
                navigate(Navigable.Destination.About)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Navigation
    var level = 0

    override fun navigate(to: Navigable.Destination) {
        when (to) {
            Navigable.Destination.About -> {
                if ( aboutFragment == null ) {
                    aboutFragment = AboutFragment()
                }
                goToFragment(aboutFragment!!, AboutFragment::class.java.name)
                level = 1
            }
            Navigable.Destination.Settings -> {
                goToFragment(settingsFragment, SettingsFragment::class.java.name)
                level = 1
            }
            Navigable.Destination.Alarm -> {
                goToFragment(alarmFragment, AlarmFragment::class.java.name)
                level = 0
            }
        }
    }

    fun goToFragment(fragment: Fragment, tag : String) {
        supportFragmentManager.beginTransaction().apply {
            replace(R.id.container, fragment, tag)
        }.commit()
    }

    companion object {
        private const val NOTIFICATION_PERMISSION_REQUESTED =
            "notification_permission_requested"
    }
}
