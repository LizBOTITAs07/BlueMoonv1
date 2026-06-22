package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Estructuras de datos para transferir al Frontend de forma limpia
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
     * Analiza los 7 días seguidos de la semana pasada.
     * Si falta algún archivo JSON de la secuencia consecutiva, devuelve null.
     */
    fun obtenerEstructuraReporteSemanal(): ReporteSemanalModelo? {
        // Genera estrictamente las 7 fechas consecutivas (Lunes, Martes, Miércoles...)
        val fechasSemanaPasada = obtenerFechasSemanaPasada()

        var sumaTotalMilisegundos = 0L
        val tiempoPorApp = mutableMapOf<String, Long>()
        val desgloseDias = mutableListOf<InfoDiaSemana>()

        val formatoEntrada = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val formatoSalidaVisual = SimpleDateFormat("EEEE dd 'de' MMMM", Locale( "es", "MX"))

        // ANALIZADOR DE CONSECUTIVIDAD
        for (fecha in fechasSemanaPasada) {
            val archivoDia = File(carpetaReportes, "$fecha.json")

            // Si el archivo de este día seguido NO existe, se rompe la consecutividad
            if (!archivoDia.exists()) {
                android.util.Log.w("BLUEROOM_SEMANAL", "Consecutividad rota: Falta el archivo $fecha.json")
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
                return null // En caso de JSON corrupto o error de lectura, invalidamos el reporte
            }

            sumaTotalMilisegundos += tiempoAcumuladoDelDia

            // Formatear la fecha del JSON para mostrar el nombre del día en la interfaz
            val objetoFecha = formatoEntrada.parse(fecha) ?: java.util.Date()
            val nombreDiaFormateado = formatoSalidaVisual.format(objetoFecha).replaceFirstChar { it.uppercase() }

            val horasDelDia = tiempoAcumuladoDelDia.toDouble() / (1000.0 * 60.0 * 60.0)
            desgloseDias.add(InfoDiaSemana(nombreDiaFormateado, horasDelDia))
        }

        // Validación extra: Si no hay registro de aplicaciones, el reporte no es válido
        if (tiempoPorApp.isEmpty()) return null

        // Cálculo matemático del promedio basado estrictamente en los 7 días consecutivos
        val horasTotalesSemana = sumaTotalMilisegundos.toDouble() / (1000.0 * 60.0 * 60.0)
        val promedioDiario = horasTotalesSemana / 7.0

        // Extraer el Top 5 de aplicaciones filtradas
        val topApps = tiempoPorApp.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { AppUscada -> AppUsada(AppUscada.key, AppUscada.value / (1000 * 60)) }

        return ReporteSemanalModelo(promedioDiario, desgloseDias, topApps)
    }

    /**
     * Genera de forma exacta las 7 fechas consecutivas de la semana anterior (Lunes a Domingo)
     */
    private fun obtenerFechasSemanaPasada(): List<String> {
        val listaFechas = mutableListOf<String>()
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()

        // Mover el calendario a la semana pasada
        cal.add(Calendar.WEEK_OF_YEAR, -1)
        // Forzar a que inicie en el Lunes de esa semana
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        // Iterar consecutivamente del 1 al 7 para añadir Lunes, Martes, Miércoles, Jueves, Viernes, Sábado y Domingo
        for (i in 1..7) {
            listaFechas.add(formato.format(cal.time))
            cal.add(Calendar.DAY_OF_MONTH, 1) // Avanza exactamente 1 día por vuelta
        }
        return listaFechas
    }
}