# DLMS Pro Rack 4800

An Android app prototype with a Compose rack-style interface for stereo DSP controls, meters, and a real-time audio visualizer.

## Build

Open this project in Android Studio (JDK 17) and sync Gradle, or build with Gradle installed:

```bash
gradle :app:assembleDebug
```

Install the resulting `app/build/outputs/apk/debug/app-debug.apk` on an Android device running Android 9 (API 28) or later. Grant microphone permission when prompted to enable audio capture and the visualizer.

## Audio behavior and platform limitations

The app uses Android's `DynamicsProcessing` and `Visualizer` audio effects with audio session 0. Android does not guarantee that third-party apps can process the global output mix; availability and behavior vary by device, OS version, and vendor. Treat the global-mix path as best-effort, and verify on the target device. This is not a replacement for a system/OEM audio effects service or external DSP hardware.
