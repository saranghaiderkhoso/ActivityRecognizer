package com.example.myapplication

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Environment
import java.io.BufferedWriter
import java.io.File

/**
 * Reads the 9-axis IMU (accelerometer + gyroscope + magnetometer) plus ambient
 * temperature at ~100 Hz, mirrors the UCI "Human Activity Recognition Using
 * 9-axis Accelerometer" layout, and optionally writes a CSV (timestamp + 9 axes
 * + temperature + activity label) for building/extending a training set.
 */
class SensorRecorder(
    private val context: Context,
    private val onSample: (SensorSample) -> Unit
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val thermometer = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)

    // Latest non-accelerometer values (updates asynchronously, fused per accel event).
    private var gyro = FloatArray(3)
    private var mag = FloatArray(3)
    private var temp = 0f
    private var hasTemp = false

    // ~100 Hz sampling period in microseconds.
    private val rateUs = 10_000

    private var writer: BufferedWriter? = null
    private var recordingLabel = "unknown"

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    val t = if (event.timestamp != 0L) event.timestamp / 1_000_000
                    else System.currentTimeMillis()
                    val sample = SensorSample(
                        t,
                        event.values[0], event.values[1], event.values[2],
                        gyro[0], gyro[1], gyro[2],
                        mag[0], mag[1], mag[2],
                        if (hasTemp) temp else Float.NaN
                    )
                    onSample(sample)
                    writer?.appendLine(formatCsv(sample, recordingLabel))
                }
                Sensor.TYPE_GYROSCOPE -> gyro = event.values.clone()
                Sensor.TYPE_MAGNETIC_FIELD -> mag = event.values.clone()
                Sensor.TYPE_AMBIENT_TEMPERATURE -> {
                    temp = event.values[0]
                    hasTemp = true
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        accelerometer?.let { sensorManager.registerListener(listener, it, rateUs) }
        gyroscope?.let { sensorManager.registerListener(listener, it, rateUs) }
        magnetometer?.let { sensorManager.registerListener(listener, it, rateUs) }
        thermometer?.let { sensorManager.registerListener(listener, it, rateUs) }
    }

    fun stop() = sensorManager.unregisterListener(listener)

    fun isRecording() = writer != null

    fun startRecording(label: String) {
        if (writer != null) return
        recordingLabel = label
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: context.filesDir
        val file = File(dir, "har_${System.currentTimeMillis()}.csv")
        writer = file.bufferedWriter()
        writer?.appendLine(
            "timestamp_ms,acc_x,acc_y,acc_z,gyro_x,gyro_y,gyro_z," +
                "mag_x,mag_y,mag_z,temperature,activity"
        )
    }

    fun stopRecording() {
        writer?.close()
        writer = null
    }

    private fun formatCsv(s: SensorSample, label: String): String =
        "${s.timestampMs},${s.accX},${s.accY},${s.accZ}," +
            "${s.gyroX},${s.gyroY},${s.gyroZ}," +
            "${s.magX},${s.magY},${s.magZ}," +
            "${if (s.temperature.isNaN()) "" else s.temperature},$label"
}
