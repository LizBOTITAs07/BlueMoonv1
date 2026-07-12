package com.example.blueroomv1

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ListaAppsActivity : AppCompatActivity() {

    private lateinit var manejadorJsonDiario: ManejadorJsonDiario
    private lateinit var contenedorListaApps: LinearLayout
    private lateinit var gestorTemporizadores: GestorTemporizadores

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_apps)

        manejadorJsonDiario = ManejadorJsonDiario(this)
        gestorTemporizadores = GestorTemporizadores(this)
        contenedorListaApps = findViewById(R.id.contenedorListaApps)

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = formatoFecha.format(Date())

        cargarListaUsoApps(fechaHoy)
    }

    private fun cargarListaUsoApps(fecha: String) {
        contenedorListaApps.removeAllViews()

        val listaApps: List<Aplicacion> = manejadorJsonDiario.leerReportePorFecha(fecha)



        val listaFiltrada = listaApps.filter { app ->
            app.idCategoria != ClasificadorApps.CATEGORIA_OTROS && app.packageName != this.packageName
        }

        // Si después de filtrar no quedan apps penalizables, mostramos un mensaje aclaratorio
        if (listaFiltrada.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "No se encontraron aplicaciones clasificadas (Redes, Entretenimiento o Videojuegos) con uso hoy."
                textSize = 14f
                setPadding(10, 30, 10, 0)
                gravity = android.view.Gravity.CENTER
                setTextColor(android.graphics.Color.GRAY)
            }
            contenedorListaApps.addView(tvVacio)
            return
        }

        // 2. ORDENADO: Ordenamos de mayor a menor tiempo de uso las apps que sí se pueden limitar
        val listaOrdenada = listaFiltrada.sortedByDescending { it.tiempoDeUso }

        for ((index, app) in listaOrdenada.withIndex()) {
            val totalMinutos = app.tiempoDeUso / (1000 * 60)
            val horas = totalMinutos / 60
            val minutosRestantes = totalMinutos % 60

            val nombreAMostrar = obtenerNombreLegible(app)

            val tiempoFormateado = if (horas > 0) {
                "${horas}h ${minutosRestantes}m"
            } else {
                "${minutosRestantes} min"
            }

            // Colores intercalados para los recuadros
            val colorFondo = if (index % 2 == 0) "#5396CF" else "#2A7ABF"

            // Contenedor horizontal para agrupar los textos y el botón lado a lado
            val contenedorFila = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(25, 30, 25, 30)
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 10, 0, 10)
                }
                // Aplicamos el color de fondo intercalado y esquinas redondeadas para que parezca un "recuadro"
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.parseColor(colorFondo))
                    cornerRadius = 20f
                }
            }

            // Información de la app
            val tvAppFila = TextView(this).apply {
                text = "• $nombreAMostrar\n  Uso: $tiempoFormateado"
                textSize = 16f
                setTextColor(android.graphics.Color.WHITE) // Blanco para contraste con fondo azul
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            // Botón para asignar el temporizador
            val btnTemporizador = MaterialButton(this).apply {
                text = "Límite"
                textSize = 12f
                // Estilo similar a DiarioActivity
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                setTextColor(android.graphics.Color.WHITE)
                cornerRadius = 25

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                setOnClickListener {
                    val relojDialogo = TimePickerDialog(
                        this@ListaAppsActivity,
                        { _, horaSeleccionada, minutoSeleccionado ->

                            // Guardamos el límite de tiempo de forma segura mediante su PackageName
                            val exito = gestorTemporizadores.guardarLimiteDeTiempo(
                                packageNameApp = app.packageName,
                                horas = horaSeleccionada,
                                minutos = minutoSeleccionado
                            )

                            if (exito) {
                                Toast.makeText(
                                    this@ListaAppsActivity,
                                    "Temporizador asignado a ${app.nombreApp}: ${horaSeleccionada}h y ${minutoSeleccionado}m",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(this@ListaAppsActivity, "Error al guardar el límite", Toast.LENGTH_SHORT).show()
                            }
                        },
                        0,
                        0,
                        true
                    )
                    relojDialogo.setTitle("Límite para ${app.nombreApp}")
                    relojDialogo.show()
                }
            }

            contenedorFila.addView(tvAppFila)
            contenedorFila.addView(btnTemporizador)
            contenedorListaApps.addView(contenedorFila)
        }
    }
    private fun obtenerNombreLegible(app: Aplicacion): String {
        // Si el nombre guardado no parece un nombre de paquete (no tiene puntos o es distinto al packageName), lo usamos
        if (!app.nombreApp.contains(".") || app.nombreApp != app.packageName) {
            return app.nombreApp
        }

        // Si es un paquete, intentamos obtener el nombre real desde el sistema
        return try {
            val info = packageManager.getApplicationInfo(app.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            // Fallback: Limpieza manual del paquete (ej: com.whatsapp -> Whatsapp)
            app.packageName.split(".")
                .lastOrNull { it != "android" && it != "app" }
                ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                ?: app.nombreApp
        }
    }
}
