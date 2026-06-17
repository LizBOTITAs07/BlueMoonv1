package com.example.blueroomv1

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventosActivity : AppCompatActivity() {

    private lateinit var manejadorEventos: ManejadorEventos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_eventos)

        manejadorEventos = ManejadorEventos(this)

        val etFecha = findViewById<EditText>(R.id.etFecha)
        val etNombre = findViewById<EditText>(R.id.etNombre)
        val etHora = findViewById<EditText>(R.id.etHora)
        val etDescripcion = findViewById<EditText>(R.id.etDescripcion)
        val btnGuardar = findViewById<Button>(R.id.btnGuardarEvento)
        val btnIrAListaApps = findViewById<Button>(R.id.btnIrAListaApps)

        // Asignamos la fecha por defecto
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        etFecha.setText(formatoFecha.format(Date()))

        // Guardar el evento en el JSON
        btnGuardar.setOnClickListener {
            val fechaInput = etFecha.text.toString().trim()
            val nombreInput = etNombre.text.toString().trim()
            val horaInput = etHora.text.toString().trim()
            val descripcionInput = etDescripcion.text.toString().trim()

            if (fechaInput.isEmpty() || nombreInput.isEmpty() || horaInput.isEmpty()) {
                Toast.makeText(this, "Por favor llena los campos obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val nuevoEvento = Evento(nombre = nombreInput, descripcion = descripcionInput, hora = horaInput)
            val exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)

            if (exito) {
                // Programamos la alarma de fondo
                programarAlarmaDeEvento(fechaInput, horaInput, nombreInput, descripcionInput)

                Toast.makeText(this, "¡Evento agregado y notificación programada!", Toast.LENGTH_LONG).show()
                etNombre.text.clear()
                etHora.text.clear()
                etDescripcion.text.clear()
            } else {
                Toast.makeText(this, "Error al escribir el evento", Toast.LENGTH_SHORT).show()
            }
        }

        // LÓGICA DE NAVEGACIÓN: Cambia a la pantalla de lista de apps
        btnIrAListaApps.setOnClickListener {
            val intent = Intent(this, ListaAppsActivity::class.java)
            startActivity(intent)
        }
    }

    private fun programarAlarmaDeEvento(fecha: String, hora: String, nombre: String, descripcion: String) {
        try {
            val formatoCompleto = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val fechaDestino: Date? = formatoCompleto.parse("$fecha $hora")

            if (fechaDestino != null) {
                val tiempoMilisegundos = fechaDestino.time

                if (tiempoMilisegundos < System.currentTimeMillis()) {
                    return
                }

                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

                // CONTROL DE SEGURIDAD (Android 13/14+): Comprobar si tenemos permiso para alarmas exactas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (!alarmManager.canScheduleExactAlarms()) {
                        // Si no lo tiene, mandamos una advertencia sutil y programamos una alarma normal (inexacta) como salvavidas
                        val intentInexacto = Intent(this, ReceptorNotificacionEvento::class.java).apply {
                            putExtra("NOMBRE_EVENTO", nombre)
                            putExtra("DESCRIPCION_EVENTO", descripcion)
                        }
                        val pendingInexacto = PendingIntent.getBroadcast(
                            this, tiempoMilisegundos.toInt(), intentInexacto,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        alarmManager.set(AlarmManager.RTC_WAKEUP, tiempoMilisegundos, pendingInexacto)
                        return
                    }
                }

                val intent = Intent(this, ReceptorNotificacionEvento::class.java).apply {
                    putExtra("NOMBRE_EVENTO", nombre)
                    putExtra("DESCRIPCION_EVENTO", descripcion)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    this,
                    tiempoMilisegundos.toInt(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                // Programación exacta según la versión de Android
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        tiempoMilisegundos,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        tiempoMilisegundos,
                        pendingIntent
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}