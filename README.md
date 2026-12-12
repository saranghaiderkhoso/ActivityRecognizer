# ActivityRecognizer

Android app for **Human Activity Recognition** using a phone's 9-axis IMU
(accelerometer + gyroscope + magnetometer) plus ambient temperature, built
around the
[UCI "Human Activity Recognition Using 9-axis Accelerometer" dataset](https://archive.ics.uci.edu/dataset/1277/human+activity+recognition+using+9-axis+accelerometer).

## What it does
- Streams accelerometer, gyroscope, magnetometer and (if available) ambient
  temperature at ~100 Hz (matching the dataset's 100 Hz spec).
- Shows live sensor values and a current-activity estimate on screen.
- Records labeled CSVs (timestamp, 9 axes, temperature, activity) to the app's
  Documents folder — use these to build/extend a training set that mirrors the
  UCI dataset format.
- Ships with a lightweight **heuristic** classifier (still / walking / running /
  lying) as a placeholder; swap in a TensorFlow Lite model for the full 9
  activities (supine lying, standing, sitting, eating, tooth brushing, restroom
  use, walking, stair climbing, running, other).

## Build & run
Open in Android Studio (minSdk 24, compileSdk 33) or build the debug APK with:

```bash
./gradlew assembleDebug
```

## Wiring in a real model (recommended)
1. Train offline (Python) on windowed IMU features → export a `.tflite` model.
2. Put it in `app/src/main/assets/model.tflite`.
3. Add the TFLite dependency in `app/build.gradle`:
   `implementation 'org.tensorflow:tensorflow-lite:2.14.0'`
4. Replace `ActivityRecognizer.classify(window)` with an
   `Interpreter(model)` call that consumes the windowed features.

## CI
`.github/workflows/android.yml` builds a debug APK on every push/PR via GitHub
Actions (fixed license-acceptance step).
