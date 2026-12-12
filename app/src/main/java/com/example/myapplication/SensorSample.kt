package com.example.myapplication

/**
 * One fused IMU sample (9 axes + temperature + timestamp), matching the
 * structure of the UCI 9-axis accelerometer dataset.
 */
data class SensorSample(
    val timestampMs: Long,
    val accX: Float, val accY: Float, val accZ: Float,
    val gyroX: Float, val gyroY: Float, val gyroZ: Float,
    val magX: Float, val magY: Float, val magZ: Float,
    val temperature: Float
)
