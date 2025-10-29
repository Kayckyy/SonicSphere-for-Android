package com.example.audio3d

import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.audio3d.processor.Simple3DProcessor
import com.example.audio3d.processor.Simple3DParams
import kotlin.math.sin
import kotlin.math.PI

class AudioTestActivity : AppCompatActivity() {

    private lateinit var btnTestSine: Button
    private lateinit var btnTestNoise: Button
    private lateinit var btnTestSweep: Button
    private lateinit var seekBass: SeekBar
    private lateinit var seekSpread: SeekBar
    private lateinit var seekMix: SeekBar
    private lateinit var txtStatus: TextView
    private lateinit var txtBassValue: TextView
    private lateinit var txtSpreadValue: TextView
    private lateinit var txtMixValue: TextView

    private lateinit var processor: Simple3DProcessor
    private var audioTrack: AudioTrack? = null
    private val sampleRate = 44100
    private var params = Simple3DParams() // MUDEI PARA var

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_test)

        processor = Simple3DProcessor(sampleRate)
        initViews()
        setupListeners()
    }

    private fun initViews() {
        btnTestSine = findViewById(R.id.btnTestSine)
        btnTestNoise = findViewById(R.id.btnTestNoise)
        btnTestSweep = findViewById(R.id.btnTestSweep)
        seekBass = findViewById(R.id.seekBass)
        seekSpread = findViewById(R.id.seekSpread)
        seekMix = findViewById(R.id.seekMix)
        txtStatus = findViewById(R.id.txtStatus)
        txtBassValue = findViewById(R.id.txtBassValue)
        txtSpreadValue = findViewById(R.id.txtSpreadValue)
        txtMixValue = findViewById(R.id.txtMixValue)

        // Configurar valores iniciais
        seekBass.progress = 50
        seekSpread.progress = 50
        seekMix.progress = 50
        updateParamDisplays()
    }

    private fun setupListeners() {
        btnTestSine.setOnClickListener { testSineWave() }
        btnTestNoise.setOnClickListener { testWhiteNoise() }
        btnTestSweep.setOnClickListener { testFrequencySweep() }

        seekBass.setOnSeekBarChangeListener(createSeekBarListener { progress ->
            // CORREÇÃO: Use copy() para criar nova instância
            params = params.copy(bassBoost = 0.5f + (progress / 100.0f) * 2.5f)
            txtBassValue.text = "%.1fx".format(params.bassBoost)
        })

        seekSpread.setOnSeekBarChangeListener(createSeekBarListener { progress ->
            // CORREÇÃO: Use copy() para criar nova instância
            params = params.copy(spread = 0.5f + (progress / 100.0f) * 2.5f)
            txtSpreadValue.text = "%.1fx".format(params.spread)
        })

        seekMix.setOnSeekBarChangeListener(createSeekBarListener { progress ->
            // CORREÇÃO: Use copy() para criar nova instância
            params = params.copy(mix = progress / 100.0f)
            txtMixValue.text = "${progress}%"
        })
    }

    private fun createSeekBarListener(onProgressChanged: (Int) -> Unit): SeekBar.OnSeekBarChangeListener {
        return object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                onProgressChanged(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
    }

    private fun updateParamDisplays() {
        txtBassValue.text = "%.1fx".format(params.bassBoost)
        txtSpreadValue.text = "%.1fx".format(params.spread)
        txtMixValue.text = "${(params.mix * 100).toInt()}%"
    }

    private fun testSineWave() {
        stopAudio()
        txtStatus.text = "Testando: Sine 440Hz"

        val sineWave = generateSineWave(440f, 2000) // 2 segundos
        val processed = processor.processBlock(sineWave, params)
        playAudio(processed)

        txtStatus.text = "Reproduzindo: Sine 440Hz (Processado)"
    }

    private fun testWhiteNoise() {
        stopAudio()
        txtStatus.text = "Testando: Ruído Branco"

        val noise = generateWhiteNoise(1500) // 1.5 segundos
        val processed = processor.processBlock(noise, params)
        playAudio(processed)

        txtStatus.text = "Reproduzindo: Ruído Branco (Processado)"
    }

    private fun testFrequencySweep() {
        stopAudio()
        txtStatus.text = "Testando: Sweep 100Hz-5kHz"

        val sweep = generateSweep(100f, 5000f, 3000) // 3 segundos
        val processed = processor.processBlock(sweep, params)
        playAudio(processed)

        txtStatus.text = "Reproduzindo: Sweep 100Hz-5kHz (Processado)"
    }

    private fun playAudio(audioData: FloatArray) {
        stopAudio() // Para qualquer áudio anterior

        try {
            // Converter float[] para short[]
            val shortData = FloatArray(audioData.size)
            for (i in audioData.indices) {
                shortData[i] = (audioData[i] * 32767).coerceIn(-32768f, 32767f)
            }

            val buffer = ByteArray(shortData.size * 2)
            for (i in shortData.indices) {
                val sample = shortData[i].toInt()
                buffer[i * 2] = (sample and 0xFF).toByte()
                buffer[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
            }

            audioTrack = AudioTrack(
                android.media.AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
                buffer.size,
                AudioTrack.MODE_STATIC
            )

            audioTrack?.write(buffer, 0, buffer.size)
            audioTrack?.play()

            // Parar automaticamente após a reprodução
            audioTrack?.setNotificationMarkerPosition(audioTrack!!.bufferSizeInFrames / 2)
            audioTrack?.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(track: AudioTrack) {
                    runOnUiThread {
                        txtStatus.text = "Teste concluído"
                    }
                }
                override fun onPeriodicNotification(track: AudioTrack) {}
            })

        } catch (e: Exception) {
            runOnUiThread {
                txtStatus.text = "Erro: ${e.message}"
            }
            e.printStackTrace()
        }
    }

    private fun stopAudio() {
        audioTrack?.apply {
            if (playState == AudioTrack.PLAYSTATE_PLAYING) {
                stop()
            }
            release()
        }
        audioTrack = null
    }

    // Funções de geração de áudio
    private fun generateSineWave(frequency: Float, durationMs: Int): FloatArray {
        val samples = (durationMs * sampleRate / 1000)
        val buffer = FloatArray(samples * 2)

        for (i in 0 until samples) {
            val time = i.toFloat() / sampleRate
            val sample = sin(2.0 * PI * frequency * time).toFloat() * 0.5f // 50% volume
            buffer[i * 2] = sample     // left
            buffer[i * 2 + 1] = sample // right
        }
        return buffer
    }

    private fun generateWhiteNoise(durationMs: Int): FloatArray {
        val samples = (durationMs * sampleRate / 1000)
        val buffer = FloatArray(samples * 2)

        for (i in 0 until samples * 2) {
            buffer[i] = (Math.random() * 2 - 1).toFloat() * 0.3f // 30% volume
        }
        return buffer
    }

    private fun generateSweep(startFreq: Float, endFreq: Float, durationMs: Int): FloatArray {
        val samples = (durationMs * sampleRate / 1000)
        val buffer = FloatArray(samples * 2)

        for (i in 0 until samples) {
            val time = i.toFloat() / sampleRate
            val frequency = startFreq + (endFreq - startFreq) * (i.toFloat() / samples)
            val sample = sin(2.0 * PI * frequency * time).toFloat() * 0.5f // 50% volume
            buffer[i * 2] = sample
            buffer[i * 2 + 1] = sample
        }
        return buffer
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudio()
    }
}