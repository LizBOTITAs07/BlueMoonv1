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
import android.widget.TextView
import android.text.SpannableString
import android.text.style.RelativeSizeSpan
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.card.MaterialCardView

// Imports para el calendario
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.OutDateStyle
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder
import com.kizitonwose.calendar.view.ViewContainer
import java.time.YearMonth
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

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

    private lateinit var manejadorEventos: ManejadorEventos
    private val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")

    // Instancia del reproductor de medios controlada globalmente
    private var mediaPlayer: MediaPlayer? = null
    
    // Referencias a los botones de audio para sincronizarlos
    private lateinit var btnReproducirAudioSub: Button
    private lateinit var menuReproducirAudio: TextView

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

        manejadorEventos = ManejadorEventos(this)

        // Configuración de UI y Navegación
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        val btnPlus = findViewById<Button>(R.id.btnIrAEventos)
        val cardOpciones = findViewById<MaterialCardView>(R.id.cardOpciones)
        
        btnReproducirAudioSub = findViewById(R.id.btnReproducirAudioSub)
        val btnCrearEventoSub = findViewById<Button>(R.id.btnCrearEventoSub)
        val btnReporteSemanalSub = findViewById<Button>(R.id.btnReporteSemanalSub)

        btnPlus.setOnClickListener {
            cardOpciones.visibility = if (cardOpciones.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        btnCrearEventoSub.setOnClickListener {
            cardOpciones.visibility = View.GONE
            startActivity(Intent(this, EventosActivity::class.java))
        }

        btnReporteSemanalSub.setOnClickListener {
            cardOpciones.visibility = View.GONE
            startActivity(Intent(this, ReporteSemanalActivity::class.java))
        }

        // Navegación a Diario
        findViewById<Button>(R.id.btnIrADiario).setOnClickListener {
            startActivity(Intent(this, DiarioActivity::class.java))
        }

        // Navegación a Bloqueo
        findViewById<Button>(R.id.btnIrAListaApps).setOnClickListener {
            startActivity(Intent(this, ListaAppsActivity::class.java))
        }

        // --- CONFIGURACIÓN DEL MENÚ HAMBURGUESA ---
        val btnMenu = findViewById<ImageButton>(R.id.btnMenu)
        btnMenu.setOnClickListener { drawerLayout.openDrawer(GravityCompat.START) }

        findViewById<TextView>(R.id.menu_inicio).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
        }

        findViewById<TextView>(R.id.menu_diario).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, DiarioActivity::class.java))
        }

        findViewById<TextView>(R.id.menu_ver_entradas).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val intent = Intent(this, DiarioActivity::class.java)
            intent.putExtra("MOSTRAR_HISTORIAL", true)
            startActivity(intent)
        }

        findViewById<TextView>(R.id.menu_crear_evento).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, EventosActivity::class.java))
        }

        findViewById<TextView>(R.id.menu_ver_eventos).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, CalendarioActivity::class.java))
        }

        findViewById<TextView>(R.id.menu_reporte_semanal).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, ReporteSemanalActivity::class.java))
        }

        findViewById<TextView>(R.id.menu_bloqueo).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, ListaAppsActivity::class.java))
        }

        menuReproducirAudio = findViewById(R.id.menu_reproducir_audio)
        menuReproducirAudio.setOnClickListener {
            gestionarReproduccionAudio()
        }

        findViewById<TextView>(R.id.menu_acerca_de).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            Toast.makeText(this, "BlueMoon v1.0 - Tu asistente de bienestar digital", Toast.LENGTH_LONG).show()
        }

        // --- CONFIGURACIÓN MINI CALENDARIO ---
        val miniCalendarOverlay = findViewById<View>(R.id.miniCalendarOverlay)
        val miniCalendarView = findViewById<com.kizitonwose.calendar.view.CalendarView>(R.id.miniCalendarView)

        miniCalendarOverlay.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, CalendarioActivity::class.java))
        }

        miniCalendarView.outDateStyle = OutDateStyle.EndOfGrid

        miniCalendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)
            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.textView.text = data.date.dayOfMonth.toString()
                if (data.position == DayPosition.MonthDate) {
                    container.textView.setTextColor(android.graphics.Color.BLACK)
                    
                    val dateString = data.date.format(formatter)
                    if (manejadorEventos.obtenerEventosPorFecha(dateString).isNotEmpty()) {
                        container.textView.setBackgroundResource(R.drawable.event_dot_indicator_mini)
                        container.textView.setTextColor(android.graphics.Color.WHITE)
                    } else {
                        container.textView.background = null
                    }
                } else {
                    container.textView.setTextColor(android.graphics.Color.GRAY)
                    container.textView.background = null
                }
            }
        }

        miniCalendarView.monthHeaderBinder = object : MonthHeaderFooterBinder<MonthHeaderViewContainer> {
            override fun create(view: View) = MonthHeaderViewContainer(view)
            override fun bind(container: MonthHeaderViewContainer, data: CalendarMonth) {
                val locale = Locale.getDefault()
                val monthName = data.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
                container.textView.text = "${monthName.substring(0, 1).uppercase(locale)}${monthName.substring(1)} ${data.yearMonth.year}"
            }
        }

        val currentMonth = YearMonth.now()
        val startMonth = currentMonth.minusMonths(1)
        val endMonth = currentMonth.plusMonths(1)
        miniCalendarView.setup(startMonth, endMonth, DayOfWeek.SUNDAY)
        miniCalendarView.scrollToMonth(currentMonth)

        // Botón de audio en el panel "+"
        btnReproducirAudioSub.setOnClickListener {
            gestionarReproduccionAudio()
        }
    }

    /**
     * Centraliza la lógica de audio y sincroniza los textos de los botones
     */
    private fun gestionarReproduccionAudio() {
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer.create(this, R.raw.audioruido)
            mediaPlayer?.isLooping = true
        }

        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
            actualizarTextosAudio("Reproducir audio")
        } else {
            mediaPlayer?.start()
            actualizarTextosAudio("Pausar audio")
        }
    }

    private fun actualizarTextosAudio(texto: String) {
        // El botón del panel "+" usa el texto normal
        btnReproducirAudioSub.text = texto
        // El botón del menú hamburguesa conserva el guion del formato
        menuReproducirAudio.text = "- $texto"
    }

    private fun tienePermisoDeUso(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.noteOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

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

    private fun ejecutarPipelineBackend() {
        try {
            val gestorUso = GestorUso(this)
            val usoCrudo = gestorUso.obtenerUsoAppsDelDia()
            val clasificador = ClasificadorApps(this)
            val appsEtiquetadas = clasificador.clasificarListaApps(usoCrudo, System.currentTimeMillis())
            
            mostrarGraficaDiaria(appsEtiquetadas)

            val manejadorJson = ManejadorJsonDiario(this)
            manejadorJson.guardarReporteDelDia(appsEtiquetadas)
            manejadorJson.crearReporteDiarioConsolidado(appsEtiquetadas)

            if (!tienePermisoOverlay()) {
                solicitarPermisoOverlay()
            } else {
                val intentServicio = Intent(this, ServicioMonitoreoBloqueo::class.java)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    startForegroundService(intentServicio)
                } else {
                    startService(intentServicio)
                }
                EvaluadorBloqueo(this).analizarTiemposYBloquear(appsEtiquetadas)
            }
        } catch (e: Exception) {
            e.printStackTrace()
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
        legend.typeface = customTypeface

        pieChart.setDrawHoleEnabled(true)
        pieChart.holeRadius = 50f
        pieChart.data = data
        pieChart.description.isEnabled = false

        // Cálculo del tiempo total para el texto central
        val totalHorasFloat = (tiempoRedes + tiempoEntretenimiento + tiempoProductividad + tiempoOtros) / 3600000f
        val totalMinutosInt = Math.round(totalHorasFloat * 60)
        val h = totalMinutosInt / 60
        val m = totalMinutosInt % 60
        val textoTiempo = if (h > 0 && m > 0) "${h}Hrs ${m}Min" else if (h > 0) "${h}Hrs" else "${m}Min"

        val fullText = "Uso Diario\n$textoTiempo"
        val spannable = SpannableString(fullText)
        // El texto "Uso Diario" tiene 10 caracteres, el \n es el 11, luego sigue el tiempo
        spannable.setSpan(RelativeSizeSpan(0.7f), 11, fullText.length, 0)

        pieChart.centerText = spannable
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

    class DayViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.calendarDayText)
    }

    class MonthHeaderViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.headerText)
    }
}
