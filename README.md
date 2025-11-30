# TopDown ScreenOff - Android

An Android application that uses the gravity sensor to automatically turn off the screen when the device is in reverse portrait position, such as when placed in a pocket with the screen facing inward.

## Features

- **Gravity Sensor Monitoring**: Continuously monitors device orientation using the gravity/accelerometer sensor
- **Automatic Screen Off**: Locks the screen when device is detected in reverse portrait position (upside down with screen facing away)
- **Foreground Service**: Runs as a persistent foreground service for reliable operation
- **Device Admin**: Uses Android Device Admin API to lock the screen

## How It Works

The app uses the gravity sensor to detect when the device is:
1. Tilted backward (pitch > 150° or between -120° and -60°)
2. Screen facing down/away (Z-axis < -0.7)

This typically occurs when you put your phone in your pocket with the screen against your body, helping prevent accidental screen touches.

## Requirements

- **Android SDK**: Minimum SDK 24 (Android 7.0), Target SDK 34
- **Permissions Required**:
  - `WAKE_LOCK`: To manage screen state
  - `FOREGROUND_SERVICE`: For persistent monitoring
  - `POST_NOTIFICATIONS`: For foreground service notification (Android 13+)
  - `SYSTEM_ALERT_WINDOW`: For overlay permission (Android 10+)
- **Device Admin**: Must be enabled for screen lock functionality
- **Gravity Sensor**: Device must have gravity sensor or accelerometer

## Installation & Setup

### Building the APK

1. **Prerequisites**:
   ```bash
   # Ensure you have Android SDK and Gradle installed
   # Set ANDROID_HOME environment variable
   ```

2. **Build the project**:
   ```bash
   ./gradlew build
   # Or for release build:
   ./gradlew assembleRelease
   ```

3. **Install on device**:
   ```bash
   # Via ADB
   adb install app/build/outputs/apk/debug/app-debug.apk

   # Or via Gradle
   ./gradlew installDebug
   ```

### First Time Setup on Device

1. **Launch the app** - "TopDown ScreenOff"

2. **Enable Device Admin**:
   - Tap "Enable Device Admin" button
   - You'll be taken to device admin settings
   - Tap "Activate" to grant admin permissions
   - This is required for the app to lock the screen

3. **Grant Overlay Permission** (Android 10+):
   - When you tap "Start Service", you may be prompted
   - Enable "Display over other apps" permission
   - Return to the app

4. **Start the Service**:
   - Tap "Start Service" button
   - You should see a notification indicating the service is running

## Usage

Once the service is running:

1. The app will continuously monitor your device orientation
2. When you place the device in reverse portrait position (like putting it in your pocket screen-first), the screen will automatically lock
3. There's a 2-second cooldown between automatic lock events to prevent rapid toggling
4. The service runs in the foreground and shows a notification
5. To stop the service, force stop the app or disable device admin

## Testing

To test the functionality:

1. Ensure the service is running (check notification)
2. Hold your device normally (portrait orientation)
3. Slowly rotate the device so it's upside down with the screen facing away from you
4. The screen should lock automatically
5. Check logcat for debug messages:
   ```bash
   adb logcat | grep GravitySensorService
   ```

## Uninstallation

Before uninstalling:

1. Open Settings → Security → Device admin apps
2. Find "Screen Off Admin" and deactivate it
3. Then uninstall the app normally

Or use ADB:
```bash
adb shell dpm remove-active-admin com.topdown.screenoff/.ScreenOffAdminReceiver
adb uninstall com.topdown.screenoff
```

## Project Structure

```
TopDownScreenOff-Android/
├── app/
│   ├── build.gradle.kts              # App-level build configuration
│   └── src/main/
│       ├── AndroidManifest.xml       # App manifest with permissions
│       ├── java/com/topdown/screenoff/
│       │   ├── MainActivity.kt       # Main activity for setup
│       │   ├── GravitySensorService.kt    # Foreground service for sensor monitoring
│       │   └── ScreenOffAdminReceiver.kt  # Device admin receiver
│       └── res/
│           ├── layout/
│           │   └── activity_main.xml      # Main activity layout
│           ├── values/
│           │   └── strings.xml            # String resources
│           └── xml/
│               └── device_admin.xml       # Device admin policy
├── build.gradle.kts                  # Project-level build configuration
├── settings.gradle.kts               # Gradle settings
└── gradle.properties                 # Gradle properties
```

## Technical Details

### Orientation Detection Algorithm

The app uses the following criteria to detect reverse portrait:
- **Gravity Vector Analysis**: Normalizes x, y, z values from gravity sensor
- **Pitch Calculation**: `atan2(y, z) * 180/π`
- **Z-axis Check**: Ensures screen is facing down (z < -0.7)
- **Threshold**: Pitch > 150° or between -120° and -60°

### Screen Lock Mechanism

- Uses `DevicePolicyManager.lockNow()` API
- Requires device admin privileges
- Cooldown period of 2 seconds between locks
- Only locks when screen is currently on (`PowerManager.isInteractive`)

## Troubleshooting

**Service not starting:**
- Ensure device admin is enabled
- Check if overlay permission is granted (Android 10+)
- Verify sensor availability in logcat

**Screen not locking:**
- Confirm device admin is active
- Check logcat for sensor readings
- Verify the device has gravity sensor or accelerometer
- Try different orientations to trigger detection

**Battery drain concerns:**
- Service uses `SENSOR_DELAY_NORMAL` for reasonable battery usage
- Consider stopping service when not needed
- Monitor battery usage in device settings

## Development

Built with:
- **Language**: Kotlin
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34 (Android 14)
- **Build System**: Gradle with Kotlin DSL

## License

This project is provided as-is for educational and personal use.

## Contributing

Feel free to submit issues and enhancement requests!
