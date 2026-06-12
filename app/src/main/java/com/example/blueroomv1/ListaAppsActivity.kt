package com.example.blueroomv1

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ListaAppsActivity : AppCompatActivity() {

    private lateinit var manejadorJsonDiario: ManejadorJsonDiario
    private lateinit var contenedorListaApps: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_apps)

        manejadorJsonDiario = ManejadorJsonDiario(this)
        contenedorListaApps = findViewById(R.id.contenedorListaApps)

        // Obtenemos la fecha de hoy para leer el archivo JSON diario correcto
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())

        cargarListaUsoApps(fechaHoy)
    }

    private fun cargarListaUsoApps(fecha: String) {
        contenedorListaApps.removeAllViews()

        // Leemos el JSON diario oficial
        val listaApps: List<Aplicacion> = manejadorJsonDiario.leerReportePorFecha(fecha)

        if (listaApps.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "No se encontraron registros de uso para el día de hoy."
                textSize = 16f
                        setPadding(0, 20, 0, 0)
            }
            contenedorListaApps.addView(tvVacio)
            return
        }

        // Ordenamos las aplicaciones de mayor a menor tiempo
        val listaOrdenada = listaApps.sortedByDescending { it.tiempoDeUso }

        for (app in listaOrdenada) {
            val totalMinutos = app.tiempoDeUso / (1000 * 60)
            val horas = totalMinutos / 60
            val minutosRestantes = totalMinutos % 60

            val tiempoFormateado = if (horas > 0) {
                "${horas}h ${minutosRestantes}m"
            } else {
                "${minutosRestantes} min"
            }

            // Construimos dinámicamente cada celda de texto de la lista
            val tvAppFila = TextView(this).apply {
                text = "• ${app.nombreApp}\n  Tiempo: $tiempoFormateado"
                textSize = 16F
                        setPadding(15, 16, 15, 16)
                setTextColor(android.graphics.Color.BLACK)
            }

            contenedorListaApps.addView(tvAppFila)
        }
    }
}