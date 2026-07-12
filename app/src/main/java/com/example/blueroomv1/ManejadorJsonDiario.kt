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

        // IMPRESIÓN PARA MINUTA: Encabezado con el gran total de apps detectadas
        android.util.Log.d("BLUEROOM_MINUTA", "=== REPORTE DE APLICACIONES TOTALES DETECTADAS: ${listaApps.size} apps ===")

        // Agrupamos los datos de cada aplicación dentro del JSON
        for (app in listaApps) {
            val jsonApp = JSONObject().apply {
                put("nombreApp", app.nombreApp)
                put("packageName", app.packageName)
                put("tiempoDeUso", app.tiempoDeUso)
                put("idCategoria", app.idCategoria)
            }
            jsonArrayApps.put(jsonApp)

            // IMPRESIÓN PARA MINUTA: Listado individual traduciendo milisegundos a minutos
            val minutosUso = app.tiempoDeUso / (1000 * 60)
            android.util.Log.d("BLUEROOM_MINUTA", "App: ${app.nombreApp} | Uso: $minutosUso min | Categoría ID: ${app.idCategoria}")
        }

        val nombreArchivo = "${obtenerFechaActualTexto()}.json"
        val archivoDestino = File(carpetaReportes, nombreArchivo)

        try {
            archivoDestino.writeText(jsonArrayApps.toString())

            // IMPRESIÓN PARA MINUTA: Muestra el JSON detallado estructurado en la consola
            android.util.Log.d("BLUEROOM_MINUTA", "Contenido JSON Detallado ($nombreArchivo):\n${jsonArrayApps.toString(2)}")
            android.util.Log.d("BLUEROOM_MINUTA", "==================================================================")

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 2. LEER DOCUMENTO JSON DE UNA FECHA ESPECÍFICA
     * El frontend te puede pedir una fecha (ej: "2026-06-05") y este método le devuelve los datos.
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
                val nombrePaquete = if (jsonObjeto.has("packageName")) jsonObjeto.getString("packageName") else jsonObjeto.getString("nombreApp")

                val app = Aplicacion(
                    nombreApp = jsonObjeto.getString("nombreApp"),
                    packageName = nombrePaquete,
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

    /**
     * 3. CREAR REPORTE DIARIO CON CONSOLIDADO Y PROMEDIOS
     * Toma la lista de apps del día, realiza los promedios matemáticos y guarda el JSON resumen.
     */
    fun crearReporteDiarioConsolidado(listaApps: List<Aplicacion>) {
        val totalApps = listaApps.size

        if (totalApps == 0) {
            guardarJsonConsolidado(0, 0L, 0.0)
            return
        }

        // A. Sumar el tiempo acumulado de todas las apps
        var sumaTiempoMilisegundos: Long = 0L
        for (app in listaApps) {
            sumaTiempoMilisegundos += app.tiempoDeUso
        }

        // B. Calcular el promedio de uso por app en formato HORAS
        val tiempoTotalEnHoras = sumaTiempoMilisegundos.toDouble() / (1000.0 * 60.0 * 60.0)
        val promedioHoras = tiempoTotalEnHoras / totalApps

        // C. Generar y almacenar el documento JSON resumen
        guardarJsonConsolidado(totalApps, sumaTiempoMilisegundos, promedioHoras)
    }

    /**
     * Helper secundario para formatear y guardar el archivo consolidado
     */
    private fun guardarJsonConsolidado(totalApps: Int, tiempoTotal: Long, promedio: Double) {
        val fechaHoy = obtenerFechaActualTexto()

        val jsonReporte = JSONObject().apply {
            put("fecha", fechaHoy)
            put("totalAppsRegistradas", totalApps)
            put("tiempoTotalMilisegundos", tiempoTotal)
            put("promedioHorasPorApp", promedio)
        }

        val nombreArchivo = "reporteDiario($fechaHoy).json"
        val archivoDestino = File(carpetaReportes, nombreArchivo)

        try {
            archivoDestino.writeText(jsonReporte.toString())

            // IMPRESIÓN PARA MINUTA: Envía a consola el resumen formateado
            android.util.Log.d("BLUEROOM_MINUTA", "Contenido Consolidado ($nombreArchivo):\n${jsonReporte.toString(2)}")

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 4. NUEVO: LEER REPORTE CONSOLIDADO DE PROMEDIOS
     * Extrae los datos guardados del reporte resumen y se los entrega al MainActivity en un mapa.
     */
    fun leerReporteConsolidadoPorFecha(fechaFormatKey: String): Map<String, Any>? {
        val archivo = File(carpetaReportes, "reporteDiario($fechaFormatKey).json")

        if (!archivo.exists()) return null

        return try {
            val json = JSONObject(archivo.readText())
            mapOf(
                "fecha" to json.getString("fecha"),
                "totalApps" to json.getInt("totalAppsRegistradas"),
                "tiempoTotalMs" to json.getLong("tiempoTotalMilisegundos"),
                "promedioHoras" to json.getDouble("promedioHorasPorApp")
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}