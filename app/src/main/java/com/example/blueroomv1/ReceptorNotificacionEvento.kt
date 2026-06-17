package com.example.blueroomv1

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class ReceptorNotificacionEvento : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Extraemos los datos que guardamos al programar la alarma
        val nombreEvento = intent.getStringExtra("NOMBRE_EVENTO") ?: "Evento Programado"
        val descripcionEvento = intent.getStringExtra("DESCRIPCION_EVENTO") ?: "Es hora de tu evento."

        val idCanal = "CANAL_BLUEROOM_EVENTOS"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Creamos el canal de notificaciones (Requisito obligatorio a partir de Android 8.0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                idCanal,
                "Notificaciones de Eventos BlueRoom",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Canal destinado a las alertas de eventos diarios"
            }
            notificationManager.createNotificationChannel(canal)
        }

        // Construimos la notificación visual
        val notificacion = NotificationCompat.Builder(context, idCanal)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // Icono nativo de alarma temporal
            .setContentTitle("¡Es hora de tu evento!")
            .setContentText("$nombreEvento: $descripcionEvento")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true) // Se borra automáticamente cuando el usuario la toca
            .build()

        // Disparamos la notificación usando el tiempo actual como ID único
        notificationManager.notify(System.currentTimeMillis().toInt(), notificacion)
    }
}