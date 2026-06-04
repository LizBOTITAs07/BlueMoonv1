package com.example.blueroomv1

import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import java.util.Calendar

// Clase de datos temporal para transferir la información cruda
datainit class DatosUsoCrudo(
    val nombrePaquete: String,
    val tiempoEnPrimerPlano: Long
)

class GestorUso(private val context: Context) {

    /**
     * Obtiene las estadísticas de uso del sistema desde las 00:00 de hoy hasta ahora.
     */
    fun obtenerUsoAppsDelDia(): List<DatosUsoCrudo> {
        val listaDatosCrudos = mutableListOf<DatosUsoCrudo>()

        // Obtener el servicio del sistema
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        // Configurar el rango de tiempo: Desde el inicio del día de hoy
        val calendario = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tiempoInicio = calendario.timeInMillis
        val tiempoFin = System.currentTimeMillis()

        // Consultar las estadísticas al sistema operativo
        val estadisticas = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            tiempoInicio,
            tiempoFin
        )

        if (!estadisticas.isNullOrEmpty()) {
            for (stat in estadisticas) {
                // Filtramos aplicaciones que realmente tengan tiempo de uso registrado hoy
                if (stat.totalTimeInForeground > 0) {
                    listaDatosCrudos.add(
                        DatosUsoCrudo(
                            nombrePaquete = stat.packageName,
                            tiempoEnPrimerPlano = stat.totalTimeInForeground
                        )
                    )
                }
            }
        }

        return listaDatosCrudos
    }
}