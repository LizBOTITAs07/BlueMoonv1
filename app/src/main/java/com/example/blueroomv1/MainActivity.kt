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
import java.io.File

//Imports de las graficas
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry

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
        val btnIrAEventos = findViewById<android.widget.Button>(R.id.btnIrAEventos)
        btnIrAEventos.setOnClickListener {
            val intentEventos = Intent(this, EventosActivity::class.java)
            startActivity(intentEventos)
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
    //FUNCION PARA verificar si hay permisos para poner una pantalla
    private fun tienePermisoOverlay():Boolean{
        return if (android.os.Build.VERSION.SDK_INT>=android.os.Build.VERSION_CODES.M){
            android.provider.Settings.canDrawOverlays(this)
        }
        else{
            true
        }
    }

    fun solicitarPermisoOverlay(){
        if (!tienePermisoOverlay()){
            val intent=Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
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
            mostrarGraficaDiaria(appsEtiquetadas)

            // 3. Crear el documento JSON titulado con la fecha de hoy
            val manejadorJson = ManejadorJsonDiario(this)
            manejadorJson.guardarReporteDelDia(appsEtiquetadas)

            // 4. Crear el reporte de promedios consolidado
            manejadorJson.crearReporteDiarioConsolidado(appsEtiquetadas)




            Toast.makeText(this, "¡Documento JSON diario creado con éxito!", Toast.LENGTH_SHORT).show()


            val manejadorJson2 = ManejadorJsonDiario(this)
            manejadorJson2.guardarReporteDelDia(appsEtiquetadas)
            manejadorJson2.crearReporteDiarioConsolidado(appsEtiquetadas)

            if (!tienePermisoOverlay()){
                Toast.makeText(this,"Se requiere permiso de pantalla flotante",Toast.LENGTH_SHORT).show()
                solicitarPermisoOverlay()
            }
            else{
                val intentServicio=Intent(this, ServicioMonitoreoBloqueo::class.java)
                if (android.os.Build.VERSION.SDK_INT>=android.os.Build.VERSION_CODES.O){
                    startForegroundService(intentServicio)
                }else{
                    startService(intentServicio)
                }
                val evaluador =EvaluadorBloqueo(this)
                evaluador.analizarTiemposYBloquear(appsEtiquetadas)
            }


            //PROCESADOR SEMANAL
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

    private fun mostrarGraficaDiaria(listaApps: List<Aplicacion>) {

        var tiempoRedes = 0L
        var tiempoEntretenimiento = 0L
        var tiempoProductividad = 0L
        var tiempoOtros = 0L

        for (app in listaApps) {

            when (app.idCategoria) {

                ClasificadorApps.CATEGORIA_REDES_SOCIALES ->
                    tiempoRedes += app.tiempoDeUso

                ClasificadorApps.CATEGORIA_ENTRETENIMIENTO ->
                    tiempoEntretenimiento += app.tiempoDeUso

                ClasificadorApps.CATEGORIA_PRODUCTIVIDAD ->
                    tiempoProductividad += app.tiempoDeUso

                else ->
                    tiempoOtros += app.tiempoDeUso
            }
        }

        val entradas = arrayListOf<PieEntry>()

        if (tiempoRedes > 0)
            entradas.add(
                PieEntry(
                    (tiempoRedes / 3600000f),
                    "Redes"
                )
            )

        if (tiempoEntretenimiento > 0)
            entradas.add(
                PieEntry(
                    (tiempoEntretenimiento / 3600000f),
                    "Entretenimiento"
                )
            )

        if (tiempoProductividad > 0)
            entradas.add(
                PieEntry(
                    (tiempoProductividad / 3600000f),
                    "Productividad"
                )
            )

        if (tiempoOtros > 0)
            entradas.add(
                PieEntry(
                    (tiempoOtros / 3600000f),
                    "Otros"
                )
            )

        val dataSet = PieDataSet(
            entradas,
            "Uso por categoría"
        )

        val data = PieData(dataSet)

        val pieChart = findViewById<PieChart>(R.id.pieChart)

        pieChart.data = data

        pieChart.description.isEnabled = false

        pieChart.centerText = "Uso Diario"

        pieChart.animateY(1000)

        pieChart.invalidate()
    }
}