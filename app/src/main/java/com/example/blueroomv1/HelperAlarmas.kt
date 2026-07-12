package com.example.blueroomv1

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HelperAlarmas {

    fun programarAlarma(context: Context, fecha: String, evento: Evento) {
        try {
            val formatoCompleto = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val fechaDestino: Date? = formatoCompleto.parse("$fecha ${evento.hora}")

            if (fechaDestino != null) {
                val tiempoMilisegundos = fechaDestino.time

                if (tiempoMilisegundos < System.currentTimeMillis()) {
                    return
                }

                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

                val intent = Intent(context, ReceptorNotificacionEvento::class.java).apply {
                    putExtra("NOMBRE_EVENTO", evento.nombre)
                    putExtra("DESCRIPCION_EVENTO", evento.descripcion)
                    putExtra("ID_EVENTO", evento.id)
                }

                val idUnicoInt = (evento.id % Int.MAX_VALUE).toInt()

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    idUnicoInt,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    return
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, tiempoMilisegundos, pendingIntent)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, tiempoMilisegundos, pendingIntent)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelarAlarma(context: Context, evento: Evento) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReceptorNotificacionEvento::class.java)
            val idUnicoInt = (evento.id % Int.MAX_VALUE).toInt()
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                idUnicoInt,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}