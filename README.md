# one sec Android clone

This repository contains both the React interface and a native Android wrapper with a real `AccessibilityService`.

The Android app reads the phone's live catalog of launchable apps, so any installed user app can be selected for protection. The service watches only those selected package names. When one comes to the foreground, it presents an on-device `TYPE_ACCESSIBILITY_OVERLAY` with a breathing pause, a leave/continue choice, and an optional intended session length. No window content is retrieved and no usage data leaves the device.

## Web development

```bash
npm install
npm run dev
```

## Build the Android APK

Set `ANDROID_HOME` to an SDK containing platform and build-tools 35, then run:

```bash
cd android
./gradlew :app:assembleDebug
```

The Gradle build automatically rebuilds the web interface and packages it into the APK. The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

Install it on an authorized device with:

```bash
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

Android requires the user to manually enable **one sec mindful interventions** under Accessibility settings after installation.
