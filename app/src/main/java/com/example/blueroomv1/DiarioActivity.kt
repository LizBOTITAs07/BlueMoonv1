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
    private lateinit var scrollViewDiario: android.widget.ScrollView

    // Directorio personalizado dentro de la app para no mezclar con los JSON
    private lateinit var directorioDiario: File

    // Referencia para saber si estamos editando un archivo existente
    private var archivoEdicionActual: File? = null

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

    private fun mostrarDialogoConflictoDiario(archivo: File, nuevoTexto: String) {
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 20)
        }

        val tvMensaje = TextView(this).apply {
            text = "¿Que le gustaria hacer con este texto?"
            textSize = 16f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 0, 0, 30)
            gravity = android.view.Gravity.CENTER
        }
        rootLayout.addView(tvMensaje)

        // Fila superior: Borrar y Añadir
        val layoutSuperior = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val btnBorrar = com.google.android.material.button.MaterialButton(this).apply {
            text = "Borrar"
            backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
            setTextColor(android.graphics.Color.WHITE)
            cornerRadius = 25
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 10
            }
        }

        val btnAnadir = com.google.android.material.button.MaterialButton(this).apply {
            text = "Añadir"
            backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
            setTextColor(android.graphics.Color.WHITE)
            cornerRadius = 25
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        layoutSuperior.addView(btnBorrar)
        layoutSuperior.addView(btnAnadir)
        rootLayout.addView(layoutSuperior)

        // Fila inferior: Sobreescribir (Ancho completo)
        val btnSobreescribir = com.google.android.material.button.MaterialButton(this).apply {
            text = "Sobreescribir"
            backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
            setTextColor(android.graphics.Color.WHITE)
            cornerRadius = 25
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 10
            }
        }
        rootLayout.addView(btnSobreescribir)

        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this, R.style.CustomAlertDialog)
            .setTitle("Entrada existente")
            .setView(rootLayout)
            .create()

        btnSobreescribir.setOnClickListener {
            try {
                archivo.writeText(nuevoTexto)
                Toast.makeText(this, "Entrada sobreescrita con éxito", Toast.LENGTH_SHORT).show()
                limpiarEstadoEdicion()
                dialog.dismiss()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al sobreescritir", Toast.LENGTH_SHORT).show()
            }
        }

        btnAnadir.setOnClickListener {
            try {
                val textoPrevio = archivo.readText()
                val textoFinal = if (textoPrevio.isNotEmpty()) "$textoPrevio\n\n$nuevoTexto" else nuevoTexto
                archivo.writeText(textoFinal)
                Toast.makeText(this, "Texto añadido a la entrada de hoy", Toast.LENGTH_SHORT).show()
                limpiarEstadoEdicion()
                dialog.dismiss()
            } catch (e: Exception) {
                Toast.makeText(this, "Error al añadir texto", Toast.LENGTH_SHORT).show()
            }
        }

        btnBorrar.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onBackPressed() {
        // Obsoleto, pero mantenido para compatibilidad si es necesario.
        // La lógica real ahora está en onBackPressedDispatcher en onCreate.
        super.onBackPressed()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diario)

        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (archivoEdicionActual != null) {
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

        etEntradaDiario = findViewById(R.id.etEntradaDiario)
        btnGuardarDiario = findViewById(R.id.btnGuardarDiario)
        btnVerAnteriores = findViewById(R.id.btnVerAnteriores)
        tvSubtituloHistorial = findViewById(R.id.tvSubtituloHistorial)
        contenedorDinamicoDiario = findViewById(R.id.contenedorDinamicoDiario)
        scrollViewDiario = findViewById(R.id.scrollViewDiario)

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

        // AUTO-ACTIVAR LISTA SI VIENE DEL MENÚ
        if (intent.getBooleanExtra("MOSTRAR_HISTORIAL", false)) {
            mostrarListaArchivos()
        }
    }

    private fun guardarTextoDelDia() {
        val textoComentario = etEntradaDiario.text.toString().trim()

        if (textoComentario.isEmpty()) {
            Toast.makeText(this, "Por favor, escribe algo antes de guardar", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            if (archivoEdicionActual != null) {
                // Estamos editando un archivo existente: guardamos cambios directamente
                archivoEdicionActual!!.writeText(textoComentario)
                Toast.makeText(this, "Cambios guardados con éxito", Toast.LENGTH_SHORT).show()
                limpiarEstadoEdicion()
            } else {
                // Es una nueva entrada
                val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val nombreArchivo = "${formatoFecha.format(Date())}.txt"
                val archivoTxt = File(directorioDiario, nombreArchivo)

                if (archivoTxt.exists()) {
                    // CONFLICTO: Ya existe una nota hoy, mostramos el diálogo personalizado
                    mostrarDialogoConflictoDiario(archivoTxt, textoComentario)
                } else {
                    // No existe, guardado normal
                    archivoTxt.writeText(textoComentario)
                    Toast.makeText(this, "Entrada guardada con éxito", Toast.LENGTH_LONG).show()
                    limpiarEstadoEdicion()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Cambio no posible de hacer por el momento", Toast.LENGTH_SHORT).show()
        }
    }

    private fun limpiarEstadoEdicion() {
        archivoEdicionActual = null
        etEntradaDiario.text.clear()
        btnGuardarDiario.text = "Guardar mi Diario"
        
        // Ocultamos secciones de lectura previas
        tvSubtituloHistorial.visibility = View.GONE
        contenedorDinamicoDiario.removeAllViews()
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
                text = " ${archivo.nameWithoutExtension}"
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
        tvSubtituloHistorial.text = " Lectura: ${archivo.nameWithoutExtension}"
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

            // Contenedor para botones Editar y Eliminar
            val layoutBotonesAccion = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 15, 0, 0) }
            }

            // BOTÓN EDITAR
            val btnEditar = com.google.android.material.button.MaterialButton(this).apply {
                text = "Editar"
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                setTextColor(android.graphics.Color.WHITE)
                cornerRadius = 25
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = 5 // mitad de los 10px de separación
                }
                setOnClickListener {
                    val accionEditar = {
                        try {
                            archivoEdicionActual = archivo
                            etEntradaDiario.setText(contenido)
                            btnGuardarDiario.text = "Guardar cambios"

                            // Scroll automático hacia arriba para que el usuario vea el EditText
                            scrollViewDiario.smoothScrollTo(0, 0)

                            // Limpiamos la vista de lectura para que no estorbe
                            contenedorDinamicoDiario.removeAllViews()
                            tvSubtituloHistorial.visibility = View.GONE
                        } catch (e: Exception) {
                            Toast.makeText(this@DiarioActivity, "Cambio no posible de hacer por el momento", Toast.LENGTH_SHORT).show()
                        }
                    }

                    if (archivoEdicionActual != null) {
                        mostrarDialogoConfirmacion {
                            accionEditar()
                        }
                    } else {
                        accionEditar()
                    }
                }
            }

            // BOTÓN ELIMINAR
            val btnEliminar = com.google.android.material.button.MaterialButton(this).apply {
                text = "Eliminar"
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#153F63"))
                setTextColor(android.graphics.Color.WHITE)
                cornerRadius = 25
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = 5 // mitad de los 10px de separación
                }
                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@DiarioActivity, R.style.CustomAlertDialog)
                        .setTitle("Confirmación")
                        .setMessage("¿Esta seguro de querer eliminar la entrada? ¡No podra recuperarla!")
                        .setPositiveButton("Si") { _, _ ->
                            try {
                                if (archivo.delete()) {
                                    Toast.makeText(this@DiarioActivity, "Entrada eliminada", Toast.LENGTH_SHORT).show()
                                    mostrarListaArchivos()
                                } else {
                                    throw Exception()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(this@DiarioActivity, "Cambio no posible de hacer por el momento", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .setNegativeButton("No") { _, _ ->
                            // Regresa al menú del diario (ya estamos en él, solo cerramos el diálogo)
                        }
                        .show()
                }
            }

            layoutBotonesAccion.addView(btnEditar)
            layoutBotonesAccion.addView(btnEliminar)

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
            contenedorDinamicoDiario.addView(layoutBotonesAccion)
            contenedorDinamicoDiario.addView(btnVolverALista)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "No se pudo leer el archivo: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}