package com.example.myapplication

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.TuningRepository
import com.example.myapplication.ui.tuner.TunerViewModel
import com.example.myapplication.ui.tuner.TunerViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.ln
import android.graphics.Color
import android.content.res.ColorStateList
import androidx.appcompat.app.AppCompatDelegate
import android.content.res.Configuration

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: TunerViewModel

    private lateinit var textTuning: TextView
    private lateinit var textNote: TextView
    private lateinit var textFreq: TextView
    private lateinit var buttonStart: Button

    private var isRecording = false
    private var audioRecord: AudioRecord? = null
    private val sampleRate = 44100

    private var lastFreq = 0.0

    private var autoMode: Boolean = true
    private var selectedString: NoteInfo? = null

    companion object {
        private const val REQUEST_TUNING = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        textTuning = findViewById(R.id.textViewTuning)
        textNote = findViewById(R.id.textViewNote)
        textFreq = findViewById(R.id.textViewFreq)
        buttonStart = findViewById(R.id.buttonStart)

        val buttonChoose = findViewById<MaterialButton>(R.id.buttonChooseTuning)
        buttonChoose.setOnClickListener {
            val i = Intent(this, com.example.myapplication.ui.tuner.TuningListActivity::class.java)
            startActivityForResult(i, REQUEST_TUNING)
        }

        val switchAuto = findViewById<SwitchMaterial>(R.id.switchAuto)
        val switchTheme = findViewById<SwitchMaterial>(R.id.switchTheme)

        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isNight = currentNightMode == Configuration.UI_MODE_NIGHT_YES

        switchTheme.isChecked = isNight
        switchTheme.text = "Dark theme"

        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked)
                    AppCompatDelegate.MODE_NIGHT_YES
                else
                    AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        switchAuto.isChecked = true
        autoMode = true
        switchAuto.setOnCheckedChangeListener { _, isChecked ->
            autoMode = isChecked
        }

        setupStringButtons()
        val repo = TuningRepository(applicationContext)
        val factory = TunerViewModelFactory(repo)
        viewModel = ViewModelProvider(this, factory).get(TunerViewModel::class.java)

        viewModel.currentTuning.observe(this) { tuning ->
            textTuning.text =
                "${getString(R.string.tuning_prefix)} ${tuning.instrument} – ${tuning.name}"
        }

        buttonStart.text = getString(R.string.btn_start_listening)

        buttonStart.setOnClickListener {
            if (isRecording) stopRecording() else checkPermissionAndStart()
        }


    }


    private fun setupStringButtons() {
        val btnE2 = findViewById<MaterialButton>(R.id.buttonE2)
        val btnA2 = findViewById<MaterialButton>(R.id.buttonA2)
        val btnD3 = findViewById<MaterialButton>(R.id.buttonD3)
        val btnG3 = findViewById<MaterialButton>(R.id.buttonG3)
        val btnB3 = findViewById<MaterialButton>(R.id.buttonB3)
        val btnE4 = findViewById<MaterialButton>(R.id.buttonE4)
        val activeText = findViewById<TextView>(R.id.textViewNote)

        val allButtons = listOf(btnE2, btnA2, btnD3, btnG3, btnB3, btnE4)

        allButtons.forEach { it.isCheckable = true }

        fun select(index: Int) {
            selectedString = tuningStrings[index]

            activeText.text = tuningStrings[index].name.substringBefore(" ")

            allButtons.forEachIndexed { i, b ->
                val selected = (i == index)
                b.isChecked = selected
                b.setBackgroundColor(
                    if (selected) 0xFF7C4DFF.toInt() else Color.TRANSPARENT
                )
                b.setStrokeColor(
                    if (selected)
                        ColorStateList.valueOf(0xFF7C4DFF.toInt())
                    else
                        ColorStateList.valueOf(0xFFFFFFFF.toInt())
                )
                b.setTextColor(
                    if (selected) Color.WHITE else Color.WHITE
                )
            }
        }

        btnE2.setOnClickListener { select(0) }
        btnA2.setOnClickListener { select(1) }
        btnD3.setOnClickListener { select(2) }
        btnG3.setOnClickListener { select(3) }
        btnB3.setOnClickListener { select(4) }
        btnE4.setOnClickListener { select(5) }

        select(0)
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_TUNING && resultCode == RESULT_OK && data != null) {
            @Suppress("DEPRECATION")
            val tuning = data.getSerializableExtra("selected_tuning") as? com.example.myapplication.model.Tuning
            if (tuning != null) {
                viewModel.selectTuning(tuning)
            }
        }
    }


    private fun checkPermissionAndStart() {
        val permission = Manifest.permission.RECORD_AUDIO
        if (ContextCompat.checkSelfPermission(this, permission)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(permission), 1)
        } else {
            startRecording()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val bufferSize = maxOf(minBuffer, 4096)

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        audioRecord?.startRecording()
        isRecording = true
        buttonStart.text = getString(R.string.btn_stop)

        lastFreq = 0.0

        thread {
            val buffer = ShortArray(bufferSize)

            while (isRecording) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {

                    var maxAmp = 0
                    for (i in 0 until read) {
                        val a = abs(buffer[i].toInt())
                        if (a > maxAmp) maxAmp = a
                    }

                    if (maxAmp < 250) {
                        runOnUiThread {
                            textFreq.text = getString(R.string.freq_placeholder)
                            findViewById<TextView>(R.id.textViewDelta).text =
                                getString(R.string.hint_play_string)
                        }
                        continue
                    }

                    val rawFreq = detectPitchYin(buffer, read, sampleRate)

                    if (rawFreq in 50.0..500.0) {

                        val alpha = 0.3
                        lastFreq = if (lastFreq == 0.0) rawFreq
                        else alpha * rawFreq + (1 - alpha) * lastFreq

                        val target = if (autoMode) {
                            getClosestStringInfo(lastFreq)
                        } else {
                            selectedString ?: getClosestStringInfo(lastFreq)
                        }

                        val cents = calcCentsDiff(lastFreq, target.freq)
                        val absCents = abs(cents)

                        runOnUiThread {
                            textFreq.text =
                                getString(R.string.freq_with_value, lastFreq)
                            textNote.text =
                                getString(R.string.note_prefix, target.name)

                            val deltaView = findViewById<TextView>(R.id.textViewDelta)

                            when {
                                absCents < 5 -> {
                                    deltaView.text = getString(R.string.hint_in_tune)
                                    deltaView.setTextColor(0xFF4CAF50.toInt())
                                }
                                cents < 0 -> {
                                    deltaView.text =
                                        getString(R.string.hint_tune_down, absCents)
                                    deltaView.setTextColor(0xFFF44336.toInt())
                                }
                                else -> {
                                    deltaView.text =
                                        getString(R.string.hint_tune_up, absCents)
                                    deltaView.setTextColor(0xFFF44336.toInt())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun stopRecording() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        buttonStart.text = getString(R.string.btn_start_listening)
    }

    private fun detectPitchYin(
        samples: ShortArray,
        length: Int,
        sampleRate: Int
    ): Double {
        if (length <= 0) return 0.0

        val x = FloatArray(length)
        for (i in 0 until length) {
            x[i] = samples[i] / 32768f
        }

        val maxTau = length / 2
        if (maxTau <= 2) return 0.0

        val diff = DoubleArray(maxTau)
        val cmnd = DoubleArray(maxTau)

        for (tau in 1 until maxTau) {
            var sum = 0.0
            var i = 0
            while (i + tau < length) {
                val d = (x[i] - x[i + tau]).toDouble()
                sum += d * d
                i++
            }
            diff[tau] = sum
        }

        cmnd[0] = 1.0
        var runningSum = 0.0
        for (tau in 1 until maxTau) {
            runningSum += diff[tau]
            cmnd[tau] = diff[tau] * tau / runningSum
        }

        val threshold = 0.1
        var tauEstimate = -1
        for (tau in 2 until maxTau - 1) {
            if (cmnd[tau] < threshold && cmnd[tau] < cmnd[tau - 1] && cmnd[tau] <= cmnd[tau + 1]) {
                tauEstimate = tau
                break
            }
        }

        if (tauEstimate == -1) {
            var minVal = Double.MAX_VALUE
            var minIdx = -1
            for (tau in 2 until maxTau) {
                if (cmnd[tau] < minVal) {
                    minVal = cmnd[tau]
                    minIdx = tau
                }
            }
            tauEstimate = minIdx
        }

        if (tauEstimate <= 0) return 0.0

        return sampleRate.toDouble() / tauEstimate.toDouble()
    }

    data class NoteInfo(val name: String, val freq: Double)

    private val tuningStrings = listOf(
        NoteInfo("E2 (82.4 Hz)", 82.41),
        NoteInfo("A2 (110 Hz)", 110.0),
        NoteInfo("D3 (146.8 Hz)", 146.83),
        NoteInfo("G3 (196 Hz)", 196.0),
        NoteInfo("B3 (246.9 Hz)", 246.94),
        NoteInfo("E4 (329.6 Hz)", 329.63)
    )

    private fun getClosestStringInfo(freq: Double): NoteInfo {
        var best = tuningStrings[0]
        var bestDiff = abs(freq - best.freq)

        for (s in tuningStrings.drop(1)) {
            val diff = abs(freq - s.freq)
            if (diff < bestDiff) {
                bestDiff = diff
                best = s
            }
        }
        return best
    }

    private fun calcCentsDiff(freq: Double, target: Double): Double {
        if (freq <= 0.0 || target <= 0.0) return 0.0
        val ratio = freq / target
        return 1200.0 * ln(ratio) / ln(2.0)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isRecording) stopRecording()
    }
}
