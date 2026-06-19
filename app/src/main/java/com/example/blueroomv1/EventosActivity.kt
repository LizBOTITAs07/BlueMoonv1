package com.example.blueroomv1

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Forzamos el import correcto de tus recursos para eliminar los errores en rojo de la 'R'
import com.example.blueroomv1.R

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

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        etFecha.setText(formatoFecha.format(Date()))

        btnGuardar.setOnClickListener {
            val fechaInput = etFecha.text.toString().trim()
            val nombreInput = etNombre.text.toString().trim()
            val horaInput = etHora.text.toString().trim()
            val descripcionInput = etDescripcion.text.toString().trim()

            if (fechaInput.isEmpty() || nombreInput.isEmpty() || horaInput.isEmpty()) {
                Toast.makeText(this, "Por favor llena los campos obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // CORRECCIÓN CRÍTICA DE SEGURIDAD (Android 13/14+): Verificación real del estado del permiso
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if (!alarmManager.canScheduleExactAlarms()) {
                    Toast.makeText(this, "Asigna el permiso de alarmas exactas para activar los recordatorios", Toast.LENGTH_LONG).show()

                    // Redirigir al usuario a la pantalla específica de configuración de Android
                    val intentPermiso = Intent().apply {
                        action = Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intentPermiso)
                    return@setOnClickListener
                }
            }

            val nuevoEvento = Evento(nombre = nombreInput, descripcion = descripcionInput, hora = horaInput)
            val exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)

            if (exito) {
                programarAlarmaDeEvento(fechaInput, horaInput, nombreInput, descripcionInput)
                Toast.makeText(this, "¡Evento agregado y notificación programada!", Toast.LENGTH_LONG).show()
                etNombre.text.clear()
                etHora.text.clear()
                etDescripcion.text.clear()
            } else {
                Toast.makeText(this, "Error al escribir el evento", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @androidx.annotation.RequiresPermission(android.Manifest.permission.SCHEDULE_EXACT_ALARM, conditional = true)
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

                val intent = Intent(this, ReceptorNotificacionEvento::class.java).apply {
                    putExtra("NOMBRE_EVENTO", nombre)
                    putExtra("DESCRIPCION_EVENTO", descripcion)
                }

                val idUnicoInt = (tiempoMilisegundos % Int.MAX_VALUE).toInt()

                val pendingIntent = PendingIntent.getBroadcast(
                    this,
                    idUnicoInt,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                // Verificación explícita agregada para complacer al compilador de APIs modernas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    return
                }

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