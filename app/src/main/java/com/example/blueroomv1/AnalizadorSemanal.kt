package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Modelos limpios para transferencia directa al Frontend offline
data class InfoDiaSemana(val nombreDiaYFecha: String, val horasUso: Double)
data class AppUsada(val nombre: String, val minutos: Long)
data class ReporteSemanalModelo(
    val promedioHorasDiarias: Double,
    val desgloseDias: List<InfoDiaSemana>,
    val topApps: List<AppUsada>
)

class AnalizadorSemanal(private val context: Context) {

    private val carpetaReportes = File(context.filesDir, "reportes_diarios")

    fun esLunesHoy(): Boolean {
        val calendario = Calendar.getInstance()
        return calendario.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY
    }

    /**
     * Procesa y retorna la estructura del reporte.
     * Si no encuentra registros para los 7 días completos, devuelve null.
     */
    fun obtenerEstructuraReporteSemanal(): ReporteSemanalModelo? {
        val fechasSemanaPasada = obtenerFechasSemanaPasada()

        var sumaTotalMilisegundos = 0L
        val tiempoPorApp = mutableMapOf<String, Long>()
        val desgloseDias = mutableListOf<InfoDiaSemana>()

        // Formateador para traducir fechas "yyyy-MM-dd" al nombre del día (ej: "Lunes 15 de Junio")
        val formatoEntrada = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val formatoSalidaVisual = SimpleDateFormat("EEEE dd 'de' MMMM", Locale( "es", "MX"))

        for (fecha in fechasSemanaPasada) {
            val archivoDia = File(carpetaReportes, "$fecha.json")

            // CONDICIÓN ESTRICTA: Si falta un solo día del bloque de 7, se invalida el reporte actual
            if (!archivoDia.exists()) {
                return null
            }

            var tiempoAcumuladoDelDia = 0L
            try {
                val jsonArray = JSONArray(archivoDia.readText())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val nombreApp = obj.getString("nombreApp")
                    val tiempo = obj.getLong("tiempoDeUso")

                    tiempoAcumuladoDelDia += tiempo
                    tiempoPorApp[nombreApp] = (tiempoPorApp[nombreApp] ?: 0L) + tiempo
                }
            } catch (e: Exception) {
                e.printStackTrace()
                return null // Si hay un JSON corrupto, protegemos la lógica retornando nulo
            }

            sumaTotalMilisegundos += tiempoAcumuladoDelDia

            // Dar formato estético al nombre del día
            val objetoFecha = formatoEntrada.parse(fecha) ?: java.util.Date()
            val nombreDiaFormateado = formatoSalidaVisual.format(objetoFecha).replaceFirstChar { it.uppercase() }

            val horasDelDia = tiempoAcumuladoDelDia.toDouble() / (1000.0 * 60.0 * 60.0)
            desgloseDias.add(InfoDiaSemana(nombreDiaFormateado, horasDelDia))
        }

        if (tiempoPorApp.isEmpty()) return null

        val horasTotalesSemana = sumaTotalMilisegundos.toDouble() / (1000.0 * 60.0 * 60.0)
        val promedioDiario = horasTotalesSemana / 7.0

        // Extraer el Top 5 de aplicaciones
        val topApps = tiempoPorApp.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { AppUsada(it.key, it.value / (1000 * 60)) }

        return ReporteSemanalModelo(promedioDiario, desgloseDias, topApps)
    }

    private fun obtenerFechasSemanaPasada(): List<String> {
        val listaFechas = mutableListOf<String>()
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()

        // Regresar a la semana epidemiológica anterior
        cal.add(Calendar.WEEK_OF_YEAR, -1)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        for (i in 1..7) {
            listaFechas.add(formato.format(cal.time))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return listaFechas
    }
}