package com.example.myapplication

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * PLACEHOLDER on-device activity recognizer.
 *
 * A real deployment for the UCI 9-axis dataset should train a model (e.g. a
 * 1D-CNN / LSTM / Random Forest on windowed IMU features) and run it with
 * TensorFlow Lite. This heuristic gives an immediate, dependency-free result
 * and shows exactly where to plug a model in: replace [classify] with a call
 * to an Interpreter that consumes the windowed features.
 */
object ActivityRecognizer {

    fun classify(window: List<SensorSample>): String {
        if (window.isEmpty()) return "Unknown"

        // --- Time-domain features over the window ---
        val accMag = window.map { sqrt(it.accX * it.accX + it.accY * it.accY + it.accZ * it.accZ) }
        val mean = accMag.average()
        val variance = accMag.map { (it - mean) * (it - mean) }.average()
        val accStd = sqrt(variance.toFloat())

        val gyroRms = sqrt(
            window.map { it.gyroX * it.gyroX + it.gyroY * it.gyroY + it.gyroZ * it.gyroZ }
                .average().toFloat()
        )

        // Gravity estimate via mean of accel; tilt from vertical distinguishes
        // lying (device flat) from standing/sitting (device upright).
        val gx = window.map { it.accX }.average()
        val gy = window.map { it.accY }.average()
        val gz = window.map { it.accZ }.average()
        val gMag = sqrt((gx * gx + gy * gy + gz * gz).toFloat())
        val tilt = if (gMag > 0f) acos((gz / gMag).coerceIn(-1.0, 1.0)) else 0.0

        return when {
            accStd < 0.25f && gyroRms < 0.4f ->
                if (tilt > Math.toRadians(60.0)) "Lying / Supine (still)"
                else "Standing / Sitting (still)"

            gyroRms > 2.0f || accStd > 4.0f -> "Running"
            accStd >= 0.25f -> "Walking"
            else -> "Other movement"
        }
    }
}
