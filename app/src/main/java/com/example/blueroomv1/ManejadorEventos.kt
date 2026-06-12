package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ManejadorEventos(context: Context) {

    // Carpeta exclusiva para separar los JSON de eventos de los JSON de uso diario
    private val carpetaEventos = File(context.filesDir, "eventos_guardados").apply {
        if (!exists()) mkdirs()
    }

    /**
     * Guarda un evento en el JSON correspondiente a la fecha proporcionada (Formato: YYYY-MM-DD).
     * Si el archivo no existe, lo inicializa automáticamente.
     */
    fun guardarEvento(fecha: String, evento: Evento): Boolean {
        if (fecha.isEmpty() || evento.nombre.isEmpty() || evento.hora.isEmpty()) return false

        val archivoFecha = File(carpetaEventos, "$fecha.json")
        val jsonArray = if (archivoFecha.exists()) {
            try {
                JSONArray(archivoFecha.readText())
            } catch (e: Exception) {
                JSONArray() // En caso de archivo corrupto, resetea a un arreglo limpio
            }
        } else {
            JSONArray()
        }

        // Construimos el objeto JSON del nuevo evento
        val jsonEvento = JSONObject().apply {
            put("nombre", evento.nombre)
            put("descripcion", evento.descripcion)
            put("hora", evento.hora)
        }

        // Lo añadimos al arreglo (acumulativo)
        jsonArray.put(jsonEvento)

        // Escribimos de vuelta al almacenamiento del teléfono
        return try {
            archivoFecha.writeText(jsonArray.toString(2))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}