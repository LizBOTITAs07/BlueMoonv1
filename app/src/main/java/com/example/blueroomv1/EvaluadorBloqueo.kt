package com.example.blueroomv1

import android.content.Context
import android.content.Intent
import android.widget.Toast

class EvaluadorBloqueo(private val context: Context) {

    private val gestorTemporizadores = GestorTemporizadores(context)

    /**
     * Compara los tiempos de uso actuales contra los temporizadores guardados.
     * Si una app superó su límite, dispara la acción protectora.
     */
    fun analizarTiemposYBloquear(listaAppsHoy: List<Aplicacion>) {
        for (app in listaAppsHoy) {
            val limiteMs = gestorTemporizadores.obtenerLimiteAppMs(app.nombreApp)

            // Si tiene un límite configurado (diferente a -1) y ya lo superó o igualó
            if (limiteMs in 0..app.tiempoDeUso) {

                //se dispara el bloqueo

                Toast.makeText(
                    context,
                    "Has superado el límite en: ${app.nombreApp}",
                    Toast.LENGTH_LONG
                ).show()

                // por hacer: Lanzar la interfaz de bloqueo
                /*
                val intentBloqueo = Intent(context, PantallaBloqueoActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra("APP_BLOQUEADA", app.nombreApp)
                }
                context.startActivity(intentBloqueo)
                */

                break // Detenemos el ciclo tras encontrar la primera app infractora
            }
        }
    }
}