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

    fun esLunesHoy(): Boolean {
        val calendario = Calendar.getInstance()
        return calendario.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY
    }

    fun procesarReporteSemanal(): String? {
        val fechasSemanaPasada = obtenerFechasSemanaPasada()

        var sumaTotalMilisegundos = 0L
        var totalAppsContadas = 0
        var diasConHistorialFisico = 0  // Contador de días reales encontrados

        val tiempoPorCategoria = mutableMapOf<Int, Long>()
        val tiempoPorApp = mutableMapOf<String, Long>()

        for (fecha in fechasSemanaPasada) {
            val archivoDia = File(carpetaReportes, "$fecha.json")
            if (archivoDia.exists()) {
                diasConHistorialFisico++ // Encontramos un día con datos
                try {
                    val jsonArray = JSONArray(archivoDia.readText())
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val nombreApp = obj.getString("nombreApp")
                        val tiempo = obj.getLong("tiempoDeUso")
                        val idCategoria = obj.getInt("idCategoria")

                        sumaTotalMilisegundos += tiempo
                        totalAppsContadas++

                        tiempoPorApp[nombreApp] = (tiempoPorApp[nombreApp] ?: 0L) + tiempo
                        tiempoPorCategoria[idCategoria] = (tiempoPorCategoria[idCategoria] ?: 0L) + tiempo
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Si la app es totalmente nueva y no hay ningún día registrado, salimos limpiamente
        if (diasConHistorialFisico == 0 || totalAppsContadas == 0) return null

        // Ajustamos el divisor matemáticamente según el historial disponible
        val horasTotalesSemana = sumaTotalMilisegundos.toDouble() / (1000.0 * 60.0 * 60.0)
        val promedioHorasDiariasDispositivo = horasTotalesSemana / diasConHistorialFisico

        try {
            val jsonResultado = JSONObject().apply {
                put("reporteSemanalGenerado", SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                put("diasEvaluadosAjustados", diasConHistorialFisico)
                put("promedioHorasDiariasTotal", promedioHorasDiariasDispositivo)
                put("tiempoTotalSemanaMilisegundos", sumaTotalMilisegundos)

                // Ranking de Categorías
                val jsonCategorias = JSONArray()
                tiempoPorCategoria.entries.sortedByDescending { it.value }.forEach { entry ->
                    val itemCat = JSONObject().apply {
                        put("idCategoria", entry.key)
                        put("tiempoTotalHoras", entry.value.toDouble() / (1000.0 * 60.0 * 60.0))
                    }
                    jsonCategorias.put(itemCat)
                }
                put("rankingCategorias", jsonCategorias)

                // Top 5 Apps más usadas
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

            return jsonResultado.toString(2)

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun obtenerFechasSemanaPasada(): List<String> {
        val listaFechas = mutableListOf<String>()
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()

        cal.add(Calendar.WEEK_OF_YEAR, -1)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        for (i in 1..7) {
            listaFechas.add(formato.format(cal.time))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return listaFechas
    }
}