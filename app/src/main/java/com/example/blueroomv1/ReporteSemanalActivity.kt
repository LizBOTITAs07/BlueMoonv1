package com.example.blueroomv1

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.github.mikephil.charting.charts.HorizontalBarChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.Locale

class ReporteSemanalActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reporte_semanal)

        val vistaContenido = findViewById<View>(R.id.vistaContenidoReporte)
        val vistaNoListo = findViewById<View>(R.id.vistaReporteNoListo)

        val tvPromedio = findViewById<TextView>(R.id.tvPromedioSemanalHoras)
        val barChart = findViewById<HorizontalBarChart>(R.id.barChartSemanal)
        val contenedorApps = findViewById<LinearLayout>(R.id.contenedorTopAppsReporte)

        val customTypeface = ResourcesCompat.getFont(this, R.font.dunkin)

        val analizador = AnalizadorSemanal(this)
        val reporte = analizador.obtenerEstructuraReporteSemanal()

        if (reporte == null) {
            vistaContenido.visibility = View.GONE
            vistaNoListo.visibility = View.VISIBLE
        } else {
            vistaContenido.visibility = View.VISIBLE
            vistaNoListo.visibility = View.GONE

            tvPromedio.text = String.format(Locale.getDefault(), "%.1f horas / día", reporte.promedioHorasDiarias)

            configurarGraficaBarras(barChart, reporte.desgloseDias, customTypeface)

            // 2. Pintar Top Apps
            for ((index, app) in reporte.topApps.withIndex()) {
                val filaApp = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(0, 4, 0, 8)
                    }
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.parseColor("#F5F9FC"))
                        cornerRadius = 20f
                    }
                    setPadding(30, 20, 30, 20)
                }

                val tvAppInfo = TextView(this).apply {
                    text = "${index + 1}. ${app.nombre}"
                    textSize = 16f
                    setTextColor(Color.parseColor("#153F63"))
                    typeface = customTypeface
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

    private fun configurarGraficaBarras(barChart: HorizontalBarChart, desglose: List<InfoDiaSemana>, tf: Typeface?) {
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        desglose.forEachIndexed { index, dia ->
            val redes = dia.tiemposPorCategoria[ClasificadorApps.CATEGORIA_REDES_SOCIALES]?.toFloat() ?: 0f
            val entretenimiento = dia.tiemposPorCategoria[ClasificadorApps.CATEGORIA_ENTRETENIMIENTO]?.toFloat() ?: 0f
            val productividad = dia.tiemposPorCategoria[ClasificadorApps.CATEGORIA_PRODUCTIVIDAD]?.toFloat() ?: 0f
            val otros = dia.tiemposPorCategoria[ClasificadorApps.CATEGORIA_OTROS]?.toFloat() ?: 0f

            entries.add(BarEntry(index.toFloat(), floatArrayOf(redes, entretenimiento, productividad, otros)))
            labels.add(dia.nombreDiaYFecha.split(" ")[0].take(3).uppercase())
        }

        val dataSet = BarDataSet(entries, "")
        dataSet.colors = listOf(
            Color.parseColor("#153F63"), // Redes
            Color.parseColor("#D5E8F5"), // Entretenimiento
            Color.parseColor("#2A7ABF"), // Productividad
            Color.parseColor("#5396CF")  // Otros
        )
        dataSet.stackLabels = arrayOf("Redes", "Entrete.", "Produc.", "Otros")
        dataSet.setDrawValues(false)

        val barData = BarData(dataSet)
        tf?.let { barData.setValueTypeface(it) }
        barChart.data = barData

        val xAxis = barChart.xAxis
        xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.labelCount = labels.size
        xAxis.textColor = Color.parseColor("#153F63")
        tf?.let { xAxis.typeface = it }

        barChart.axisLeft.axisMinimum = 0f
        barChart.axisLeft.textColor = Color.BLACK
        tf?.let { barChart.axisLeft.typeface = it }
        
        barChart.axisRight.isEnabled = false
        
        barChart.description.isEnabled = false
        
        val l = barChart.legend
        l.isEnabled = true
        l.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
        l.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
        l.orientation = Legend.LegendOrientation.HORIZONTAL
        l.setDrawInside(false)
        tf?.let { l.typeface = it }

        barChart.setFitBars(true)
        barChart.animateY(1200)
        barChart.invalidate()
    }
}
