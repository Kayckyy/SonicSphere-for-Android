package com.example.audio3d

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log

class AudioProcessor(context: Context) {

    private var audioTrack: AudioTrack? = null
    private var isProcessing = false
    private var intensity3D = 0.5f
    private var volume = 0.3f

    fun startProcessing(): Boolean {
        return try {
            val sampleRate = 44100
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val audioFormat = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(bufferSize)
                .build()

            audioTrack?.play()
            isProcessing = true

            // Iniciar thread de geração de áudio de teste
            startTestTone()

            Log.d("Audio3D", "✅ Áudio iniciado com AudioTrack")
            true
        } catch (e: Exception) {
            Log.e("Audio3D", "❌ Erro ao iniciar áudio: ${e.message}")
            false
        }
    }

    fun stopProcessing() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
            isProcessing = false
            Log.d("Audio3D", "⏹️ Áudio parado")
        } catch (e: Exception) {
            Log.e("Audio3D", "❌ Erro ao parar áudio: ${e.message}")
        }
    }

    fun set3DIntensity(intensity: Float) {
        this.intensity3D = intensity.coerceIn(0f, 1f)
        Log.d("Audio3D", "🎚️ Intensidade 3D: ${(intensity3D * 100).toInt()}%")
    }

    fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
        Log.d("Audio3D", "🔊 Volume: ${(volume * 100).toInt()}%")
    }

    private fun startTestTone() {
        // Thread para gerar um tom de teste simples
        Thread {
            val sampleRate = 44100
            val duration = 0.1 // segundos
            val numSamples = (duration * sampleRate).toInt()
            val sample = ShortArray(numSamples * 2) // stereo

            var frequency = 440.0 // Hz (A4)
            var angle = 0.0

            while (isProcessing) {
                // Gerar onda senoidal
                for (i in 0 until numSamples) {
                    val sampleValue = (Math.sin(angle) * volume * 8000).toInt().toShort()

                    // Aplicar efeito 3D
                    val leftSample = (sampleValue * (1.0f + intensity3D * 0.3f)).toInt().toShort()
                    val rightSample = (sampleValue * (1.0f - intensity3D * 0.2f)).toInt().toShort()

                    sample[i * 2] = leftSample     // Left channel
                    sample[i * 2 + 1] = rightSample // Right channel

                    angle += 2.0 * Math.PI * frequency / sampleRate
                    if (angle > 2.0 * Math.PI) {
                        angle -= 2.0 * Math.PI
                    }
                }

                // Escrever no AudioTrack
                audioTrack?.write(sample, 0, sample.size)

                // Pequena pausa
                Thread.sleep(50)
            }
        }.start()
    }
}