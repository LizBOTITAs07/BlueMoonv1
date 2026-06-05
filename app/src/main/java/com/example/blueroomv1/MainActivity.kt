package com.example.blueroomv1

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // Margenes
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Verificamos el permiso especial de estadísticas de uso
        if (tienePermisoDeUso()) {
            ejecutarPipelineBackend()
        } else {
            // Si no tiene el permiso, le avisamos y lo mandamos a los Ajustes de Android
            Toast.makeText(this, "Por favor, activa el acceso de uso para BlueMoom", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            startActivity(intent)
        }
    }

    /**
     * Funcion para verificar si el usuario ya otorgó el permiso PACKAGE_USAGE_STATS
     */
    private fun tienePermisoDeUso(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.noteOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * (Recupera datos, los clasifica y crea el documento JSON)
     */
    private fun ejecutarPipelineBackend() {
        try {
            // 1. Obtener la recolección del teléfono
            val gestorUso = GestorUso(this)
            val usoCrudo = gestorUso.obtenerUsoAppsDelDia()

            // 2. Clasificar los datos (Redes, Entretenimiento, Otros)
            val clasificador = ClasificadorApps(this)
            val appsEtiquetadas = clasificador.clasificarListaApps(usoCrudo, System.currentTimeMillis())

            // 3. Crear el documento JSON titulado con la fecha de hoy
            val manejadorJson = ManejadorJsonDiario(this)
            manejadorJson.guardarReporteDelDia(appsEtiquetadas)

            // 4. NUEVO: Crear el reporte de promedios consolidado
            manejadorJson.crearReporteDiarioConsolidado(appsEtiquetadas)


            // === INICIO DE BLOQUE EMERGENTE: BORRAR DESPUÉS DE LA MINUTA ===
            // Formateamos la fecha de hoy para poder leer el archivo exacto que se acaba de guardar
            val fechaHoyTexto = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            val resumenHoy = manejadorJson.leerReporteConsolidadoPorFecha(fechaHoyTexto)

            if (resumenHoy != null) {
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Validación de Backend (Minuta)")
                    .setMessage(
                        "¡Archivos JSON creados con éxito!\n\n" +
                                "• Total de apps en el JSON: ${resumenHoy["totalApps"]}\n" +
                                "• Promedio calculado: ${String.format("%.2f", resumenHoy["promedioHoras"])} horas/app\n" +
                                "• Tiempo de uso total: ${resumenHoy["tiempoTotalMs"]} ms\n\n" +
                                "Ruta: /data/user/0/$packageName/files/reportes_diarios/"
                    )
                    .setPositiveButton("Copiar Evidencia", null)
                    .show()
            }
            // === FIN DE BLOQUE EMERGENTE: BORRAR DESPUÉS DE LA MINUTA ===


            Toast.makeText(this, "¡Documento JSON diario creado con éxito!", Toast.LENGTH_SHORT).show()
            // ... (Código anterior de tu MainActivity dentro del try { ... })

            val manejadorJson = ManejadorJsonDiario(this)
            manejadorJson.guardarReporteDelDia(appsEtiquetadas)
            manejadorJson.crearReporteDiarioConsolidado(appsEtiquetadas)

// ==========================================
// NUEVO: PROCESADOR SEMANAL AUTOMÁTICO
// ==========================================
            val analizadorSemanal = AnalizadorSemanal(this)

            if (analizadorSemanal.esLunesHoy()) {
                val jsonSemanalFormat = analizadorSemanal.procesarReporteSemanal()

                if (jsonSemanalFormat != null) {
                    // Log para tu Minuta Técnica de los lunes
                    android.util.Log.d("BLUEROOM_SEMANAL", "¡Es Lunes! Reporte semanal calculado:\n$jsonSemanalFormat")

                    // Guardamos el reporte final de la semana en la memoria
                    val archivoSemanal = File(filesDir, "reportes_diarios/REPORTE_SEMANAL.json")
                    archivoSemanal.writeText(jsonSemanalFormat)
                }
            } else {
                android.util.Log.d("BLUEROOM_SEMANAL", "Hoy no es lunes, se omite el procesamiento semanal.")
            }

// ... (Continúa tu Toast de éxito normal)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error en el backend: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Si el usuario sale a Ajustes a activar el permiso y regresa a la app,
     * este metodo lo detecta de inmediato y procesa los datos sin tener que reiniciar la app.
     */
    override fun onResume() {
        super.onResume()
        if (tienePermisoDeUso()) {
            ejecutarPipelineBackend()
        }
    }
}