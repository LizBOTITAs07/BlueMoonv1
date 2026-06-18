package com.example.blueroomv1

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ServicioMonitoreoBloqueo : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var gestorTemporizadores: GestorTemporizadores
    private val INTERVALO_REVISION = 2000L // Bajamos a 2 segundos para mayor velocidad de respuesta

    // Variables para el control de la ventana flotante (Overlay)
    private var windowManager: WindowManager? = null
    private var vistaBloqueoFlotante: View? = null
    private var appBloqueadaActual: String? = null

    private val runnableMonitoreo = object : Runnable {
        override fun run() {
            verificarAppEnPrimerPlanoYBloquear()
            handler.postDelayed(this, INTERVALO_REVISION)
        }
    }

    override fun onCreate() {
        super.onCreate()
        gestorTemporizadores = GestorTemporizadores(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        startForeground(101, crearNotificacionPersistente())
        handler.post(runnableMonitoreo)
    }

    private fun verificarAppEnPrimerPlanoYBloquear() {
        val paqueteActual = obtenerAppEnPrimerPlanoActual() ?: return

        // Si el usuario está en BlueMoon, quitamos cualquier bloqueo previo y permitimos navegar
        if (paqueteActual == packageName) {
            removerPantallaBloqueo()
            return
        }

        // 1. Instanciamos el manejador para leer los consumos guardados en tiempo real
        val manejadorJson = ManejadorJsonDiario(this)
        val fechaHoyTexto = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val listaAppsHoy: List<Aplicacion> = manejadorJson.leerReportePorFecha(fechaHoyTexto)

        // 2. Buscamos el registro del paquete en primer plano dentro del reporte
        val datosAppActual = listaAppsHoy.firstOrNull { it.packageName == paqueteActual } ?: return

        // 3. Consultamos si el paquete de la app tiene un límite de tiempo guardado
        val limiteMs = gestorTemporizadores.obtenerLimiteAppMs(paqueteActual)
        if (limiteMs == -1L) {
            // Si la app en pantalla ya no tiene límite activo, quitamos el bloqueo si existía
            if (appBloqueadaActual == paqueteActual) removerPantallaBloqueo()
            return
        }

        // 4. Evaluamos si el tiempo consumido superó o igualó el límite establecido
        if (datosAppActual.tiempoDeUso >= limiteMs) {
            // Mostramos la ventana flotante de bloqueo de inmediato
            mostrarPantallaBloqueo(paqueteActual, datosAppActual.nombreApp)
        } else {
            // Si el tiempo volvió a niveles normales, limpiamos el overlay
            if (appBloqueadaActual == paqueteActual) removerPantallaBloqueo()
        }
    }

    private fun mostrarPantallaBloqueo(packageNameApp: String, nombreVisibleApp: String) {
        // Evitamos inflar la pantalla de manera redundante si ya está bloqueando esa misma aplicación
        if (vistaBloqueoFlotante != null && appBloqueadaActual == packageNameApp) return

        handler.post {
            // Si había otra ventana de bloqueo de una app diferente, la limpiamos primero
            removerPantallaBloqueo()

            appBloqueadaActual = packageNameApp

            // Configurar las propiedades del Layout para que se dibuje encima de todo (Overlay)
            val tipoVentana = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                tipoVentana,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
            )

            // Inflamos el XML de bloqueo que diseñamos
            val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            vistaBloqueoFlotante = inflater.inflate(R.layout.layout_pantalla_bloqueo, null)

            // Personalizamos el texto con el nombre de la app bloqueada
            val tvMensaje = vistaBloqueoFlotante?.findViewById<TextView>(R.id.tvMensajeBloqueo)
            tvMensaje?.text = "Has alcanzado el límite diario configurado para:\n$nombreVisibleApp"

            // Configuramos el botón para rescatar al usuario y enviarlo a nuestra app principal
            val btnSalir = vistaBloqueoFlotante?.findViewById<Button>(R.id.btnRegresarBlueMoon)
            btnSalir?.setOnClickListener {
                removerPantallaBloqueo()
                val intentHome = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intentHome)
            }

            // Insertamos la vista de bloqueo directo en la pantalla del sistema operativo
            try {
                windowManager?.addView(vistaBloqueoFlotante, params)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun removerPantallaBloqueo() {
        if (vistaBloqueoFlotante != null) {
            try {
                windowManager?.removeView(vistaBloqueoFlotante)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            vistaBloqueoFlotante = null
            appBloqueadaActual = null
        }
    }

    private fun obtenerAppEnPrimerPlanoActual(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val horaActual = System.currentTimeMillis()
        val eventos = usm.queryEvents(horaActual - 15000, horaActual)
        val eventoAux = UsageEvents.Event()
        var appUltima: String? = null

        while (eventos.hasNextEvent()) {
            eventos.getNextEvent(eventoAux)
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
        removerPantallaBloqueo()
        handler.removeCallbacks(runnableMonitoreo)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}