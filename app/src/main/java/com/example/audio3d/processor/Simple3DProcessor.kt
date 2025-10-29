package com.example.audio3d.processor

import kotlin.math.sin
import kotlin.math.PI

// Adicione esta classe que está faltando
data class Simple3DParams(
    val mix: Float = 0.5f,
    val gain: Float = 1.0f,
    val lrBalance: Float = 1.0f,
    val bassBoost: Float = 1.0f,
    val spread: Float = 1.0f,
    val delayMs: Float = 0f,
    val hfCutoff: Float = 20000f // Hz
)

class Simple3DProcessor(private val sampleRate: Int) {

    // Buffer para efeito de delay simples
    private val delayBuffer = FloatArray((sampleRate * 0.1).toInt()) // 100ms buffer
    private var delayWritePos = 0

    // Filtro passa-baixas simples
    private var lpfLastValue = 0f

    fun processBlock(block: FloatArray, params: Simple3DParams): FloatArray {
        val frameCount = block.size / 2
        val output = FloatArray(block.size)

        for (i in 0 until frameCount) {
            val leftIn = block[i * 2]
            val rightIn = block[i * 2 + 1]

            // Aplicar efeitos 3D simplificados
            val (leftProcessed, rightProcessed) = applySimple3DEffects(
                leftIn, rightIn, params
            )

            // Mix com original
            val leftOut = params.mix * leftProcessed + (1 - params.mix) * leftIn
            val rightOut = params.mix * rightProcessed + (1 - params.mix) * rightIn

            // Aplicar gain final
            output[i * 2] = leftOut * params.gain * params.lrBalance
            output[i * 2 + 1] = rightOut * params.gain / params.lrBalance
        }

        return output
    }

    private fun applySimple3DEffects(
        left: Float,
        right: Float,
        params: Simple3DParams
    ): Pair<Float, Float> {

        // 1. Bass boost simples (simulação do sub)
        val mono = (left + right) * 0.5f
        val bassEnhanced = simpleLowPass(mono, 150f) * params.bassBoost

        // 2. Efeito stereo widening (seu spread)
        val mid = (left + right) * 0.5f
        val side = (left - right) * 0.5f

        var leftWide = mid + side * params.spread
        var rightWide = mid - side * params.spread

        // 3. Delay simples para efeito espacial
        val delayedLeft = getDelayedSample(params.delayMs)
        val delayedRight = getDelayedSample(params.delayMs * 1.3f) // Delay diferente L/R

        leftWide = leftWide * 0.7f + delayedLeft * 0.3f
        rightWide = rightWide * 0.7f + delayedRight * 0.3f

        // 4. Update delay buffer com o áudio atual
        updateDelayBuffer((left + right) * 0.5f)

        // 5. Corte de HF para evitar "robot" (simulação do anti-robot)
        leftWide = simpleLowPass(leftWide, params.hfCutoff)
        rightWide = simpleLowPass(rightWide, params.hfCutoff)

        return Pair(leftWide + bassEnhanced * 0.3f, rightWide + bassEnhanced * 0.3f)
    }

    private fun simpleLowPass(input: Float, cutoff: Float): Float {
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoff)
        val dt = 1.0f / sampleRate
        val alpha = dt / (rc + dt)

        lpfLastValue = lpfLastValue + alpha * (input - lpfLastValue)
        return lpfLastValue
    }

    private fun getDelayedSample(delayMs: Float): Float {
        val delaySamples = (delayMs * sampleRate / 1000f).toInt()
        val readPos = (delayWritePos - delaySamples + delayBuffer.size) % delayBuffer.size
        return delayBuffer[readPos]
    }

    private fun updateDelayBuffer(sample: Float) {
        delayBuffer[delayWritePos] = sample
        delayWritePos = (delayWritePos + 1) % delayBuffer.size
    }
}