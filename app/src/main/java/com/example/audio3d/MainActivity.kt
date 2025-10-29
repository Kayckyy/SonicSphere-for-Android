package com.example.audio3d

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.audio3d.engine.SimpleAudioEngine
import com.example.audio3d.processor.Simple3DParams
import android.widget.Button

class MainActivity : AppCompatActivity() {

    private lateinit var switch3D: Switch

    private lateinit var btnTestScreen: Button
    private lateinit var seekIntensidade: SeekBar
    private lateinit var seekVolume: SeekBar
    private lateinit var txtIntensidade: TextView
    private lateinit var txtVolume: TextView

    private var audioEngine: SimpleAudioEngine? = null
    private var params = Simple3DParams() // Usando var para permitir reatribuição com copy()

    private var isProcessing = false

    // Registrar para solicitar permissões
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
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
        btnTestScreen = findViewById(R.id.btnTestScreen)

        // Configurar valores iniciais das seekbars
        seekIntensidade.progress = 50 // 50% inicial
        seekVolume.progress = 50 // 50% inicial
        txtIntensidade.text = "50%"
        txtVolume.text = "50%"

        // Configurar parâmetros iniciais
        params = params.copy(
            spread = 0.5f + (50 / 100.0f) * 1.5f, // 1.25f
            gain = 50 / 100.0f * 2.0f // 1.0f
        )
    }

    private fun setupListeners() {

        btnTestScreen.setOnClickListener {
            val intent = Intent(this, AudioTestActivity::class.java)
            startActivity(intent)
        }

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

                // Atualizar spread usando copy() para criar nova instância
                params = params.copy(
                    spread = 0.5f + (progress / 100.0f) * 1.5f
                )

                Log.d("Audio3D", "Intensidade 3D: $progress% (spread: ${params.spread})")

                // Se o áudio estiver processando, atualize os parâmetros
                if (isProcessing) {
                    audioEngine?.updateParams(params)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                // Não é necessário implementar
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                // Não é necessário implementar
            }
        })

        // Listener da seekbar de volume
        seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                txtVolume.text = "$progress%"

                // Atualizar gain usando copy() para criar nova instância
                params = params.copy(
                    gain = progress / 100.0f * 2.0f
                )

                Log.d("Audio3D", "Volume: $progress% (gain: ${params.gain})")

                // Se o áudio estiver processando, atualize os parâmetros
                if (isProcessing) {
                    audioEngine?.updateParams(params)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                // Não é necessário implementar
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                // Não é necessário implementar
            }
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
            audioEngine = SimpleAudioEngine()
            audioEngine?.startProcessing(params)
            isProcessing = true

            Log.d("Audio3D", "Processamento de áudio 3D inicializado")
            Toast.makeText(this, "Áudio 3D ativado!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("Audio3D", "Erro ao inicializar processamento de áudio", e)
            Toast.makeText(this, "Erro ao inicializar áudio: ${e.message}", Toast.LENGTH_LONG).show()
            switch3D.isChecked = false
        }
    }

    private fun stopAudioProcessing() {
        audioEngine?.stopProcessing()
        isProcessing = false
        Log.d("Audio3D", "Processamento de áudio parado")
        Toast.makeText(this, "Áudio 3D desativado", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        Log.d("Audio3D", "Activity retomada")
    }

    override fun onPause() {
        super.onPause()
        Log.d("Audio3D", "Activity pausada")
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudioProcessing()
        Log.d("Audio3D", "Activity destruída")
    }
}