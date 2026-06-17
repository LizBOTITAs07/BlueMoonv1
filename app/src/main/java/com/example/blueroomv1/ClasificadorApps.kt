package com.example.blueroomv1

import android.content.Context
import android.content.pm.PackageManager

// Estructura final del objeto que requiere tu Blueroom para guardarse en el JSON
data class Aplicacion(
    val nombreApp: String,
    val packageName: String,
    val tiempoDeUso: Long,
    val fecha: Long, // Se conserva por estructura, aunque en el JSON el título es la fecha
    val idCategoria: Int
)

class ClasificadorApps(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    // Constantes para las categorías de bienestar digital
    companion object {
        const val CATEGORIA_OTROS = 0
        const val CATEGORIA_REDES_SOCIALES = 1
        const val CATEGORIA_ENTRETENIMIENTO = 2
        const val CATEGORIA_PRODUCTIVIDAD = 3
    }

    /**
     * Procesa la lista cruda del sistema, obtiene los nombres reales de las apps
     * y las clasifica en categorías.
     */
    fun clasificarListaApps(listaCruda: List<DatosUsoCrudo>, timestampFecha: Long): List<Aplicacion> {
        val listaProcesada = mutableListOf<Aplicacion>()

        for (itemCrudo in listaCruda) {
            // 1. Obtener el nombre legible de la aplicación (Ej: de "com.whatsapp" a "WhatsApp")
            val nombreLegible = obtenerNombreLegibleApp(itemCrudo.nombrePaquete)

            // 2. Determinar su categoría analizando su nombre de paquete
            val categoriaAsignada = asignarCategoria(itemCrudo.nombrePaquete)

            // 3. Crear el objeto Aplicacion definitivo
            val appProcesada = Aplicacion(
                nombreApp = nombreLegible,
                packageName = itemCrudo.nombrePaquete,
                tiempoDeUso = itemCrudo.tiempoEnPrimerPlano,
                fecha = timestampFecha,
                idCategoria = categoriaAsignada
            )

            listaProcesada.add(appProcesada)
        }

        // Devolvemos la lista ordenada de mayor a menor tiempo de uso para facilitarle el trabajo al frontend
        return listaProcesada.sortedByDescending { it.tiempoDeUso }
    }

    /**
     * Busca en el sistema el nombre de la app. Si no lo encuentra, deja el nombre del paquete.
     */
    private fun obtenerNombreLegibleApp(nombrePaquete: String): String {
        return try {
            val infoApp = packageManager.getApplicationInfo(nombrePaquete, 0)
            packageManager.getApplicationLabel(infoApp).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            nombrePaquete // Si la app se desinstaló o no se encuentra, muestra el paquete
        }
    }

    /**
     * Diccionario lógico básico para clasificar las aplicaciones.
     * Puedes expandir esta lista agregando más palabras clave según necesites.
     */
    private fun asignarCategoria(nombrePaquete: String): Int {
        val paqueteMinusculas = nombrePaquete.lowercase()

        return when {
            // Reglas para Redes Sociales
            paqueteMinusculas.contains("instagram") ||
                    paqueteMinusculas.contains("facebook") ||
                    paqueteMinusculas.contains("twitter") ||
                    paqueteMinusculas.contains("tiktok") ||
                    paqueteMinusculas.contains("whatsapp") -> CATEGORIA_REDES_SOCIALES

            // Reglas para Entretenimiento / Video / Juegos
            paqueteMinusculas.contains("youtube") ||
                    paqueteMinusculas.contains("netflix") ||
                    paqueteMinusculas.contains("spotify") ||
                    paqueteMinusculas.contains("twitch") ||
                    paqueteMinusculas.contains("gaming") -> CATEGORIA_ENTRETENIMIENTO

            // Reglas para Productividad / Estudio
            paqueteMinusculas.contains("chrome") ||
                    paqueteMinusculas.contains("gmail") ||
                    paqueteMinusculas.contains("android.apps.docs") || // Google Drive / Docs
                    paqueteMinusculas.contains("classroom") ||
                    paqueteMinusculas.contains("teams") -> CATEGORIA_PRODUCTIVIDAD

            // Si no coincide con ninguna, entra a la bolsa general
            else -> CATEGORIA_OTROS
        }
    }
}