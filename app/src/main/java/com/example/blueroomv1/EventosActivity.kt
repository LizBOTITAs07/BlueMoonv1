package com.example.blueroomv1

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.example.blueroomv1.R

class EventosActivity : AppCompatActivity() {

    private lateinit var manejadorEventos: ManejadorEventos
    private lateinit var contenedorListaEventos: LinearLayout
    private lateinit var scrollViewEventos: android.widget.ScrollView
    private lateinit var etFecha: EditText
    private lateinit var etNombre: EditText
    private lateinit var etHora: EditText
    private lateinit var etDescripcion: EditText
    private lateinit var btnGuardar: Button
    private lateinit var tvTituloRegistro: TextView
    private var posicionEdicionActual: Int = -1
    private var fechaEdicionOriginal: String = ""

    private fun mostrarDialogoConfirmacion(onConfirm: () -> Unit) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
            .setTitle("Cambios sin guardar")
            .setMessage("Hay cambios sin guardar, ¿Seguro que quiere continuar?")
            .setPositiveButton("Si") { _, _ ->
                onConfirm()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onBackPressed() {
        // Obsoleto, pero mantenido para compatibilidad si es necesario.
        // La lógica real ahora está en onBackPressedDispatcher en onCreate.
        super.onBackPressed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_eventos)

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (posicionEdicionActual != -1) {
                    mostrarDialogoConfirmacion {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        manejadorEventos = ManejadorEventos(this)

        contenedorListaEventos = findViewById(R.id.contenedorListaEventos)
        scrollViewEventos = findViewById(R.id.scrollViewEventos)
        etFecha = findViewById(R.id.etFecha)
        etNombre = findViewById(R.id.etNombre)
        etHora = findViewById(R.id.etHora)
        etDescripcion = findViewById(R.id.etDescripcion)
        btnGuardar = findViewById(R.id.btnGuardarEvento)
        tvTituloRegistro = findViewById(R.id.tvTituloRegistro)

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())
        etFecha.setText(fechaHoy)

        // LISTENERS PARA SELECTORES (Reloj y Calendario)
        etFecha.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                val fechaSeleccionada = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day)
                etFecha.setText(fechaSeleccionada)
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        etHora.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                etHora.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        // Carga automática inicial de todos los eventos
        actualizarListaVisualDeEventos()

        btnGuardar.setOnClickListener {
            btnGuardar.isEnabled = false // Evitar clics múltiples durante el proceso
            val fechaInput = etFecha.text.toString().trim()
            val nombreInput = etNombre.text.toString().trim()
            val horaInput = etHora.text.toString().trim()
            val descripcionInput = etDescripcion.text.toString().trim()

            if (fechaInput.isEmpty() || nombreInput.isEmpty() || horaInput.isEmpty()) {
                Toast.makeText(this, "Por favor llena los campos obligatorios", Toast.LENGTH_SHORT).show()
                btnGuardar.isEnabled = true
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
                    btnGuardar.isEnabled = true
                    return@setOnClickListener
                }
            }

            val nuevoEvento = Evento(nombre = nombreInput, descripcion = descripcionInput, hora = horaInput)
            
            // VERIFICAR DUPLICADOS
            val listaEventosDia = manejadorEventos.obtenerEventosPorFecha(fechaInput)
            val eventoDuplicado = listaEventosDia.findIndexed { index, evento ->
                val esMismoEventoEnEdicion = posicionEdicionActual != -1 && 
                                            fechaInput == fechaEdicionOriginal && 
                                            index == posicionEdicionActual
                
                !esMismoEventoEnEdicion && evento.nombre.equals(nombreInput, ignoreCase = true)
            }

            if (eventoDuplicado != null) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
                    .setTitle("Evento duplicado")
                    .setMessage("Ya existe el evento ${eventoDuplicado.second.nombre} creado para las ${eventoDuplicado.second.hora} ¿Seguro que desea crear otro evento?")
                    .setPositiveButton("Si") { _, _ -> continuarValidacionesFecha(fechaInput, nuevoEvento) }
                    .setNegativeButton("No") { _, _ -> btnGuardar.isEnabled = true }
                    .show()
            } else {
                continuarValidacionesFecha(fechaInput, nuevoEvento)
            }
        }
    }

    /**
     * Paso intermedio para validar la fecha antes de guardar.
     */
    private fun continuarValidacionesFecha(fechaInput: String, nuevoEvento: Evento) {
        try {
            val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val fechaSeleccionada = formato.parse(fechaInput)
            val hoy = formato.parse(formato.format(Date()))

            if (fechaSeleccionada != null && hoy != null) {
                if (fechaSeleccionada.before(hoy)) {
                    // Caso 1: Fecha pasada
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
                        .setTitle("Fecha pasada")
                        .setMessage("Esta fecha ya paso, ¿Estas seguro de querer guardarla? No se le mandara ninguna notificacion")
                        .setPositiveButton("Si") { _, _ -> ejecutarGuardado(fechaInput, nuevoEvento) }
                        .setNegativeButton("No") { _, _ -> btnGuardar.isEnabled = true }
                        .show()
                    return
                } else {
                    val calUnAnio = Calendar.getInstance().apply { add(Calendar.YEAR, 1) }
                    if (fechaSeleccionada.after(calUnAnio.time)) {
                        // Caso 2: Fecha muy futura (> 1 año)
                        val diffMilis = fechaSeleccionada.time - hoy.time
                        val semanas = diffMilis / (1000 * 60 * 60 * 24 * 7)
                        
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
                            .setTitle("Fecha lejana")
                            .setMessage("Para esta fecha faltan $semanas semanas ¿Esta seguro de guardar el evento?")
                            .setPositiveButton("Si") { _, _ -> ejecutarGuardado(fechaInput, nuevoEvento) }
                            .setNegativeButton("No") { _, _ -> btnGuardar.isEnabled = true }
                            .show()
                        return
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Si no entra en validaciones de fecha, guarda normal
        ejecutarGuardado(fechaInput, nuevoEvento)
    }

    // Función auxiliar para encontrar índice y valor
    private inline fun <T> Iterable<T>.findIndexed(predicate: (Int, T) -> Boolean): Pair<Int, T>? {
        forEachIndexed { index, element ->
            if (predicate(index, element)) return index to element
        }
        return null
    }

    /**
     * Lógica central de guardado extraída para usarse desde los diálogos de confirmación.
     */
    private fun ejecutarGuardado(fechaInput: String, nuevoEvento: Evento) {
        val exito: Boolean
        if (posicionEdicionActual == -1) {
            exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)
        } else {
            if (fechaInput != fechaEdicionOriginal) {
                manejadorEventos.eliminarEvento(fechaEdicionOriginal, posicionEdicionActual)
                exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)
            } else {
                exito = manejadorEventos.actualizarEvento(fechaInput, posicionEdicionActual, nuevoEvento)
            }
        }

        if (exito) {
            programarAlarmaDeEvento(fechaInput, nuevoEvento.hora, nuevoEvento.nombre, nuevoEvento.descripcion)
            val mensaje = if (posicionEdicionActual == -1) "¡Evento agregado!" else "Edición guardada con éxito"
            Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()

            actualizarListaVisualDeEventos()

            etNombre.text.clear()
            etHora.text.clear()
            etDescripcion.text.clear()
            
            posicionEdicionActual = -1
            fechaEdicionOriginal = ""
            btnGuardar.text = "Guardar Evento :)"
            tvTituloRegistro.text = "Registrar Nuevo Evento"
        } else {
            Toast.makeText(this, "Error al procesar el evento", Toast.LENGTH_SHORT).show()
        }
        btnGuardar.isEnabled = true
    }

    /**
     * ACTUALIZADO: Lee todos los archivos y los muestra agrupados por fecha.
     */
    private fun actualizarListaVisualDeEventos() {
        contenedorListaEventos.removeAllViews()

        val mapaEventos = manejadorEventos.obtenerTodosLosEventos()

        if (mapaEventos.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "No hay eventos programados en ninguna fecha."
                textSize = 14f
                setPadding(0, 15, 0, 0)
                setTextColor(android.graphics.Color.GRAY)
                gravity = android.view.Gravity.CENTER
            }
            contenedorListaEventos.addView(tvVacio)
            return
        }

        // Ordenamos las fechas de forma cronológica
        val fechasOrdenadas = mapaEventos.keys.sorted()
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())

        for (fecha in fechasOrdenadas) {
            val listaEventos = mapaEventos[fecha] ?: continue

            // Título de la sección de fecha
            val tvTituloFecha = TextView(this).apply {
                text = if (fecha == fechaHoy) "Eventos programados para hoy:" else "Eventos programados para $fecha:"
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 24, 0, 8)
                setTextColor(android.graphics.Color.BLACK)
            }
            contenedorListaEventos.addView(tvTituloFecha)

            listaEventos.forEachIndexed { index, evento ->
                // Colores intercalados para los recuadros
                val colorFondo = if (index % 2 == 0) "#5396CF" else "#2A7ABF"

                val layoutFila = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(20, 20, 20, 20)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 10, 0, 15) }
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(android.graphics.Color.parseColor(colorFondo))
                        cornerRadius = 12f
                    }
                }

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
                    setTextColor(android.graphics.Color.parseColor("#153F63"))
                }

                layoutEncabezado.addView(tvNombre)
                layoutEncabezado.addView(tvHoraMeta)
                layoutFila.addView(layoutEncabezado)

                if (evento.descripcion.isNotEmpty()) {
                    val tvDescripcion = TextView(this).apply {
                        text = evento.descripcion
                        textSize = 14f
                        setTextColor(android.graphics.Color.BLACK)
                        setPadding(0, 8, 0, 0)
                    }
                    layoutFila.addView(tvDescripcion)
                }

                val layoutBotonesAccion = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 15, 0, 0) }
                }

                val btnEditar = com.google.android.material.button.MaterialButton(this).apply {
                    text = "Editar"
                    backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                    setTextColor(android.graphics.Color.WHITE)
                    cornerRadius = 25
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 5 }
                    setOnClickListener {
                        val accionEditar = {
                            posicionEdicionActual = index
                            fechaEdicionOriginal = fecha
                            etFecha.setText(fecha)
                            etNombre.setText(evento.nombre)
                            etHora.setText(evento.hora)
                            etDescripcion.setText(evento.descripcion)
                            btnGuardar.text = "Guardar cambios :D"
                            tvTituloRegistro.text = "Editar evento"
                            scrollViewEventos.smoothScrollTo(0, 0)
                        }

                        if (posicionEdicionActual != -1) {
                            mostrarDialogoConfirmacion {
                                accionEditar()
                            }
                        } else {
                            accionEditar()
                        }
                    }
                }

                val btnEliminar = com.google.android.material.button.MaterialButton(this).apply {
                    text = "Eliminar"
                    backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                    setTextColor(android.graphics.Color.WHITE)
                    cornerRadius = 25
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = 5 }
                    setOnClickListener {
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(this@EventosActivity, R.style.CustomAlertDialog)
                            .setTitle("Confirmación")
                            .setMessage("¿Esta seguro de querer eliminar el evento? ¡No podra recuperarlo!")
                            .setPositiveButton("Si") { _, _ ->
                                if (manejadorEventos.eliminarEvento(fecha, index)) {
                                    Toast.makeText(this@EventosActivity, "Evento eliminado", Toast.LENGTH_SHORT).show()
                                    actualizarListaVisualDeEventos()
                                } else {
                                    Toast.makeText(this@EventosActivity, "Cambio no posible de hacer por el momento", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .setNegativeButton("No", null)
                            .show()
                    }
                }

                layoutBotonesAccion.addView(btnEditar)
                layoutBotonesAccion.addView(btnEliminar)
                layoutFila.addView(layoutBotonesAccion)
                contenedorListaEventos.addView(layoutFila)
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