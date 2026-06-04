package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ManejadorJsonDiario(private val context: Context) {

    // Carpeta donde se guardarán todos los reportes diarios
    private val carpetaReportes = File(context.filesDir, "reportes_diarios").apply {
        if (!exists()) mkdirs() // Si la carpeta no existe, la crea automáticamente
    }

    /**
     * Helper para obtener la fecha de hoy en formato "AAAA-MM-DD" para usarlo como título
     */
    private fun obtenerFechaActualTexto(): String {
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formato.format(Date())
    }

    /**
     * 1. CREAR / GUARDAR DOCUMENTO JSON
     * Toma los datos del ClasificadorApps y los guarda en el archivo del día actual.
     */
    fun guardarReporteDelDia(listaApps: List<Aplicacion>) {
        val jsonArrayApps = JSONArray()

        // Agrupamos los datos de cada aplicación dentro del JSON
        for (app in listaApps) {
            val jsonApp = JSONObject().apply {
                put("nombreApp", app.nombreApp)
                put("tiempoDeUso", app.tiempoDeUso)
                put("idCategoria", app.idCategoria)
            }
            jsonArrayApps.put(jsonApp)
        }

        // El título del documento es la fecha actual: "2026-06-03.json"
        val nombreArchivo = "${obtenerFechaActualTexto()}.json"
        val archivoDestino = File(carpetaReportes, nombreArchivo)

        try {
            archivoDestino.writeText(jsonArrayApps.toString())
            println("BLUEROOM: Guardado con éxito en $nombreArchivo")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 2. LEER DOCUMENTO JSON DE UNA FECHA ESPECÍFICA
     * El frontend te puede pedir una fecha (ej: "2026-06-03") y este método le devuelve los datos.
     */
    fun leerReportePorFecha(fechaFormatKey: String): List<Aplicacion> {
        val listaApps = mutableListOf<Aplicacion>()
        val archivo = File(carpetaReportes, "$fechaFormatKey.json")

        // Si ese día no tiene registro, devolvemos la lista vacía de inmediato
        if (!archivo.exists()) return listaApps

        try {
            val contenidoTexto = archivo.readText()
            val jsonArray = JSONArray(contenidoTexto)

            for (i in 0 until jsonArray.length()) {
                val jsonObjeto = jsonArray.getJSONObject(i)

                val app = Aplicacion(
                    nombreApp = jsonObjeto.getString("nombreApp"),
                    tiempoDeUso = jsonObjeto.getLong("tiempoDeUso"),
                    fecha = 0L, // Ya no dependes de este Long porque el nombre del archivo es la fecha
                    idCategoria = jsonObjeto.getInt("idCategoria")
                )
                listaApps.add(app)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return listaApps
    }
}