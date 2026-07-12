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
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.OutDateStyle
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder
import com.kizitonwose.calendar.view.ViewContainer
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EventosActivity : AppCompatActivity() {

    private lateinit var manejadorEventos: ManejadorEventos
    private val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private lateinit var contenedorListaEventos: LinearLayout
    private lateinit var scrollViewEventos: android.widget.ScrollView
    private lateinit var etFecha: EditText
    private lateinit var etNombre: EditText
    private lateinit var etHora: EditText
    private lateinit var etDescripcion: EditText
    private lateinit var btnGuardar: Button
    private lateinit var tvTituloRegistro: TextView
    private lateinit var btnVerEventos: Button
    private lateinit var tvSubtituloEventos: TextView

    private var posicionEdicionActual: Int = -1
    private var fechaEdicionOriginal: String = ""
    private var idEventoEdicionActual: Long = -1

    private val requestPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "¡Permiso de notificaciones concedido!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Las notificaciones están desactivadas. No recibirás recordatorios.", Toast.LENGTH_LONG).show()
        }
    }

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        contenedorListaEventos = findViewById(R.id.contenedorListaEventos)
        scrollViewEventos = findViewById(R.id.scrollViewEventos)
        etFecha = findViewById(R.id.etFecha)
        etNombre = findViewById(R.id.etNombre)
        etHora = findViewById(R.id.etHora)
        etDescripcion = findViewById(R.id.etDescripcion)
        btnGuardar = findViewById(R.id.btnGuardarEvento)
        tvTituloRegistro = findViewById(R.id.tvTituloRegistro)
        btnVerEventos = findViewById(R.id.btnVerEventos)
        tvSubtituloEventos = findViewById(R.id.tvSubtituloEventos)

        // MANEJAR EDICIÓN DESDE CALENDARIO
        if (intent.hasExtra("EDITAR_EVENTO_FECHA")) {
            val fechaEdit = intent.getStringExtra("EDITAR_EVENTO_FECHA") ?: ""
            val posEdit = intent.getIntExtra("EDITAR_EVENTO_POSICION", -1)
            val nombreEdit = intent.getStringExtra("EDITAR_EVENTO_NOMBRE") ?: ""
            val horaEdit = intent.getStringExtra("EDITAR_EVENTO_HORA") ?: ""
            val descEdit = intent.getStringExtra("EDITAR_EVENTO_DESCRIPCION") ?: ""
            val idEdit = intent.getLongExtra("EDITAR_EVENTO_ID", -1L)

            if (posEdit != -1) {
                posicionEdicionActual = posEdit
                fechaEdicionOriginal = fechaEdit
                idEventoEdicionActual = idEdit
                etFecha.setText(fechaEdit)
                etNombre.setText(nombreEdit)
                etHora.setText(horaEdit)
                etDescripcion.setText(descEdit)
                btnGuardar.text = "Guardar cambios :D"
                tvTituloRegistro.text = "Editar evento"
            }
        }

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())
        etFecha.setText(fechaHoy)

        // --- CONFIGURACIÓN MINI CALENDARIO ---
        val miniCalendarOverlay = findViewById<View>(R.id.miniCalendarOverlayEventos)
        val miniCalendarView = findViewById<com.kizitonwose.calendar.view.CalendarView>(R.id.miniCalendarViewEventos)

        miniCalendarOverlay.setOnClickListener {
            startActivity(Intent(this, CalendarioActivity::class.java))
        }

        miniCalendarView.outDateStyle = OutDateStyle.EndOfGrid

        miniCalendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)
            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.textView.text = data.date.dayOfMonth.toString()
                if (data.position == DayPosition.MonthDate) {
                    container.textView.setTextColor(android.graphics.Color.BLACK)
                    
                    val dateString = data.date.format(formatter)
                    if (manejadorEventos.obtenerEventosPorFecha(dateString).isNotEmpty()) {
                        container.textView.setBackgroundResource(R.drawable.event_dot_indicator_mini)
                        container.textView.setTextColor(android.graphics.Color.WHITE)
                    } else {
                        container.textView.background = null
                    }
                } else {
                    container.textView.setTextColor(android.graphics.Color.GRAY)
                    container.textView.background = null
                }
            }
        }

        miniCalendarView.monthHeaderBinder = object : MonthHeaderFooterBinder<MonthHeaderViewContainer> {
            override fun create(view: View) = MonthHeaderViewContainer(view)
            override fun bind(container: MonthHeaderViewContainer, data: CalendarMonth) {
                val locale = Locale.getDefault()
                val monthName = data.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
                container.textView.text = "${monthName.substring(0, 1).uppercase(locale)}${monthName.substring(1)} ${data.yearMonth.year}"
            }
        }

        val currentMonth = YearMonth.now()
        val startMonth = currentMonth.minusMonths(12)
        val endMonth = currentMonth.plusMonths(12)
        miniCalendarView.setup(startMonth, endMonth, DayOfWeek.SUNDAY)
        miniCalendarView.scrollToMonth(currentMonth)

        // BOTÓN VER EVENTOS (TOGGLE)
        btnVerEventos.setOnClickListener {
            if (tvSubtituloEventos.visibility == View.VISIBLE) {
                tvSubtituloEventos.visibility = View.GONE
                contenedorListaEventos.removeAllViews()
            } else {
                tvSubtituloEventos.visibility = View.VISIBLE
                actualizarListaVisualDeEventos()
            }
        }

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

            val nuevoEvento = if (posicionEdicionActual != -1 && idEventoEdicionActual != -1L) {
                Evento(id = idEventoEdicionActual, nombre = nombreInput, descripcion = descripcionInput, hora = horaInput)
            } else {
                Evento(nombre = nombreInput, descripcion = descripcionInput, hora = horaInput)
            }
            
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

        ejecutarGuardado(fechaInput, nuevoEvento)
    }

    private inline fun <T> Iterable<T>.findIndexed(predicate: (Int, T) -> Boolean): Pair<Int, T>? {
        forEachIndexed { index, element ->
            if (predicate(index, element)) return index to element
        }
        return null
    }

    private fun ejecutarGuardado(fechaInput: String, nuevoEvento: Evento) {
        val exito: Boolean
        if (posicionEdicionActual == -1) {
            exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)
        } else {
            // Cancelamos la alarma anterior antes de actualizar o re-guardar
            val listaAnterior = manejadorEventos.obtenerEventosPorFecha(fechaEdicionOriginal)
            if (posicionEdicionActual in listaAnterior.indices) {
                HelperAlarmas.cancelarAlarma(this, listaAnterior[posicionEdicionActual])
            }

            if (fechaInput != fechaEdicionOriginal) {
                manejadorEventos.eliminarEvento(fechaEdicionOriginal, posicionEdicionActual)
                exito = manejadorEventos.guardarEvento(fechaInput, nuevoEvento)
            } else {
                exito = manejadorEventos.actualizarEvento(fechaInput, posicionEdicionActual, nuevoEvento)
            }
        }

        if (exito) {
            HelperAlarmas.programarAlarma(this, fechaInput, nuevoEvento)
            val mensaje = if (posicionEdicionActual == -1) "¡Evento agregado!" else "Edición guardada con éxito"
            Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()

            if (intent.getBooleanExtra("ORIGEN_CALENDARIO", false)) {
                finish()
                return
            }

            actualizarListaVisualDeEventos()

            etNombre.text.clear()
            etHora.text.clear()
            etDescripcion.text.clear()
            
            posicionEdicionActual = -1
            fechaEdicionOriginal = ""
            idEventoEdicionActual = -1
            btnGuardar.text = "Guardar Evento :)"
            tvTituloRegistro.text = "Registrar Nuevo Evento"
        } else {
            Toast.makeText(this, "Error al procesar el evento", Toast.LENGTH_SHORT).show()
        }
        btnGuardar.isEnabled = true
    }

    private fun actualizarListaVisualDeEventos() {
        contenedorListaEventos.removeAllViews()
        
        if (tvSubtituloEventos.visibility == View.GONE) return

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

        val fechasOrdenadas = mapaEventos.keys.sorted()
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())

        for (fecha in fechasOrdenadas) {
            val listaEventos = mapaEventos[fecha] ?: continue

            val tvTituloFecha = TextView(this).apply {
                text = if (fecha == fechaHoy) "Eventos programados para hoy:" else "Eventos programados para $fecha:"
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 24, 0, 8)
                setTextColor(android.graphics.Color.BLACK)
            }
            contenedorListaEventos.addView(tvTituloFecha)

            listaEventos.forEachIndexed { index, evento ->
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
                            idEventoEdicionActual = evento.id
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
                                // Cancelamos la alarma antes de borrar el registro
                                HelperAlarmas.cancelarAlarma(this@EventosActivity, evento)
                                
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

    class DayViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.calendarDayText)
    }

    class MonthHeaderViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.headerText)
    }
}
