package com.topdown.screenoff

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class GravitySensorService : Service(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var gravitySensor: Sensor? = null
    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var componentName: ComponentName
    private lateinit var powerManager: PowerManager

    private var isInReverseLandscape = false
    private var lastScreenOffTime = 0L
    private val screenOffCooldown = 2000L // 2 seconds cooldown

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        componentName = ComponentName(this, ScreenOffAdminReceiver::class.java)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        gravitySensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
            Log.d(TAG, "Gravity sensor registered")
        } ?: run {
            Log.e(TAG, "Gravity sensor not available")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Calculate the orientation
        val norm = sqrt(x * x + y * y + z * z)
        val normalizedX = x / norm
        val normalizedY = y / norm
        val normalizedZ = z / norm

        // Calculate pitch (rotation around X axis)
        // Pitch is positive when top of device points down
        val pitch = atan2(normalizedY, normalizedZ) * (180.0 / Math.PI)

        // Calculate roll (rotation around Y axis)
        val roll = atan2(-normalizedX, sqrt(normalizedY * normalizedY + normalizedZ * normalizedZ)) * (180.0 / Math.PI)

        // Reverse portrait: device upside down (screen facing away from user)
        // This typically happens when device is in a pocket with screen against body
        // Conditions:
        // 1. Pitch is around -90 to -180 or 90 to 180 (device tilted back)
        // 2. Roll is around -180 to -150 or 150 to 180 (device upside down)
        // 3. Z is negative (screen facing down/away)

        val isReversePortrait = (abs(pitch) > 150 || (pitch < -60 && pitch > -120)) &&
                                normalizedZ < -0.7

        Log.d(TAG, "Sensor: x=$normalizedX, y=$normalizedY, z=$normalizedZ, pitch=$pitch, roll=$roll, reverse=$isReversePortrait")

        if (isReversePortrait && !isInReverseLandscape) {
            isInReverseLandscape = true
            val currentTime = System.currentTimeMillis()

            // Check if screen is on and cooldown period has passed
            if (powerManager.isInteractive &&
                (currentTime - lastScreenOffTime) > screenOffCooldown) {

                Log.d(TAG, "Device in reverse portrait - turning off screen")
                turnOffScreen()
                lastScreenOffTime = currentTime
            }
        } else if (!isReversePortrait && isInReverseLandscape) {
            isInReverseLandscape = false
            Log.d(TAG, "Device no longer in reverse portrait")
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for this implementation
    }

    private fun turnOffScreen() {
        try {
            if (devicePolicyManager.isAdminActive(componentName)) {
                devicePolicyManager.lockNow()
                Log.d(TAG, "Screen locked successfully")
            } else {
                Log.e(TAG, "Device admin not active, cannot lock screen")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error locking screen: ${e.message}", e)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gravity Sensor Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors device orientation for screen off"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("Screen Off Active")
            .setContentText("Monitoring device orientation")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentIntent(pendingIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        sensorManager.unregisterListener(this)
        Log.d(TAG, "Service destroyed, sensor unregistered")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "GravitySensorService"
        private const val CHANNEL_ID = "gravity_sensor_channel"
        private const val NOTIFICATION_ID = 1

        @Volatile
        var isRunning = false
            private set
    }
}
