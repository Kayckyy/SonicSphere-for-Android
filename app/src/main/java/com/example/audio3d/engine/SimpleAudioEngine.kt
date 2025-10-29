package com.example.audio3d.engine

import android.util.Log // ← ADICIONE ESTE IMPORT
import com.example.audio3d.processor.Simple3DParams

class SimpleAudioEngine {

    private var processor: com.example.audio3d.processor.Simple3DProcessor? = null
    private var isProcessing = false
    private var currentParams: Simple3DParams? = null

    fun startProcessing(params: Simple3DParams) {
        if (isProcessing) return

        try {
            processor = com.example.audio3d.processor.Simple3DProcessor(44100)
            currentParams = params
            isProcessing = true
            // Aqui você iniciaria a captura de áudio real
            // Por enquanto é apenas simulação
            Log.d("AudioEngine", "Processamento iniciado com params: $params")
        } catch (e: Exception) {
            throw RuntimeException("Erro ao iniciar processamento de áudio", e)
        }
    }

    fun stopProcessing() {
        isProcessing = false
        processor = null
        currentParams = null
        // Parar captura de áudio quando implementar
        Log.d("AudioEngine", "Processamento parado")
    }


    fun updateParams(params: Simple3DParams) {
        if (isProcessing) {
            currentParams = params
            Log.d("AudioEngine", "Parâmetros atualizados: $params")
        }
    }

    fun isProcessing(): Boolean {
        return isProcessing
    }
}