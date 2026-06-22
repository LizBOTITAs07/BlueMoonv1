package com.example.blueroomv1

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File

import android.net.Uri
import android.media.MediaPlayer

// Imports de las gráficas
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry

class MainActivity : AppCompatActivity() {

    // Instancia del reproductor de medios controlada globalmente
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Márgenes del sistema (Edge to Edge)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Verificamos el permiso especial de estadísticas de uso
        if (tienePermisoDeUso()) {
            ejecutarPipelineBackend()
        } else {
            Toast.makeText(this, "Por favor, activa el acceso de uso para BlueMoon", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            startActivity(intent)
        }

        // Navegación a Eventos
        val btnIrAEventos = findViewById<Button>(R.id.btnIrAEventos)
        btnIrAEventos.setOnClickListener {
            val intentEventos = Intent(this, EventosActivity::class.java)
            startActivity(intentEventos)
        }

        // Navegación a Diario
        val btnIrADiario = findViewById<Button>(R.id.btnIrADiario)
        btnIrADiario.setOnClickListener {
            val intentDiario = Intent(this, DiarioActivity::class.java)
            startActivity(intentDiario)
        }

        // Navegación a Lista de Apps
        val btnIrAListaApps = findViewById<Button>(R.id.btnIrAListaApps)
        btnIrAListaApps.setOnClickListener {
            val intentLista = Intent(this, ListaAppsActivity::class.java)
            startActivity(intentLista)
        }
        val btnIrAReporteSemanal = findViewById<Button>(R.id.btnIrAReporteSemanal)
        btnIrAReporteSemanal.setOnClickListener {
            val intentSemanal = Intent(this, ReporteSemanalActivity::class.java)
            startActivity(intentSemanal)
        }

        // CONTROLADOR DE AUDIO DINÁMICO
        val btnReproducirAudio = findViewById<Button>(R.id.btnReproducirAudio)
        btnReproducirAudio.setOnClickListener {
            if (mediaPlayer == null) {
                // Inicializamos el reproductor apuntando al recurso dentro de res/raw/
                mediaPlayer = MediaPlayer.create(this, R.raw.audioruido)
                // Opcional: Hacer que el audio se repita en bucle automáticamente al terminar
                mediaPlayer?.isLooping = true
            }

            if (mediaPlayer?.isPlaying == true) {
                // Si ya está reproduciendo, lo pausamos
                mediaPlayer?.pause()
                btnReproducirAudio.text = "Reproducir Audio"
                btnReproducirAudio.setBackgroundColor(android.graphics.Color.parseColor("#4CAF50")) // Verde
            } else {
                // Si está pausado o detenido, inicia la música
                mediaPlayer?.start()
                btnReproducirAudio.text = "Pausar Audio"
                btnReproducirAudio.setBackgroundColor(android.graphics.Color.parseColor("#F44336")) // Rojo
            }
        }
    }

    /**
     * Función para verificar si el usuario ya otorgó el permiso PACKAGE_USAGE_STATS
     */
    private fun tienePermisoDeUso(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.noteOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // FUNCIÓN PARA verificar si hay permisos para superposición de pantalla
    private fun tienePermisoOverlay(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    fun solicitarPermisoOverlay() {
        if (!tienePermisoOverlay()) {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    /**
     * Ejecuta el procesamiento de datos en segundo plano
     */
    private fun ejecutarPipelineBackend() {
        try {
            // 1. Obtener la recolección del teléfono
            val gestorUso = GestorUso(this)
            val usoCrudo = gestorUso.obtenerUsoAppsDelDia()

            // 2. Clasificar los datos (Redes, Entretenimiento, Otros)
            val clasificador = ClasificadorApps(this)
            val appsEtiquetadas = clasificador.clasificarListaApps(usoCrudo, System.currentTimeMillis())
            mostrarGraficaDiaria(appsEtiquetadas)

            // 3. Guardar el documento JSON y consolidados diarios (PROCESO LIMPIO, SIN DUPLICADOS)
            val manejadorJson = ManejadorJsonDiario(this)
            manejadorJson.guardarReporteDelDia(appsEtiquetadas)
            manejadorJson.crearReporteDiarioConsolidado(appsEtiquetadas)

            Toast.makeText(this, "¡Documento JSON diario creado con éxito!", Toast.LENGTH_SHORT).show()

            // 4. Control del servicio de bloqueo en segundo plano mediante overlay
            if (!tienePermisoOverlay()) {
                Toast.makeText(this, "Se requiere permiso de pantalla flotante", Toast.LENGTH_SHORT).show()
                solicitarPermisoOverlay()
            } else {
                val intentServicio = Intent(this, ServicioMonitoreoBloqueo::class.java)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    startForegroundService(intentServicio)
                } else {
                    startService(intentServicio)
                }
                
                val evaluador = EvaluadorBloqueo(this)
                evaluador.analizarTiemposYBloquear(appsEtiquetadas)
            }




        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error en el backend: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (tienePermisoDeUso()) {
            ejecutarPipelineBackend()
        }
    }

    private fun mostrarGraficaDiaria(listaApps: List<Aplicacion>) {
        var tiempoRedes = 0L
        var tiempoEntretenimiento = 0L
        var tiempoProductividad = 0L
        var tiempoOtros = 0L

        for (app in listaApps) {
            when (app.idCategoria) {
                ClasificadorApps.CATEGORIA_REDES_SOCIALES -> tiempoRedes += app.tiempoDeUso
                ClasificadorApps.CATEGORIA_ENTRETENIMIENTO -> tiempoEntretenimiento += app.tiempoDeUso
                ClasificadorApps.CATEGORIA_PRODUCTIVIDAD -> tiempoProductividad += app.tiempoDeUso
                else -> tiempoOtros += app.tiempoDeUso
            }
        }

        val entradas = arrayListOf<PieEntry>()

        if (tiempoRedes > 0) entradas.add(PieEntry((tiempoRedes / 3600000f), "Redes"))
        if (tiempoEntretenimiento > 0) entradas.add(PieEntry((tiempoEntretenimiento / 3600000f), "Entretenimiento"))
        if (tiempoProductividad > 0) entradas.add(PieEntry((tiempoProductividad / 3600000f), "Productividad"))
        if (tiempoOtros > 0) entradas.add(PieEntry((tiempoOtros / 3600000f), "Otros"))

        val dataSet = PieDataSet(entradas, "Uso por categoría")
        val data = PieData(dataSet)
        val pieChart = findViewById<PieChart>(R.id.pieChart)

        pieChart.data = data
        pieChart.description.isEnabled = false
        pieChart.centerText = "Uso Diario"
        pieChart.animateY(1000)
        pieChart.invalidate()
    }
        override fun onDestroy() {
            super.onDestroy()
            mediaPlayer?.release()
            mediaPlayer = null
        }
}