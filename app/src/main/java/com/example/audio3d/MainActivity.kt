package com.example.audio3d

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var switch3D: Switch
    private lateinit var seekIntensidade: SeekBar
    private lateinit var seekVolume: SeekBar
    private lateinit var txtIntensidade: TextView
    private lateinit var txtVolume: TextView

    private var audioProcessor: AudioProcessor? = null
    private var isProcessing = false

    // Registrar para solicitar permissões
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            initializeAudioProcessing()
            Toast.makeText(this, "Permissões concedidas!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Permissões necessárias para áudio 3D!", Toast.LENGTH_LONG).show()
            switch3D.isChecked = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initComponents()
        setupListeners()

        Log.d("Audio3D", "Aplicativo iniciado com sucesso!")
    }

    private fun initComponents() {
        switch3D = findViewById(R.id.switch3d)
        seekIntensidade = findViewById(R.id.seekIntensidade)
        seekVolume = findViewById(R.id.seekVolume)
        txtIntensidade = findViewById(R.id.txtIntensidade)
        txtVolume = findViewById(R.id.txtVolume)
    }

    private fun setupListeners() {
        // Listener do switch
        switch3D.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                requestAudioPermissions()
            } else {
                stopAudioProcessing()
            }
        }

        // Listener da seekbar de intensidade
        seekIntensidade.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                txtIntensidade.text = "$progress%"
                audioProcessor?.set3DIntensity(progress / 100.0f)
                Log.d("Audio3D", "Intensidade 3D: $progress%")
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Listener da seekbar de volume
        seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                txtVolume.text = "$progress%"
                audioProcessor?.setVolume(progress / 100.0f)
                Log.d("Audio3D", "Volume: $progress%")
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun requestAudioPermissions() {
        val requiredPermissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.MODIFY_AUDIO_SETTINGS
        )

        // Adiciona permissão específica para Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            requiredPermissions.add(Manifest.permission.CAPTURE_AUDIO_OUTPUT)
        }

        val permissionsToRequest = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            initializeAudioProcessing()
        }
    }

    private fun initializeAudioProcessing() {
        try {
            audioProcessor = AudioProcessor(this).apply {
                set3DIntensity(seekIntensidade.progress / 100.0f)
                setVolume(seekVolume.progress / 100.0f)
                startProcessing()
            }
            isProcessing = true
            Log.d("Audio3D", "Processamento de áudio inicializado")
        } catch (e: Exception) {
            Log.e("Audio3D", "Erro ao inicializar processamento de áudio", e)
            Toast.makeText(this, "Erro ao inicializar áudio: ${e.message}", Toast.LENGTH_LONG).show()
            switch3D.isChecked = false
        }
    }

    private fun stopAudioProcessing() {
        audioProcessor?.stopProcessing()
        isProcessing = false
        Log.d("Audio3D", "Processamento de áudio parado")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudioProcessing()
    }
}