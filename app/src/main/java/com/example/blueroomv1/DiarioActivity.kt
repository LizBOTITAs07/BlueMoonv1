package com.example.blueroomv1

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiarioActivity : AppCompatActivity() {

    private lateinit var etEntradaDiario: EditText
    private lateinit var btnGuardarDiario: Button
    private lateinit var btnVerAnteriores: Button
    private lateinit var tvSubtituloHistorial: TextView
    private lateinit var contenedorDinamicoDiario: LinearLayout

    // Directorio personalizado dentro de la app para no mezclar con los JSON
    private lateinit var directorioDiario: File

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diario)

        etEntradaDiario = findViewById(R.id.etEntradaDiario)
        btnGuardarDiario = findViewById(R.id.btnGuardarDiario)
        btnVerAnteriores = findViewById(R.id.btnVerAnteriores)
        tvSubtituloHistorial = findViewById(R.id.tvSubtituloHistorial)
        contenedorDinamicoDiario = findViewById(R.id.contenedorDinamicoDiario)

        // Permitir scroll dentro del EditText cuando está dentro de un ScrollView
        etEntradaDiario.setOnTouchListener { v, event ->
            if (v.hasFocus()) {
                v.parent.requestDisallowInterceptTouchEvent(true)
                if ((event.action and MotionEvent.ACTION_MASK) == MotionEvent.ACTION_UP) {
                    v.parent.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        // Inicializamos la ruta interna de almacenamiento: "files/diario_notas"
        directorioDiario = File(filesDir, "diario_notas")
        if (!directorioDiario.exists()) {
            directorioDiario.mkdirs()
        }

        // ACCIÓN: Guardar el archivo de texto diario
        btnGuardarDiario.setOnClickListener {
            guardarTextoDelDia()
        }

        // ACCIÓN: Mostrar la lista de archivos guardados
        btnVerAnteriores.setOnClickListener {
            if (tvSubtituloHistorial.visibility == View.VISIBLE) {
                // Si ya es visible, lo ocultamos (toggle off)
                tvSubtituloHistorial.visibility = View.GONE
                contenedorDinamicoDiario.removeAllViews()
            } else {
                // Si está oculto, lo mostramos
                mostrarListaArchivos()
            }
        }
    }

    private fun guardarTextoDelDia() {
        val textoComentario = etEntradaDiario.text.toString().trim()

        if (textoComentario.isEmpty()) {
            Toast.makeText(this, "Por favor, escribe algo antes de guardar", Toast.LENGTH_SHORT).show()
            return
        }

        // Obtenemos la fecha de hoy para el título (ej: 2026-06-14.txt)
        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val nombreArchivo = "${formatoFecha.format(Date())}.txt"
        val archivoTxt = File(directorioDiario, nombreArchivo)

        try {
            // Guardamos (o sobreescribimos si el usuario añade más texto el mismo día)
            archivoTxt.writeText(textoComentario)
            Toast.makeText(this, "Entrada guardada con éxito como: $nombreArchivo", Toast.LENGTH_LONG).show()
            etEntradaDiario.text.clear()

            // Ocultamos secciones de lectura previas para limpiar la interfaz
            tvSubtituloHistorial.visibility = View.GONE
            contenedorDinamicoDiario.removeAllViews()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al guardar el archivo: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarListaArchivos() {
        contenedorDinamicoDiario.removeAllViews()
        tvSubtituloHistorial.text = "Selecciona un archivo para leer:"
        tvSubtituloHistorial.setTextColor(android.graphics.Color.parseColor("#5396CF"))
        tvSubtituloHistorial.visibility = View.VISIBLE

        // Filtramos para leer únicamente archivos con extensión .txt
        val listaArchivos = directorioDiario.listFiles { archivo -> archivo.extension == "txt" }

        if (listaArchivos.isNullOrEmpty()) {
            val tvMensajeVacio = TextView(this).apply {
                text = "no hay archivos"
                textSize = 16f
                setTextColor(android.graphics.Color.RED)
                setPadding(0, 10, 0, 0)
                gravity = android.view.Gravity.CENTER
            }
            contenedorDinamicoDiario.addView(tvMensajeVacio)
            return
        }

        // Ordenamos los archivos por nombre de forma descendente (los más recientes primero)
        val listaOrdenada = listaArchivos.sortedByDescending { it.name }

        for (archivo in listaOrdenada) {
            val btnArchivoFila = com.google.android.material.button.MaterialButton(this).apply {
                text = " ${archivo.name}"
                textSize = 14f
                setPadding(20, 10, 20, 10)
                // Estilo azul oscuro y texto blanco
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                setTextColor(android.graphics.Color.WHITE)
                cornerRadius = 25 // Ajuste para que sea redondeado

                // Configuración de márgenes para que no aparezcan pegados
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 5, 0, 5)
                layoutParams = params

                // Al pulsar un elemento de la lista, pasa al modo solo lectura
                setOnClickListener {
                    leerContenidoArchivo(archivo)
                }
            }
            contenedorDinamicoDiario.addView(btnArchivoFila)
        }
    }

    private fun leerContenidoArchivo(archivo: File) {
        contenedorDinamicoDiario.removeAllViews()
        tvSubtituloHistorial.text = " Lectura: ${archivo.name}"
        tvSubtituloHistorial.setTextColor(android.graphics.Color.parseColor("#5396CF"))

        try {
            val contenido = archivo.readText()

            // Vista de Texto de Solo Lectura
            val tvContenido = TextView(this).apply {
                text = contenido
                textSize = 16f
                setTextColor(android.graphics.Color.BLACK)
                setPadding(15, 15, 15, 15)
                setBackgroundColor(android.graphics.Color.parseColor("#F8FBFD"))
            }

            // Botón para regresar a la lista de archivos guardados
            val btnVolverALista = com.google.android.material.button.MaterialButton(this).apply {
                text = "Volver a la lista de archivos"
                textSize = 14f
                setPadding(20, 10, 20, 10)
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                setTextColor(android.graphics.Color.WHITE)
                cornerRadius = 25
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 15, 0, 0)
                    gravity = android.view.Gravity.CENTER_HORIZONTAL
                }
                setOnClickListener {
                    mostrarListaArchivos()
                }
            }

            contenedorDinamicoDiario.addView(tvContenido)
            contenedorDinamicoDiario.addView(btnVolverALista)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "No se pudo leer el archivo: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}