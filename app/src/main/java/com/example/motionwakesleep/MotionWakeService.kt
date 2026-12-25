package com.example.motionwakesleep

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import android.os.PowerManager
import kotlin.math.abs
import kotlin.math.sqrt

class MotionWakeService : Service(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var linearAccel: Sensor? = null
    private var hitCount = 0
    private var sleepActive = false

    companion object {
        const val ACTION_START_SLEEP = "com.example.motionwakesleep.START_SLEEP"
        const val ACTION_STOP_SLEEP = "com.example.motionwakesleep.STOP_SLEEP"
        private const val CHANNEL_ID = "motion_wake_channel"
        private const val NOTIF_ID = 101
        private const val MOTION_THRESHOLD_MS2 = 1.2f
        private const val REQUIRED_HITS = 3
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(SensorManager::class.java)
        linearAccel = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Motion Sleep Monitor",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification("Monitoring accelerometer"))

        when (intent?.action) {
            ACTION_START_SLEEP -> {
                hitCount = 0
                sleepActive = true
                SleepModeController.setSleepActive(this, true)
                linearAccel?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                }
            }
            ACTION_STOP_SLEEP -> exitSleepAndStop()
        }
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!sleepActive) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val rawMag = sqrt(x * x + y * y + z * z)
        val motion = if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            rawMag
        } else {
            abs(rawMag - SensorManager.GRAVITY_EARTH)
        }

        if (motion >= MOTION_THRESHOLD_MS2) {
            hitCount++
            if (hitCount >= REQUIRED_HITS) {
                exitSleepAndStop()
            }
        } else {
            hitCount = 0
        }
    }

    private fun exitSleepAndStop() {
        sleepActive = false
        sensorManager.unregisterListener(this)
        SleepModeController.setSleepActive(this, false)
        wakeScreenBriefly()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenBriefly() {
        val pm = getSystemService(PowerManager::class.java)
        val wl = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "motionwakesleep:wake"
        )
        wl.acquire(3_000L)
    }

    private fun buildNotification(text: String): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Motion Wake Sleep")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
