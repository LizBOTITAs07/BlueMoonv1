package com.example.blueroomv1

import android.content.Context
import org.json.JSONObject
import java.io.File

class GestorTemporizadores(context: Context) {

    private val archivoLimites = File(context.filesDir, "temporizadores.json")

    /**
     * Valida los tiempos de entrada.
     * Devuelve 'true' si son correctos, 'false' si violan las reglas (24h / 60min).
     */
    fun validarTiempo(horas: Int, minutos: Int): Boolean {
        if (horas < 0 || horas > 24) return false
        if (minutos < 0 || minutos > 60) return false
        if (horas == 24 && minutos > 0) return false // No puede pasar de 24 horas exactas
        return true
    }

    /**
     *  Ahora explícitamente se llama guardarLimiteDeTiempo y recibe packageNameApp
     */
    fun guardarLimiteDeTiempo(packageNameApp: String, horas: Int, minutos: Int): Boolean {
        if (!validarTiempo(horas, minutos)) return false

        // Convertir todo a milisegundos
        val tiempoLimiteMs = ((horas * 60 * 60) + (minutos * 60)) * 1000L

        // Leer JSON existente o crear uno nuevo
        val json = if (archivoLimites.exists()) JSONObject(archivoLimites.readText()) else JSONObject()

        // Guardamos o actualizamos usando el paquete de la app como clave
        json.put(packageNameApp, tiempoLimiteMs)
        archivoLimites.writeText(json.toString())
        return true
    }

    /**
     * Devuelve el límite de la app usando su paquete de forma segura
     */
    fun obtenerLimiteAppMs(packageNameApp: String): Long {
        if (!archivoLimites.exists()) return -1L
        val json = JSONObject(archivoLimites.readText())
        return if (json.has(packageNameApp)) json.getLong(packageNameApp) else -1L
    }
}