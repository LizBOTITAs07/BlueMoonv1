package com.example.blueroomv1

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.CalendarMonth
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.OutDateStyle
import com.kizitonwose.calendar.view.CalendarView
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.MonthHeaderFooterBinder
import com.kizitonwose.calendar.view.ViewContainer
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class CalendarioActivity : AppCompatActivity() {

    private lateinit var manejadorEventos: ManejadorEventos
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private lateinit var calendarView: CalendarView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendario)

        manejadorEventos = ManejadorEventos(this)

        calendarView = findViewById(R.id.calendarView)
        val btnCerrar = findViewById<Button>(R.id.btnCerrarCalendario)

        btnCerrar.setOnClickListener { finish() }

        calendarView.outDateStyle = OutDateStyle.EndOfGrid

        calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)
            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.textView.text = data.date.dayOfMonth.toString()
                
                if (data.position == DayPosition.MonthDate) {
                    container.textView.setTextColor(Color.BLACK)
                    
                    val dateString = data.date.format(formatter)
                    val events = manejadorEventos.obtenerEventosPorFecha(dateString)
                    
                    if (events.isNotEmpty()) {
                        container.textView.setBackgroundResource(R.drawable.event_dot_indicator)
                        container.textView.setTextColor(Color.WHITE)
                    } else {
                        container.textView.background = null
                    }
                    
                    container.view.setOnClickListener {
                        if (events.isNotEmpty()) {
                            mostrarDialogoEventos(dateString, events)
                        }
                    }
                } else {
                    container.textView.setTextColor(Color.GRAY)
                    container.textView.background = null
                    container.view.setOnClickListener(null)
                }
            }
        }

        calendarView.monthHeaderBinder = object : MonthHeaderFooterBinder<MonthHeaderViewContainer> {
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
        calendarView.setup(startMonth, endMonth, java.time.DayOfWeek.SUNDAY)
        calendarView.scrollToMonth(currentMonth)
    }

    override fun onResume() {
        super.onResume()
        calendarView.notifyCalendarChanged()
    }

    private fun mostrarDialogoEventos(fecha: String, eventos: List<Evento>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_eventos_dia, null)
        val contenedor = dialogView.findViewById<LinearLayout>(R.id.contenedorEventosDialog)
        val tvTitulo = dialogView.findViewById<TextView>(R.id.tvTituloDialog)
        val btnCerrar = dialogView.findViewById<Button>(R.id.btnCerrarDialog)

        tvTitulo.text = "Eventos del $fecha"

        val dialog = MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
            .setView(dialogView)
            .create()

        btnCerrar.setOnClickListener { dialog.dismiss() }

        actualizarListaDialogo(fecha, eventos, contenedor, dialog)

        dialog.show()

        val window = dialog.window
        if (window != null) {
            val displayMetrics = resources.displayMetrics
            val width = (displayMetrics.widthPixels * 0.90).toInt()
            val height = (displayMetrics.heightPixels * 0.70).toInt()
            window.setLayout(width, height)
            window.setBackgroundDrawableResource(android.R.color.transparent)
        }
    }

    private fun actualizarListaDialogo(fecha: String, eventos: List<Evento>, contenedor: LinearLayout, dialog: AlertDialog) {
        contenedor.removeAllViews()

        if (eventos.isEmpty()) {
            dialog.dismiss()
            calendarView.notifyCalendarChanged()
            return
        }

        eventos.forEachIndexed { index, evento ->
            val colorFondo = if (index % 2 == 0) "#5396CF" else "#2A7ABF"

            val layoutFila = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 20, 20, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 10, 0, 15) }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(colorFondo))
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
                setTextColor(Color.BLACK)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvHoraMeta = TextView(this).apply {
                text = " ${evento.hora}"
                textSize = 14f
                setTextColor(Color.parseColor("#153F63"))
            }

            layoutEncabezado.addView(tvNombre)
            layoutEncabezado.addView(tvHoraMeta)
            layoutFila.addView(layoutEncabezado)

            if (evento.descripcion.isNotEmpty()) {
                val tvDescripcion = TextView(this).apply {
                    text = evento.descripcion
                    textSize = 14f
                    setTextColor(Color.BLACK)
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
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#153F63"))
                setTextColor(Color.WHITE)
                cornerRadius = 25
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 5 }
                setOnClickListener {
                    dialog.dismiss()
                    val intent = Intent(this@CalendarioActivity, EventosActivity::class.java).apply {
                        putExtra("EDITAR_EVENTO_FECHA", fecha)
                        putExtra("EDITAR_EVENTO_POSICION", index)
                        putExtra("EDITAR_EVENTO_NOMBRE", evento.nombre)
                        putExtra("EDITAR_EVENTO_HORA", evento.hora)
                        putExtra("EDITAR_EVENTO_DESCRIPCION", evento.descripcion)
                        putExtra("EDITAR_EVENTO_ID", evento.id)
                        putExtra("ORIGEN_CALENDARIO", true)
                    }
                    startActivity(intent)
                }
            }

            val btnEliminar = com.google.android.material.button.MaterialButton(this).apply {
                text = "Eliminar"
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#153F63"))
                setTextColor(Color.WHITE)
                cornerRadius = 25
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = 5 }
                setOnClickListener {
                    MaterialAlertDialogBuilder(this@CalendarioActivity, R.style.CustomAlertDialog)
                        .setTitle("Confirmación")
                        .setMessage("¿Esta seguro de querer eliminar el evento? ¡No podra recuperarlo!")
                        .setPositiveButton("Si") { _, _ ->
                            // Cancelamos la alarma antes de eliminar el registro
                            HelperAlarmas.cancelarAlarma(this@CalendarioActivity, evento)

                            if (manejadorEventos.eliminarEvento(fecha, index)) {
                                Toast.makeText(this@CalendarioActivity, "Evento eliminado", Toast.LENGTH_SHORT).show()
                                val nuevaLista = manejadorEventos.obtenerEventosPorFecha(fecha)
                                actualizarListaDialogo(fecha, nuevaLista, contenedor, dialog)
                                calendarView.notifyCalendarChanged()
                            }
                        }
                        .setNegativeButton("No", null)
                        .show()
                }
            }

            layoutBotonesAccion.addView(btnEditar)
            layoutBotonesAccion.addView(btnEliminar)
            layoutFila.addView(layoutBotonesAccion)
            contenedor.addView(layoutFila)
        }
    }

    class DayViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.calendarDayText)
    }

    class MonthHeaderViewContainer(view: View) : ViewContainer(view) {
        val textView = view.findViewById<TextView>(R.id.headerText)
    }
}
