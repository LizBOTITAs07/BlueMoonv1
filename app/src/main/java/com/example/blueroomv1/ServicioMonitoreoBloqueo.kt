package com.example.blueroomv1

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.io.File
import com.example.blueroomv1.Aplicacion
import java.util.Calendar

class ServicioMonitoreoBloqueo : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var gestorTemporizadores: GestorTemporizadores
    private lateinit var gestorUso: GestorUso

    // Intervalo de revisión en segundo plano: Cada 3 segundos (3000 ms)
    private val INTERVALO_REVISION = 3000L

    private val runnableMonitoreo = object : Runnable {
        override fun run() {
            verificarAppEnPrimerPlanoYBloquear()
            handler.postDelayed(this, INTERVALO_REVISION)
        }
    }

    override fun onCreate() {
        super.onCreate()
        gestorTemporizadores = GestorTemporizadores(this)
        gestorUso = GestorUso(this)

        // Android exige mostrar una notificación persistente para servicios de fondo
        startForeground(101, crearNotificacionPersistente())

        // Arrancamos el loop infinito de rastreo
        handler.post(runnableMonitoreo)
    }

    private fun verificarAppEnPrimerPlanoYBloquear() {
        val appActual = obtenerAppEnPrimerPlanoActual() ?: return

        // Saltamos el bloqueo si el usuario está dentro de nuestra propia app
        if (appActual == packageName) return

        // 1. Buscamos si la app en pantalla tiene un límite configurado
        val limiteMs = gestorTemporizadores.obtenerLimiteAppMs(appActual)
        if (limiteMs == -1L) return // No tiene restricciones

        // 2. LEER DIRECTAMENTE DEL MANEJADOR JSON (Garantiza el uso de tu modelo Aplicacion)
        val manejadorJson = ManejadorJsonDiario(this)

        // Obtenemos la fecha de hoy en formato AAAA-MM-DD para abrir el archivo correcto
        val formatoFecha = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val fechaHoyTexto = formatoFecha.format(java.util.Date())

        // Traemos la lista oficial de apps serializadas hoy
        val listaAppsHoy: List<Aplicacion> = manejadorJson.leerReportePorFecha(fechaHoyTexto)

        // Buscamos la app actual usando tu propiedad confirmada 'nombreApp'
        val datosAppActual = listaAppsHoy.firstOrNull { it.nombreApp == appActual }

        // 3. Evaluamos el límite usando la variable exacta 'tiempoDeUso'
        if (datosAppActual != null && datosAppActual.tiempoDeUso >= limiteMs) {
            android.util.Log.w("BLUEROOM_BLOQUEO", "¡Límite excedido! Bloqueando acceso a: $appActual")

            // Lanzamos la interfaz de bloqueo mapeada al MainActivity
            val intentBloqueo = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra("APP_BLOQUEADA_KEY", appActual)
            }
            startActivity(intentBloqueo)
        }
    }

    /**
     * Algoritmo de Backend Avanzado para capturar el nombre de paquete
     * de la aplicación que está activa en la pantalla del usuario en este milisegundo.
     */
    private fun obtenerAppEnPrimerPlanoActual(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val horaActual = System.currentTimeMillis()

        // Analizamos los eventos de pantalla de los últimos 30 segundos
        val eventos = usm.queryEvents(horaActual - 30000, horaActual)
        val eventoAux = UsageEvents.Event()
        var appUltima: String? = null

        while (eventos.hasNextEvent()) {
            eventos.getNextEvent(eventoAux)
            // ACTIVITY_RESUMED significa que la app pasó al frente de la pantalla
            if (eventoAux.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                appUltima = eventoAux.packageName
            }
        }
        return appUltima
    }

    private fun crearNotificacionPersistente(): Notification {
        val channelId = "bluemoon_background"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                channelId, "Monitoreo BlueMoon", NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(canal)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("BlueMoon está activo")
            .setContentText("Protegiendo tu bienestar digital en segundo plano.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(runnableMonitoreo) // Apagamos el motor al destruir
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}