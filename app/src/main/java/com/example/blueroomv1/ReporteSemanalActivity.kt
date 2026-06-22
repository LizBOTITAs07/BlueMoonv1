package com.example.blueroomv1

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class ReporteSemanalActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reporte_semanal)

        val vistaContenido = findViewById<View>(R.id.vistaContenidoReporte)
        val vistaNoListo = findViewById<View>(R.id.vistaReporteNoListo)

        val tvPromedio = findViewById<TextView>(R.id.tvPromedioSemanalHoras)
        val contenedorDias = findViewById<LinearLayout>(R.id.contenedorDiasReporte)
        val contenedorApps = findViewById<LinearLayout>(R.id.contenedorTopAppsReporte)

        val analizador = AnalizadorSemanal(this)
        val reporte = analizador.obtenerEstructuraReporteSemanal()

        if (reporte == null) {
            // Intercambio de estados: Mostramos pantalla de aviso por falta de registros
            vistaContenido.visibility = View.GONE
            vistaNoListo.visibility = View.VISIBLE
        } else {
            vistaContenido.visibility = View.VISIBLE
            vistaNoListo.visibility = View.GONE

            // Asignar promedio de horas formateado a 1 decimal
            tvPromedio.text = String.format(Locale.getDefault(), "%.1f horas / día", reporte.promedioHorasDiarias)

            // 1. Pintar desglose de días
            for (dia in reporte.desgloseDias) {
                val filaDia = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(0, 4, 0, 8)
                    }
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.parseColor("#FAFAFA"))
                        cornerRadius = 8f
                    }
                }

                val tvMetaDia = TextView(this).apply {
                    text = dia.nombreDiaYFecha
                    textSize = 15f
                    setTextColor(Color.BLACK)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val tvHorasDia = TextView(this).apply {
                    text = String.format(Locale.getDefault(), "%.1f hrs", dia.horasUso)
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.parseColor("#2E7D32")) // Verde oscuro para tiempo constructivo
                }

                filaDia.addView(tvMetaDia)
                filaDia.addView(tvHorasDia)
                contenedorDias.addView(filaDia)
            }

            // 2. Pintar Top Apps
            for ((index, app) in reporte.topApps.withIndex()) {
                val filaApp = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(0, 4, 0, 8)
                    }
                }

                val tvAppInfo = TextView(this).apply {
                    text = "${index + 1}. ${app.nombre}"
                    textSize = 15f
                    setTextColor(Color.DKGRAY)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val tvAppTiempo = TextView(this).apply {
                    text = "${app.minutos} min"
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.BLACK)
                }

                filaApp.addView(tvAppInfo)
                filaApp.addView(tvAppTiempo)
                contenedorApps.addView(filaApp)
            }
        }
    }
}