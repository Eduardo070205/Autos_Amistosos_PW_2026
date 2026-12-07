package com.example.autos_amistosos_app.ui.panel

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.PanelApi
import com.example.autos_amistosos_app.data.model.panel.PanelResponse
import com.example.autos_amistosos_app.data.model.panel.PanelResponse.VentaPorMes
import com.example.autos_amistosos_app.data.model.panel.PanelResponse.VentaReciente
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.example.autos_amistosos_app.ui.ventas.FormVentasActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class PanelActivity : BaseActivity() {
    private var tvVehiculosDisponibles: TextView? = null
    private var tvVentasMes: TextView? = null
    private var tvClientesActivos: TextView? = null
    private var tvBadgeVehiculos: TextView? = null
    private var chartColumns: LinearLayout? = null
    private var chartMonths: LinearLayout? = null
    private var tvResumenVentas: TextView? = null
    private var tableVentasRecientes: TableLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_panel)
        configurarMenu()

        val tvSaludo = findViewById<TextView>(R.id.tvSaludo)
        val nombre = sesion.nombre()
        tvSaludo.setText(saludo() + (if (nombre.isEmpty()) "" else ", " + nombre))
        (findViewById<View?>(R.id.tvIniciales) as TextView).setText(sesion.iniciales())

        tvVehiculosDisponibles = findViewById<TextView>(R.id.tvVehiculosDisponibles)
        tvVentasMes = findViewById<TextView>(R.id.tvVentasMes)
        tvClientesActivos = findViewById<TextView>(R.id.tvClientesActivos)
        tvBadgeVehiculos = findViewById<TextView>(R.id.tvBadgeVehiculos)
        chartColumns = findViewById<LinearLayout>(R.id.chartColumns)
        chartMonths = findViewById<LinearLayout>(R.id.chartMonths)
        tvResumenVentas = findViewById<TextView>(R.id.tvResumenVentas)
        tableVentasRecientes = findViewById<TableLayout>(R.id.tableVentasRecientes)
        prepararGraficaCargando()
        mostrarMensajeTabla("Cargando ventas recientes…")

        findViewById<View?>(R.id.btnExportar)!!.setOnClickListener(View.OnClickListener { v: View? ->
            toast(
                "Exportar estará disponible próximamente."
            )
        })
        findViewById<View?>(R.id.btnRegistrarVenta)!!.setOnClickListener(View.OnClickListener { v: View? ->
            startActivity(
                Intent(this, FormVentasActivity::class.java)
            )
        })
    }

    override fun onResume() {
        super.onResume()
        cargarDatosPanel()
    }

    private fun cargarDatosPanel() {
        ApiClient.get(this).create(PanelApi::class.java).indicadores()
            .enqueue(object : Callback<PanelResponse?> {
                override fun onResponse(
                    call: Call<PanelResponse?>,
                    response: Response<PanelResponse?>
                ) {
                    if (isFinishing()) return
                    val cuerpo = response.body()
                    val datos = cuerpo?.datos
                    if (!response.isSuccessful() || cuerpo == null || !cuerpo.ok || datos == null) {
                        mostrarError(
                            if (cuerpo == null || cuerpo.mensaje == null)
                                "No se pudieron cargar los datos del panel."
                            else
                                cuerpo.mensaje
                        )
                        return
                    }

                    tvVehiculosDisponibles!!.setText(datos.vehiculosDisponibles.toString())
                    tvBadgeVehiculos!!.setText(datos.vehiculosDisponibles.toString())
                    tvVentasMes!!.setText(datos.ventasDelMes.toString())
                    tvClientesActivos!!.setText(datos.clientesActivos.toString())
                    dibujarGrafica(datos.ventasUltimosSeisMeses)
                    dibujarVentasRecientes(datos.ventasRecientes)
                }

                override fun onFailure(call: Call<PanelResponse?>, error: Throwable) {
                    if (!isFinishing()) mostrarError("No se pudo conectar con el servidor.")
                }
            })
    }

    private fun mostrarError(mensaje: String?) {
        tvVehiculosDisponibles!!.setText("—")
        tvBadgeVehiculos!!.setText("—")
        tvVentasMes!!.setText("—")
        tvClientesActivos!!.setText("—")
        tvResumenVentas!!.setText(mensaje)
        mostrarMensajeTabla("No se pudieron cargar las ventas recientes.")
        toast(mensaje)
    }

    private fun prepararGraficaCargando() {
        for (i in 0..<chartColumns!!.getChildCount()) {
            val columna = chartColumns!!.getChildAt(i) as LinearLayout
            (columna.getChildAt(0) as TextView).setText("—")
            val pista = columna.getChildAt(1) as LinearLayout
            pista.setWeightSum(100f)
            val parametrosVacio = pista.getChildAt(0).getLayoutParams() as LinearLayout.LayoutParams
            parametrosVacio.weight = 100f
            pista.getChildAt(0).setLayoutParams(parametrosVacio)
            val parametrosBarra = pista.getChildAt(1).getLayoutParams() as LinearLayout.LayoutParams
            parametrosBarra.weight = 0f
            pista.getChildAt(1).setLayoutParams(parametrosBarra)
            if (i < chartMonths!!.getChildCount()) (chartMonths!!.getChildAt(i) as TextView).setText(
                "—"
            )
        }
        tvResumenVentas!!.setText("Cargando unidades vendidas…")
    }

    private fun dibujarGrafica(meses: MutableList<VentaPorMes?>?) {
        if (meses == null || meses.isEmpty()) {
            tvResumenVentas!!.setText("No hay datos de ventas para mostrar.")
            return
        }

        var maximo = 0
        for (mes in meses) {
            if (mes != null) maximo = max(maximo, mes.unidades)
        }
        val escala = max(5, ((maximo + 4) / 5) * 5)
        (findViewById<View?>(R.id.tvChartMax) as TextView).setText(escala.toString())
        (findViewById<View?>(R.id.tvChartMid) as TextView).setText((escala / 2).toString())

        val cantidad = min(meses.size, chartColumns!!.getChildCount())
        var total = 0
        var mejorMes: VentaPorMes? = null
        val descripcion = StringBuilder("Unidades vendidas: ")
        for (i in 0..<cantidad) {
            val dato = meses.get(i)
            if (dato == null) continue
            total += dato.unidades
            if (dato.unidades > 0 && (mejorMes == null || dato.unidades > mejorMes.unidades)) mejorMes =
                dato

            val mesStr = dato.mes ?: ""
            val etiqueta = etiquetaMes(mesStr) ?: ""
            val columna = chartColumns!!.getChildAt(i) as LinearLayout
            (columna.getChildAt(0) as TextView).setText(dato.unidades.toString())
            val pista = columna.getChildAt(1) as LinearLayout
            pista.setWeightSum(100f)
            val pesoBarra = max(0, Math.round(dato.unidades * 100f / escala))
            val parametrosVacio = pista.getChildAt(0).getLayoutParams() as LinearLayout.LayoutParams
            parametrosVacio.weight = (100 - pesoBarra).toFloat()
            pista.getChildAt(0).setLayoutParams(parametrosVacio)
            val parametrosBarra = pista.getChildAt(1).getLayoutParams() as LinearLayout.LayoutParams
            parametrosBarra.weight = pesoBarra.toFloat()
            pista.getChildAt(1).setLayoutParams(parametrosBarra)

            if (i < chartMonths!!.getChildCount()) {
                (chartMonths!!.getChildAt(i) as TextView).setText(etiqueta)
            }
            if (i > 0) descripcion.append(", ")
            val anioStr = if (mesStr.length >= 4) mesStr.substring(0, 4) else mesStr
            descripcion.append(etiqueta).append(' ').append(anioStr)
                .append(": ").append(dato.unidades)
        }
        findViewById<View?>(R.id.chartVentas)!!.setContentDescription(descripcion.toString())

        val promedio = total.toDouble() / cantidad
        var resumen = ("Promedio del periodo: " + String.format(
            Locale.getDefault(),
            "%.1f",
            promedio
        ) + " unidades / mes")
        if (mejorMes == null || mejorMes.mes == null) {
            resumen += " · Sin ventas registradas."
        } else {
            val mejorMesStr = mejorMes.mes ?: ""
            val anioMejor = if (mejorMesStr.length >= 4) mejorMesStr.substring(0, 4) else mejorMesStr
            resumen += (" · Mejor mes: " + etiquetaMes(mejorMesStr) + " " + anioMejor
                    + " (" + mejorMes.unidades + ").")
        }
        tvResumenVentas!!.setText(resumen)
    }

    private fun etiquetaMes(periodo: String?): String? {
        if (periodo == null || periodo.length < 7) return periodo ?: ""
        try {
            val anio = periodo.substring(0, 4).toInt()
            val mes = periodo.substring(5, 7).toInt()
            val calendario = Calendar.getInstance()
            calendario.set(anio, mes - 1, 1)
            val nombre = SimpleDateFormat("MMM", Locale("es", "MX")).format(calendario.getTime())
            return nombre.replace(".", "").uppercase(Locale("es", "MX"))
        } catch (error: RuntimeException) {
            return periodo
        }
    }

    private fun dibujarVentasRecientes(ventas: List<VentaReciente?>?) {
        limpiarFilasTabla()
        if (ventas.isNullOrEmpty()) {
            mostrarMensajeTabla("Aún no hay ventas registradas.")
            return
        }

        for (i in ventas.indices) {
            val venta = ventas[i] ?: continue
            val fila = TableRow(this)
            fila.setGravity(Gravity.CENTER_VERTICAL)
            fila.addView(crearCelda(venta.id.toString()))
            fila.addView(crearCeldaCliente(venta.cliente))
            fila.addView(crearCelda(if (venta.modelo == null) "" else venta.modelo))
            fila.addView(crearCelda(formatearFecha(venta.fecha)))
            val monto = crearCelda(formatearMonto(venta.precioFinal))
            monto.setTextColor(getColor(R.color.aa_ink_deep))
            monto.setTypeface(null, Typeface.BOLD)
            fila.addView(monto)
            fila.addView(crearCeldaEstado(venta.estado))
            tableVentasRecientes!!.addView(fila)

            if (i < ventas.size - 1) {
                val separador = View(this)
                separador.setBackgroundColor(getColor(R.color.aa_line))
                tableVentasRecientes!!.addView(
                    separador,
                    TableLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
                )
            }
        }
    }

    private fun crearCelda(texto: String?): TextView {
        val celda = TextView(this)
        celda.setText(texto)
        celda.setTextColor(getColor(R.color.aa_ink))
        celda.setTextSize(14f)
        celda.setPadding(dp(16), dp(13), dp(16), dp(13))
        return celda
    }

    private fun crearCeldaCliente(nombre: String?): View {
        val texto = if (nombre == null) "Sin nombre" else nombre
        val contenido = LinearLayout(this)
        contenido.setGravity(Gravity.CENTER_VERTICAL)
        contenido.setPadding(dp(16), dp(13), dp(16), dp(13))

        val avatar = TextView(this)
        avatar.setGravity(Gravity.CENTER)
        avatar.setText(iniciales(texto))
        avatar.setTextSize(11.5f)
        avatar.setTextColor(getColor(R.color.aa_ink))
        avatar.setBackgroundResource(R.drawable.bg_avatar_soft)
        contenido.addView(avatar, LinearLayout.LayoutParams(dp(30), dp(30)))

        val etiqueta = TextView(this)
        etiqueta.setText(texto)
        etiqueta.setTextSize(14f)
        etiqueta.setTextColor(getColor(R.color.aa_ink))
        val parametros = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        parametros.setMarginStart(dp(10))
        contenido.addView(etiqueta, parametros)
        return contenido
    }

    private fun crearCeldaEstado(estado: String?): View {
        val texto = if (estado == null) "Desconocido" else estado
        val etiqueta = TextView(this)
        etiqueta.setText(texto)
        etiqueta.setTextSize(11.8f)
        etiqueta.setTypeface(null, Typeface.BOLD)
        etiqueta.setPadding(dp(10), dp(6), dp(10), dp(6))
        val activa = "Activa".equals(texto, ignoreCase = true)
        etiqueta.setBackgroundResource(if (activa) R.drawable.bg_tag_ok else R.drawable.bg_tag_late)
        etiqueta.setTextColor(getColor(if (activa) R.color.aa_ok else R.color.aa_danger))

        val contenedor = FrameLayout(this)
        contenedor.setPadding(dp(16), dp(13), dp(16), dp(13))
        contenedor.addView(etiqueta)
        return contenedor
    }

    private fun limpiarFilasTabla() {
        val indicePrimerDato = min(2, tableVentasRecientes!!.getChildCount())
        tableVentasRecientes!!.removeViews(
            indicePrimerDato,
            tableVentasRecientes!!.getChildCount() - indicePrimerDato
        )
    }

    private fun mostrarMensajeTabla(mensaje: String?) {
        limpiarFilasTabla()
        val fila = TableRow(this)
        val celda = crearCelda(mensaje)
        val parametros = TableRow.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        parametros.span = 6
        fila.addView(celda, parametros)
        tableVentasRecientes!!.addView(fila)
    }

    private fun iniciales(nombre: String): String {
        val partes: Array<String?> =
            nombre.trim { it <= ' ' }.split("\\s+".toRegex()).dropLastWhile { it.isEmpty() }
                .toTypedArray()
        var resultado =
            if (partes.size == 0 || partes[0]!!.isEmpty()) "" else partes[0]!!.substring(0, 1)
        if (partes.size > 1) resultado += partes[partes.size - 1]!!.substring(0, 1)
        return resultado.uppercase(Locale("es", "MX"))
    }

    private fun formatearFecha(valor: String?): String {
        if (valor == null || valor.length < 10) return "—"
        try {
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(valor.substring(0, 10))
            return SimpleDateFormat("dd MMM yyyy", Locale("es", "MX")).format(fecha)
        } catch (error: Exception) {
            return valor
        }
    }

    private fun formatearMonto(valor: String?): String? {
        try {
            return NumberFormat.getCurrencyInstance(Locale("es", "MX"))
                .format(BigDecimal(if (valor == null) "0" else valor))
        } catch (error: NumberFormatException) {
            return if (valor == null) "—" else valor
        }
    }

    private fun dp(valor: Int): Int {
        return Math.round(valor * getResources().getDisplayMetrics().density)
    }

    private fun saludo(): String {
        val hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hora >= 5 && hora < 12) return "Buenos días"
        if (hora >= 12 && hora < 19) return "Buenas tardes"
        return "Buenas noches"
    }
}
