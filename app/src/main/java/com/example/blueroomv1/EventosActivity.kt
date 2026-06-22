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
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.blueroomv1.R

class EventosActivity : AppCompatActivity() {

    private lateinit var manejadorEventos: ManejadorEventos
    private lateinit var contenedorListaEventos: LinearLayout // Referencia al contenedor dinámico

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_eventos)

        manejadorEventos = ManejadorEventos(this)

        // Inicializamos el contenedor de la lista
        contenedorListaEventos = findViewById(R.id.contenedorListaEventos)

        val etFecha = findViewById<EditText>(R.id.etFecha)
        val etNombre = findViewById<EditText>(R.id.etNombre)
        val etHora = findViewById<EditText>(R.id.etHora)
        val etDescripcion = findViewById<EditText>(R.id.etDescripcion)
        val btnGuardar = findViewById<Button>(R.id.btnGuardarEvento)

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())
        etFecha.setText(fechaHoy)

        // Carga automática inicial de eventos guardados para el día actual
        actualizarListaVisualDeEventos(fechaHoy)

        btnGuardar.setOnClickListener {
            val fechaInput = etFecha.text.toString().trim()
            val nombreInput = etNombre.text.toString().trim()
            val horaInput = etHora.text.toString().trim()
            val descripcionInput = etDescripcion.text.toString().trim()

            if (fechaInput.isEmpty() || nombreInput.isEmpty() || horaInput.isEmpty()) {
                Toast.makeText(this, "Por favor llena los campos obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if (!alarmManager.canScheduleExactAlarms()) {
                    Toast.makeText(this, "Asigna el permiso de alarmas exactas para activar los recordatorios", Toast.LENGTH_LONG).show()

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

                // REFRESH: Volvemos a pintar la lista reflejando el nuevo cambio
                actualizarListaVisualDeEventos(fechaInput)

                etNombre.text.clear()
                etHora.text.clear()
                etDescripcion.text.clear()
            } else {
                Toast.makeText(this, "Error al escribir el evento", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * NUEVO: Lee el JSON mediante el manejador e inserta las filas dinámicamente en la vista.
     */
    private fun actualizarListaVisualDeEventos(fecha: String) {
        contenedorListaEventos.removeAllViews() // Limpiamos elementos antiguos antes de redibujar

        val listaEventos = manejadorEventos.obtenerEventosPorFecha(fecha)

        if (listaEventos.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "No hay eventos programados para esta fecha."
                textSize = 14f
                setPadding(0, 15, 0, 0)
                setTextColor(android.graphics.Color.GRAY)
            }
            contenedorListaEventos.addView(tvVacio)
            return
        }

        for (evento in listaEventos) {
            // Contenedor individual para cada tarjeta/fila de evento
            val layoutFila = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 20, 20, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 10, 0, 15)
                }
                // Fondo gris sutil redondeado nativo para simular una tarjeta
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.parseColor("#F5F5F5"))
                    cornerRadius = 12f
                }
            }

            // Nombre y Hora del evento alineados horizontalmente
            val layoutEncabezado = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val tvNombre = TextView(this).apply {
                text = evento.nombre
                textSize = 16f

                setTextColor(android.graphics.Color.BLACK)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvHoraMeta = TextView(this).apply {
                text = " ${evento.hora}"
                textSize = 14f

                setTextColor(android.graphics.Color.parseColor("#3F51B5")) // Azul temático
            }

            layoutEncabezado.addView(tvNombre)
            layoutEncabezado.addView(tvHoraMeta)
            layoutFila.addView(layoutEncabezado)

            // Si hay descripción, la agregamos abajo del encabezado de la tarjeta
            if (evento.descripcion.isNotEmpty()) {
                val tvDescripcion = TextView(this).apply {
                    text = evento.descripcion
                    textSize = 14f
                    setTextColor(android.graphics.Color.DKGRAY)
                    setPadding(0, 8, 0, 0)
                }
                layoutFila.addView(tvDescripcion)
            }

            // Agregamos la tarjeta completada al contenedor principal
            contenedorListaEventos.addView(layoutFila)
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
}