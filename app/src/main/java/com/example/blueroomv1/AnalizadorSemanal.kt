package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AnalizadorSemanal(private val context: Context) {

    private val carpetaReportes = File(context.filesDir, "reportes_diarios")

    /**
     * Revisa si HOY es lunes.
     */
    fun esLunesHoy(): Boolean {
        val calendario = Calendar.getInstance()
        return calendario.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY
    }

    /**
     * Genera el consolidado de la semana pasada si hoy es lunes.
     * Devuelve un JSON estructurado listo para que el frontend dibuje las gráficas.
     */
    fun procesarReporteSemanal(): String? {
        // 1. Obtener las fechas de los 7 días de la semana pasada (Lunes a Domingo)
        val fechasSemanaPasada = obtenerFechasSemanaPasada()

        var sumaTotalMilisegundos = 0L
        var totalAppsContadas = 0

        // Mapas para acumular tiempos por categoría y por aplicación individual
        val tiempoPorCategoria = mutableMapOf<Int, Long>()
        val tiempoPorApp = mutableMapOf<String, Long>()

        // 2. Leer los archivos JSON de cada uno de esos 7 días
        for (fecha in fechasSemanaPasada) {
            val archivoDia = File(carpetaReportes, "$fecha.json")
            if (archivoDia.exists()) {
                try {
                    val jsonArray = JSONArray(archivoDia.readText())
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val nombreApp = obj.getString("nombreApp")
                        val tiempo = obj.getLong("tiempoDeUso")
                        val idCategoria = obj.getInt("idCategoria")

                        // Acumular datos globales
                        sumaTotalMilisegundos += tiempo
                        totalAppsContadas++

                        // Acumular tiempo por app individual
                        tiempoPorApp[nombreApp] = (tiempoPorApp[nombreApp] ?: 0L) + tiempo

                        // Acumular tiempo por categoría
                        tiempoPorCategoria[idCategoria] = (tiempoPorCategoria[idCategoria] ?: 0L) + tiempo
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Si no se encontró ningún dato en toda la semana, cancelamos el reporte
        if (totalAppsContadas == 0) return null

        // 3. CÁLCULO DE PROMEDIOS SEMANALES
        val horasTotalesSemana = sumaTotalMilisegundos.toDouble() / (1000.0 * 60.0 * 60.0)
        val promedioHorasDiariasDispositivo = horasTotalesSemana / 7.0 // Promedio de uso diario general

        // 4. CONSTRUIR EL JSON DE SALIDA PARA EL FRONTEND
        try {
            val jsonResultado = JSONObject().apply {
                put("reporteSemanalGenerado", SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                put("promedioHorasDiariasTotal", promedioHorasDiariasDispositivo)
                put("tiempoTotalSemanaMilisegundos", sumaTotalMilisegundos)

                // Sección A: Ranking de Categorías más usadas
                val jsonCategorias = JSONArray()
                tiempoPorCategoria.entries.sortedByDescending { it.value }.forEach { entry ->
                    val itemCat = JSONObject().apply {
                        put("idCategoria", entry.key)
                        put("tiempoTotalHoras", entry.value.toDouble() / (1000.0 * 60.0 * 60.0))
                    }
                    jsonCategorias.put(itemCat)
                }
                put("rankingCategorias", jsonCategorias)

                // Sección B: Top Apps más usadas de toda la semana
                val jsonAppsTop = JSONArray()
                tiempoPorApp.entries.sortedByDescending { it.value }.take(5).forEach { entry ->
                    val itemApp = JSONObject().apply {
                        put("nombreApp", entry.key)
                        put("tiempoTotalMinutos", entry.value / (1000 * 60))
                    }
                    jsonAppsTop.put(itemApp)
                }
                put("top5AppsMasUsadas", jsonAppsTop)
            }

            return jsonResultado.toString(2) // Retorna el JSON ordenado e indentado

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Calcula los strings de fecha (AAAA-MM-DD) correspondientes a los 7 días de la semana anterior.
     */
    private fun obtenerFechasSemanaPasada(): List<String> {
        val listaFechas = mutableListOf<String>()
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val cal = Calendar.getInstance()
        // Retrocedemos a la semana pasada
        cal.add(Calendar.WEEK_OF_YEAR, -1)

        // Iteramos del Lunes (Día 2 en Android) al Domingo
        for (i in Calendar.MONDAY..Calendar.SATURDAY + 1) {
            cal.set(Calendar.DAY_OF_WEEK, i)
            listaFechas.add(formato.format(cal.time))
        }
        return listaFechas
    }
}