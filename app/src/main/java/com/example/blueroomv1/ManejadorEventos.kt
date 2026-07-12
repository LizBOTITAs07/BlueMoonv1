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
        val contenido = if (archivoFecha.exists()) archivoFecha.readText() else ""
        
        val jsonArray = if (contenido.isNotEmpty()) {
            try {
                JSONArray(contenido)
            } catch (e: Exception) {
                JSONArray()
            }
        } else {
            JSONArray()
        }

        val jsonEvento = JSONObject().apply {
            put("id", evento.id)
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

        val contenido = archivoFecha.readText()
        if (contenido.isEmpty()) return listaEventos

        try {
            val jsonArray = JSONArray(contenido)
            for (i in 0 until jsonArray.length()) {
                val jsonObjeto = jsonArray.getJSONObject(i)
                val nombre = jsonObjeto.getString("nombre")
                val hora = jsonObjeto.getString("hora")
                val evento = Evento(
                    id = if (jsonObjeto.has("id")) jsonObjeto.getLong("id") else (nombre + hora).hashCode().toLong(),
                    nombre = nombre,
                    descripcion = if (jsonObjeto.has("descripcion")) jsonObjeto.getString("descripcion") else "",
                    hora = hora
                )
                listaEventos.add(evento)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return listaEventos
    }

    /**
     * NUEVO: Elimina un evento en una posición específica de una fecha.
     */
    fun eliminarEvento(fecha: String, posicion: Int): Boolean {
        val archivoFecha = File(carpetaEventos, "$fecha.json")
        if (!archivoFecha.exists()) return false

        return try {
            val jsonArray = JSONArray(archivoFecha.readText())
            if (posicion < 0 || posicion >= jsonArray.length()) return false

            val nuevoArray = JSONArray()
            for (i in 0 until jsonArray.length()) {
                if (i != posicion) {
                    nuevoArray.put(jsonArray.get(i))
                }
            }

            if (nuevoArray.length() == 0) {
                archivoFecha.delete()
            } else {
                archivoFecha.writeText(nuevoArray.toString(2))
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * NUEVO: Actualiza un evento en una posición específica.
     */
    fun actualizarEvento(fecha: String, posicion: Int, nuevoEvento: Evento): Boolean {
        val archivoFecha = File(carpetaEventos, "$fecha.json")
        if (!archivoFecha.exists()) return false

        return try {
            val jsonArray = JSONArray(archivoFecha.readText())
            if (posicion < 0 || posicion >= jsonArray.length()) return false

            val jsonEvento = JSONObject().apply {
                put("id", nuevoEvento.id)
                put("nombre", nuevoEvento.nombre)
                put("descripcion", nuevoEvento.descripcion)
                put("hora", nuevoEvento.hora)
            }

            jsonArray.put(posicion, jsonEvento)
            archivoFecha.writeText(jsonArray.toString(2))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * NUEVO: Lee todos los archivos JSON y devuelve un mapa de fecha a lista de eventos.
     */
    fun obtenerTodosLosEventos(): Map<String, List<Evento>> {
        val mapaEventos = mutableMapOf<String, List<Evento>>()
        val archivos = carpetaEventos.listFiles { _, name -> name.endsWith(".json") } ?: return mapaEventos

        for (archivo in archivos) {
            val fecha = archivo.nameWithoutExtension
            val eventos = obtenerEventosPorFecha(fecha)
            if (eventos.isNotEmpty()) {
                mapaEventos[fecha] = eventos
            }
        }
        return mapaEventos
    }
}