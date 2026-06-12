package com.example.blueroomv1

import android.content.Intent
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
                Toast.makeText(this, "¡Evento agregado!", Toast.LENGTH_LONG).show()
                etNombre.text.clear()
                etHora.text.clear()
                etDescripcion.text.clear()
            } else {
                Toast.makeText(this, "Error al escribir el evento", Toast.LENGTH_SHORT).show()
            }
        }

        // LÓGICA DE NAVEGACIÓN: Cambia a la pantalla secundaria usando un Intent
        btnIrAListaApps.setOnClickListener {
            val intent = Intent(this, ListaAppsActivity::class.java)
            startActivity(intent)
        }
    }
}