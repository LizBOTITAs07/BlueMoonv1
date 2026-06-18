package com.example.blueroomv1

import android.content.Context
import android.util.Log

class EvaluadorBloqueo(private val context: Context) {

    private val gestorTemporizadores = GestorTemporizadores(context)

    /**
     * Evalúa los consumos y gatilla alertas en consola si una app se pasa de su límite.
     */
    fun analizarTiemposYBloquear(listaAppsHoy: List<Aplicacion>) {
        for (app in listaAppsHoy) {
            // Consultamos usando la propiedad inequívoca del paquete
            val limiteMs = gestorTemporizadores.obtenerLimiteAppMs(app.packageName)

            if (limiteMs in 0..app.tiempoDeUso) {
                Log.w("BLUEROOM_EVALUADOR", "App excedida detectada en el pipeline: ${app.nombreApp}")
                // El ServicioMonitoreoBloqueo capturará este estado en su siguiente ciclo (máx 2s)
                // y pintará la ventana flotante de bloqueo sobre la pantalla de forma automática.
                break
            }
        }
    }
}