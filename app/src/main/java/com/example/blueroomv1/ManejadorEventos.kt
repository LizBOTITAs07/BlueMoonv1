package com.example.blueroomv1

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ManejadorEventos(context: Context) {

    private val carpetaEventos = File(context.filesDir, "eventos_guardados").apply {
        if (!exists()) mkdirs()
    }

    fun guardarEvento(fecha: String, evento: Evento): Boolean {
        if (fecha.isEmpty() || evento.nombre.isEmpty() || evento.hora.isEmpty()) return false

        val archivoFecha = File(carpetaEventos, "$fecha.json")
        val jsonArray = if (archivoFecha.exists()) {
            try {
                JSONArray(archivoFecha.readText())
            } catch (e: Exception) {
                JSONArray()
            }
        } else {
            JSONArray()
        }

        val jsonEvento = JSONObject().apply {
            put("nombre", evento.nombre)
            put("descripcion", evento.descripcion)
            put("hora", evento.hora)
        }

        jsonArray.put(jsonEvento)

        return try {
            archivoFecha.writeText(jsonArray.toString(2))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * NUEVO: Lee el archivo JSON de una fecha específica y devuelve la lista de eventos guardados.
     */
    fun obtenerEventosPorFecha(fecha: String): List<Evento> {
        val listaEventos = mutableListOf<Evento>()
        val archivoFecha = File(carpetaEventos, "$fecha.json")

        if (!archivoFecha.exists()) return listaEventos

        try {
            val jsonArray = JSONArray(archivoFecha.readText())
            for (i in 0 until jsonArray.length()) {
                val jsonObjeto = jsonArray.getJSONObject(i)
                val evento = Evento(
                    nombre = jsonObjeto.getString("nombre"),
                    descripcion = if (jsonObjeto.has("descripcion")) jsonObjeto.getString("descripcion") else "",
                    hora = jsonObjeto.getString("hora")
                )
                listaEventos.add(evento)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return listaEventos
    }
}