package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityMainBinding
import java.util.ArrayDeque

class MainActivity : AppCompatActivity() {

    // BUG FIX: use view binding instead of fragile findViewById casts.
    private lateinit var binding: ActivityMainBinding
    private lateinit var recorder: SensorRecorder

    // Rolling window of recent samples (~1 s at 100 Hz) used for recognition.
    private val window = ArrayDeque<SensorSample>()
    private val windowSize = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recorder = SensorRecorder(this) { sample ->
            updateUi(sample)
            synchronized(window) {
                window.addLast(sample)
                if (window.size > windowSize) window.removeFirst()
            }
            updateActivity()
        }

        binding.btnRecord.setOnClickListener { toggleRecording() }
        binding.btnClear.setOnClickListener {
            synchronized(window) { window.clear() }
            binding.tvActivity.setText(R.string.activity_unknown)
        }
    }

    override fun onResume() {
        super.onResume()
        // BUG FIX: register the listener so sensor data actually flows.
        recorder.start()
    }

    override fun onPause() {
        super.onPause()
        // BUG FIX: always unregister to avoid battery drain / leaked listener.
        recorder.stop()
        if (recorder.isRecording()) recorder.stopRecording()
    }

    private fun toggleRecording() {
        if (recorder.isRecording()) {
            recorder.stopRecording()
            binding.btnRecord.setText(R.string.start_recording)
            Toast.makeText(this, "Recording saved to app Documents", Toast.LENGTH_SHORT).show()
        } else {
            val label = binding.etLabel.text.toString().ifBlank { "unknown" }
            recorder.startRecording(label)
            binding.btnRecord.setText(R.string.stop_recording)
        }
    }

    private fun updateUi(s: SensorSample) {
        binding.tvAccel.text = "Accel: %.2f, %.2f, %.2f".format(s.accX, s.accY, s.accZ)
        binding.tvGyro.text = "Gyro:  %.2f, %.2f, %.2f".format(s.gyroX, s.gyroY, s.gyroZ)
        binding.tvMag.text = "Mag:   %.2f, %.2f, %.2f".format(s.magX, s.magY, s.magZ)
        if (!s.temperature.isNaN()) {
            binding.tvTemp.text = "Temp:  %.1f C".format(s.temperature)
        }
    }

    private fun updateActivity() {
        val samples = synchronized(window) { window.toList() }
        if (samples.size < windowSize / 2) {
            binding.tvActivity.setText(R.string.activity_unknown)
            return
        }
        // Placeholder heuristic classifier. Replace with a TFLite model for the
        // 9 activities in the UCI dataset (see README).
        val label = ActivityRecognizer.classify(samples)
        binding.tvActivity.text = getString(R.string.current_activity, label)
    }
}
