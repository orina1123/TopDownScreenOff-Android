package com.topdown.screenoff

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class ScreenOffAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.d(TAG, "Device admin enabled")
        Toast.makeText(context, "Screen Off device admin enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.d(TAG, "Device admin disabled")
        Toast.makeText(context, "Screen Off device admin disabled", Toast.LENGTH_SHORT).show()

        // Stop the service when admin is disabled
        val serviceIntent = Intent(context, GravitySensorService::class.java)
        context.stopService(serviceIntent)
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        Log.d(TAG, "Device admin disable requested")
        return "Disabling this will prevent the app from turning off the screen automatically"
    }

    companion object {
        private const val TAG = "ScreenOffAdminReceiver"
    }
}
