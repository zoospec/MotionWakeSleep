package com.example.motionwakesleep

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val grantBtn = Button(this).apply {
            text = "1. Grant Do Not Disturb / Modes Access"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
        }

        val startSleepBtn = Button(this).apply {
            text = "2. Start Motion Sleep Mode"
            setOnClickListener {
                val nm = getSystemService(NotificationManager::class.java)
                if (!nm.isNotificationPolicyAccessGranted) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    return@setOnClickListener
                }
                SleepModeController.ensureRule(this@MainActivity)
                startForegroundService(
                    Intent(this@MainActivity, MotionWakeService::class.java).apply {
                        action = MotionWakeService.ACTION_START_SLEEP
                    }
                )
            }
        }

        val wakeNowBtn = Button(this).apply {
            text = "3. Exit Sleep Mode Now"
            setOnClickListener {
                startService(
                    Intent(this@MainActivity, MotionWakeService::class.java).apply {
                        action = MotionWakeService.ACTION_STOP_SLEEP
                    }
                )
            }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 96, 48, 48)
                addView(grantBtn)
                addView(startSleepBtn)
                addView(wakeNowBtn)
            }
        )
    }
}
