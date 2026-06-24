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
import android.view.View
import android.widget.ImageButton
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.card.MaterialCardView

// Imports de las gráficas
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.components.Legend
import androidx.core.content.res.ResourcesCompat
import android.graphics.Typeface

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
        val btnPlus = findViewById<Button>(R.id.btnIrAEventos)
        val cardOpciones = findViewById<MaterialCardView>(R.id.cardOpciones)
        val btnCrearEventoSub = findViewById<Button>(R.id.btnCrearEventoSub)
        val btnReporteSemanalSub = findViewById<Button>(R.id.btnReporteSemanalSub)
        val btnReproducirAudioSub = findViewById<Button>(R.id.btnReproducirAudioSub)

        btnPlus.setOnClickListener {
            if (cardOpciones.visibility == View.VISIBLE) {
                cardOpciones.visibility = View.GONE
            } else {
                cardOpciones.visibility = View.VISIBLE
            }
        }

        btnCrearEventoSub.setOnClickListener {
            cardOpciones.visibility = View.GONE
            val intentEventos = Intent(this, EventosActivity::class.java)
            startActivity(intentEventos)
        }

        btnReporteSemanalSub.setOnClickListener {
            cardOpciones.visibility = View.GONE
            val intentSemanal = Intent(this, ReporteSemanalActivity::class.java)
            startActivity(intentSemanal)
        }

        // Navegación a Diario
        val btnIrADiario = findViewById<Button>(R.id.btnIrADiario)
        btnIrADiario.setOnClickListener {
            try {
                val intentDiario = Intent(this, DiarioActivity::class.java)
                startActivity(intentDiario)
            } catch (e: Exception) {
                Toast.makeText(this, "Error al abrir el diario: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }

        // Navegación a Lista de Apps (Botón Bloqueo)
        val btnIrAListaApps = findViewById<Button>(R.id.btnIrAListaApps)
        btnIrAListaApps.setOnClickListener {
            val intentLista = Intent(this, ListaAppsActivity::class.java)
            startActivity(intentLista)
        }

        // CONTROLADOR DE AUDIO DINÁMICO
        btnReproducirAudioSub.setOnClickListener {
            if (mediaPlayer == null) {
                // Inicializamos el reproductor apuntando al recurso dentro de res/raw/
                mediaPlayer = MediaPlayer.create(this, R.raw.audioruido)
                // Opcional: Hacer que el audio se repita en bucle automáticamente al terminar
                mediaPlayer?.isLooping = true
            }

            if (mediaPlayer?.isPlaying == true) {
                // Si ya está reproduciendo, lo pausamos
                mediaPlayer?.pause()
                btnReproducirAudioSub.text = "Reproducir Audio"
            } else {
                // Si está pausado o detenido, inicia la música
                mediaPlayer?.start()
                btnReproducirAudioSub.text = "Pausar Audio"
            }
        }

        // Configuración del Menú Hamburguesa
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenu)
        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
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
        val colores = arrayListOf<Int>()

        if (tiempoRedes > 0) {
            entradas.add(PieEntry((tiempoRedes / 3600000f), "Redes"))
            colores.add(android.graphics.Color.parseColor("#153F63"))
        }
        if (tiempoEntretenimiento > 0) {
            entradas.add(PieEntry((tiempoEntretenimiento / 3600000f), "Entretenimiento"))
            colores.add(android.graphics.Color.parseColor("#D5E8F5"))
        }
        if (tiempoProductividad > 0) {
            entradas.add(PieEntry((tiempoProductividad / 3600000f), "Productividad"))
            colores.add(android.graphics.Color.parseColor("#2A7ABF"))
        }
        if (tiempoOtros > 0) {
            entradas.add(PieEntry((tiempoOtros / 3600000f), "Otros"))
            colores.add(android.graphics.Color.parseColor("#5396CF"))
        }

        val dataSet = PieDataSet(entradas, "")
        dataSet.colors = colores
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = android.graphics.Color.WHITE

        // Cargar fuente personalizada para la gráfica
        val customTypeface = ResourcesCompat.getFont(this, R.font.dunkin)

        val data = PieData(dataSet)
        data.setValueTypeface(customTypeface)
        data.setValueFormatter(object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                val totalMinutes = Math.round(value * 60)
                val hours = totalMinutes / 60
                val minutes = totalMinutes % 60
                return when {
                    hours > 0 && minutes > 0 -> "${hours}Hrs ${minutes}Min"
                    hours > 0 -> "${hours}Hrs"
                    else -> "${minutes}Min"
                }
            }
        })

        val pieChart = findViewById<PieChart>(R.id.pieChart)

        val legend = pieChart.legend
        legend.isEnabled = true
        legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
        legend.orientation = Legend.LegendOrientation.VERTICAL
        legend.setDrawInside(false)
        legend.textSize = 17f
        legend.form = Legend.LegendForm.SQUARE
        legend.yEntrySpace = 10f
        legend.typeface = customTypeface

        pieChart.setDrawHoleEnabled(true)
        pieChart.holeRadius = 50f
        pieChart.setHoleColor(android.graphics.Color.WHITE)
        pieChart.data = data
        pieChart.description.isEnabled = false
        pieChart.centerText = "Uso Diario"
        pieChart.setCenterTextTypeface(customTypeface)
        pieChart.setCenterTextSize(18f)
        pieChart.animateY(1000)
        pieChart.invalidate()
    }
        override fun onDestroy() {
            super.onDestroy()
            mediaPlayer?.release()
            mediaPlayer = null
        }
}