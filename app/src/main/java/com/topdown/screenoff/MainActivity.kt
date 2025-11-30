package com.topdown.screenoff

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var componentName: ComponentName
    private lateinit var statusText: TextView
    private lateinit var activateButton: Button
    private lateinit var startServiceButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        devicePolicyManager = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        componentName = ComponentName(this, ScreenOffAdminReceiver::class.java)

        statusText = findViewById(R.id.statusText)
        activateButton = findViewById(R.id.activateButton)
        startServiceButton = findViewById(R.id.startServiceButton)

        updateStatus()

        activateButton.setOnClickListener {
            if (!devicePolicyManager.isAdminActive(componentName)) {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName)
                intent.putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Enable device admin to allow screen off functionality"
                )
                startActivityForResult(intent, REQUEST_CODE_ENABLE_ADMIN)
            } else {
                Toast.makeText(this, "Device admin already enabled", Toast.LENGTH_SHORT).show()
            }
        }

        startServiceButton.setOnClickListener {
            if (devicePolicyManager.isAdminActive(componentName)) {
                // Check for overlay permission (needed for Android 10+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (!Settings.canDrawOverlays(this)) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:$packageName")
                        )
                        startActivityForResult(intent, REQUEST_CODE_OVERLAY_PERMISSION)
                        return@setOnClickListener
                    }
                }

                val serviceIntent = Intent(this, GravitySensorService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Toast.makeText(this, "Gravity sensor service started", Toast.LENGTH_SHORT).show()
                updateStatus()
            } else {
                Toast.makeText(
                    this,
                    "Please enable device admin first",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_CODE_ENABLE_ADMIN -> {
                if (resultCode == RESULT_OK) {
                    Toast.makeText(this, "Device admin enabled", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        this,
                        "Device admin activation failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                updateStatus()
            }
            REQUEST_CODE_OVERLAY_PERMISSION -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (Settings.canDrawOverlays(this)) {
                        Toast.makeText(this, "Overlay permission granted", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            this,
                            "Overlay permission denied",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun updateStatus() {
        val isAdminActive = devicePolicyManager.isAdminActive(componentName)
        val isServiceRunning = GravitySensorService.isRunning

        val status = buildString {
            append("Device Admin: ${if (isAdminActive) "Enabled ✓" else "Disabled ✗"}\n")
            append("Service: ${if (isServiceRunning) "Running ✓" else "Stopped ✗"}\n")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                append("Overlay Permission: ${if (Settings.canDrawOverlays(this@MainActivity)) "Granted ✓" else "Not granted ✗"}")
            }
        }

        statusText.text = status
        activateButton.isEnabled = !isAdminActive
        startServiceButton.isEnabled = isAdminActive
    }

    companion object {
        private const val REQUEST_CODE_ENABLE_ADMIN = 1
        private const val REQUEST_CODE_OVERLAY_PERMISSION = 2
    }
}
