package com.example.autos_amistosos_app.ui.ventas

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.adapter.VistaAdapter
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.VentasApi
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.ventas.VentasResponse
import com.example.autos_amistosos_app.data.model.ventas.VentasResponse.VentaJson
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.example.autos_amistosos_app.ui.panel.PanelActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class VentasActivity : BaseActivity() {
    private val ventas: MutableList<Venta> = ArrayList<Venta>()
    private var adapter: VentaAdapter? = null
    private var tvVacio: TextView? = null
    private var tvResultados: TextView? = null
    private var llamadaActual: Call<VentasResponse?>? = null
    private var llamadaBaja: Call<ResultadoResponse?>? = null
    private var etBuscar: EditText? = null
    private var etDesde: EditText? = null
    private var etHasta: EditText? = null
    private var filtroTexto = ""
    private var filtroDesde = ""
    private var filtroHasta = ""
    private val handler = Handler(Looper.getMainLooper())
    private var busquedaPendiente: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ventas)
        configurarMenu()

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        val rv = findViewById<RecyclerView>(R.id.rvVentas)
        val header = getLayoutInflater().inflate(R.layout.header_ventas, rv, false)
        val footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false)
        tvVacio = footer.findViewById<TextView>(R.id.tvVacio)
        tvResultados = header.findViewById<TextView>(R.id.tvResultados)

        findViewById<View?>(R.id.btnVolverPanel)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                PanelActivity::class.java
            )
        })
        header.findViewById<View?>(R.id.btnRegistrarVenta)!!
            .setOnClickListener(View.OnClickListener { v: View? ->
                startActivity(
                    Intent(this, FormVentasActivity::class.java)
                )
            })

        etBuscar = header.findViewById<EditText>(R.id.etBuscarVenta)
        etDesde = header.findViewById<EditText>(R.id.etVentaDesde)
        etHasta = header.findViewById<EditText>(R.id.etVentaHasta)
        configurarFecha(etDesde)
        configurarFecha(etHasta)
        header.findViewById<View?>(R.id.btnLimpiarVentas)!!
            .setOnClickListener(View.OnClickListener { v: View? ->
                limpiar(
                    etBuscar,
                    etDesde,
                    etHasta
                )
            })

        val watcher: TextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                programarBusqueda()
            }
        }
        etBuscar!!.addTextChangedListener(watcher)
        etDesde!!.addTextChangedListener(watcher)
        etHasta!!.addTextChangedListener(watcher)

        adapter = VentaAdapter(ventas, object : VentaAdapter.Acciones {
            override fun detalles(x: Venta) {
                mostrarDetalles(x)
            }

            override fun modificar(x: Venta) {
                abrirFormulario(x)
            }

            override fun cancelar(x: Venta) {
                confirmarCancelacion(x)
            }
        })
        rv.setAdapter(ConcatAdapter(VistaAdapter(header), adapter, VistaAdapter(footer)))
    }

    override fun onResume() {
        super.onResume()
        cargarVentas()
    }

    private fun programarBusqueda() {
        if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente!!)
        busquedaPendiente = Runnable {
            filtroTexto = texto(etBuscar)
            filtroDesde = texto(etDesde)
            filtroHasta = texto(etHasta)

            // Se valida aquí para no gastar una petición que la API rechazaría con 400
            if (filtroDesde.isNotEmpty() && filtroHasta.isNotEmpty() && filtroDesde > filtroHasta) {
                tvResultados!!.setText("La fecha \"desde\" no puede ser mayor que \"hasta\".")
            } else {
                cargarVentas()
            }
        }
        handler.postDelayed(busquedaPendiente!!, 500)
    }


    private fun cargarVentas() {
        tvResultados!!.setText("Cargando ventas…")
        if (llamadaActual != null) llamadaActual!!.cancel()

        llamadaActual = ApiClient.get(this).create(VentasApi::class.java).filtrar(
            if (filtroTexto.isEmpty()) null else filtroTexto,
            if (filtroDesde.isEmpty()) null else filtroDesde,
            if (filtroHasta.isEmpty()) null else filtroHasta
        )
        llamadaActual!!.enqueue(object : Callback<VentasResponse?> {
            override fun onResponse(call: Call<VentasResponse?>, r: Response<VentasResponse?>) {
                if (isFinishing() || isDestroyed()) return

                if (r.code() == 404) {
                    mostrarLista(ArrayList<VentaJson>())
                    return
                }
                if (!r.isSuccessful() || r.body() == null || r.body()!!.datos == null) {
                    var msg = "No se pudo cargar el historial de ventas (código " + r.code() + ")."
                    try {
                        if (r.errorBody() != null) {
                            val e = Gson().fromJson<VentasResponse?>(
                                r.errorBody()!!.string(),
                                VentasResponse::class.java
                            )
                            if (e != null && e.error != null) msg = e.error ?: ""
                        }
                    } catch (ignorada: Exception) {
                    }
                    tvResultados!!.setText(msg)
                    return
                }
                mostrarLista(r.body()!!.datos)
            }

            override fun onFailure(call: Call<VentasResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("VENTAS", "Fallo de red", t)
                tvResultados!!.setText("No se pudo conectar con el servidor.")
            }
        })
    }

    private fun mostrarLista(datos: List<VentaJson?>?) {
        ventas.clear()
        if (datos != null) {
            for (j in datos) {
                if (j == null) continue
                ventas.add(
                    Venta(
                        j.folio,
                        soloFecha(j.fecha),
                        if (j.cliente != null) j.cliente else "",
                        if (j.empleado != null) j.empleado else "",
                        if (j.modelo != null) j.modelo else "",
                        if (j.vin != null) j.vin else "",
                        if (j.formaPago != null) j.formaPago else "",
                        j.precioFinal,
                        if (j.estado != null) j.estado else ""
                    )
                )
            }
        }
        adapter!!.notifyDataSetChanged()
        tvResultados!!.setText(ventas.size.toString() + " ventas encontradas.")
        tvVacio!!.setVisibility(if (ventas.isEmpty()) View.VISIBLE else View.GONE)
    }

    // Si la base devuelve "2026-09-02 00:00:00", se queda con "2026-09-02"
    private fun soloFecha(s: String?): String {
        if (s == null) return ""
        return if (s.length > 10) s.substring(0, 10) else s
    }

    private fun abrirFormulario(x: Venta) {
        val intent = Intent(this, FormVentasActivity::class.java)
        intent.putExtra(FormVentasActivity.Companion.EXTRA_ID, x.folio)
        startActivity(intent)
    }

    private fun mostrarDetalles(x: Venta) {
        val d = crearDialogo(R.layout.dialog_detalles_venta)
        (d.findViewById<View?>(R.id.tvDetFolio) as TextView).setText(x.folio.toString())
        (d.findViewById<View?>(R.id.tvDetFecha) as TextView).setText(x.fecha)
        (d.findViewById<View?>(R.id.tvDetCliente) as TextView).setText(x.cliente)
        (d.findViewById<View?>(R.id.tvDetEmpleado) as TextView).setText(x.empleado)
        (d.findViewById<View?>(R.id.tvDetVehiculo) as TextView).setText(x.modelo)
        (d.findViewById<View?>(R.id.tvDetVin) as TextView).setText(x.vin)
        (d.findViewById<View?>(R.id.tvDetFormaPago) as TextView).setText(x.formaPago)
        (d.findViewById<View?>(R.id.tvDetPrecio) as TextView).setText(dinero(x.precioFinal))

        // TODO: cargar la bitácora de la venta y agregar un TextView por evento en llBitacoraEventos
        val aviso = d.findViewById<TextView>(R.id.tvBitacoraAviso)
        aviso.setText("Esta venta aún no tiene eventos registrados.")
        aviso.setVisibility(View.VISIBLE)

        d.findViewById<View?>(R.id.btnCerrarDetalles)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.show()
    }

    private fun confirmarCancelacion(x: Venta) {
        val d = crearDialogo(R.layout.dialog_cancelar_venta)
        (d.findViewById<View?>(R.id.tvMensajeCancelarVenta) as TextView)
            .setText("¿Seguro que deseas cancelar la venta con folio " + x.folio + "?")

        val btnConfirmar = d.findViewById<View>(R.id.btnConfirmarBaja)
        val tvAviso: TextView? = null
        btnConfirmar.setEnabled(true)

        d.findViewById<View?>(R.id.btnVolverBaja)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.findViewById<View?>(R.id.btnCerrarCancelar)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })

        btnConfirmar.setOnClickListener(View.OnClickListener { v: View? ->
            btnConfirmar.setEnabled(false)
            if (tvAviso != null) tvAviso.setVisibility(View.GONE)

            llamadaBaja =
                ApiClient.get(this).create(VentasApi::class.java).cancelar(x.folio)
            llamadaBaja!!.enqueue(object : Callback<ResultadoResponse?> {
                override fun onResponse(
                    call: Call<ResultadoResponse?>,
                    r: Response<ResultadoResponse?>
                ) {
                    if (isFinishing() || isDestroyed()) return

                    if (r.isSuccessful()) {
                        toast("Venta cancelada correctamente.")
                        d.dismiss()
                        cargarVentas() // la venta ahora aparece como "Cancelada"
                    } else {
                        btnConfirmar.setEnabled(true)
                        val cuerpo = leerErrorBaja(r)
                        val msg = if (cuerpo != null && cuerpo.error != null)
                            cuerpo.error
                        else
                            "No se pudo cancelar (código " + r.code() + ")."
                        mostrarAviso(tvAviso, msg)
                        if (r.code() == 409) cargarVentas() // ya estaba cancelada: refresca el estado
                    }
                }

                override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return
                    Log.e("VENTAS", "Fallo de red al cancelar", t)
                    btnConfirmar.setEnabled(true)
                    mostrarAviso(tvAviso, "No se pudo conectar con el servidor.")
                }
            })
        })
        d.show()
    }

    private fun leerErrorBaja(r: Response<ResultadoResponse?>): ResultadoResponse? {
        try {
            if (r.errorBody() != null) {
                return Gson().fromJson<ResultadoResponse?>(
                    r.errorBody()!!.string(),
                    ResultadoResponse::class.java
                )
            }
        } catch (ignorada: Exception) {
        }
        return null
    }

    private fun mostrarAviso(tvAviso: TextView?, mensaje: String?) {
        if (tvAviso != null) {
            tvAviso.setText(mensaje)
            tvAviso.setVisibility(View.VISIBLE)
        } else {
            toast(mensaje)
        }
    }

    // ---------------- modelo de datos ----------------
    internal class Venta(
        val folio: Int,
        val fecha: String?,
        val cliente: String?,
        val empleado: String?,
        val modelo: String?,
        val vin: String?,
        val formaPago: String?,
        val precioFinal: Double,
        val estado: String?
    ) {
        fun activa(): Boolean {
            return "Activa" == estado
        }
    }

    // ---------------- adapter (item_venta.xml) ----------------
    internal class VentaAdapter(
        private val datos: MutableList<Venta>,
        private val acciones: Acciones
    ) : RecyclerView.Adapter<VentaAdapter.VH?>() {
        internal interface Acciones {
            fun detalles(v: Venta)
            fun modificar(v: Venta)
            fun cancelar(v: Venta)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(
                LayoutInflater.from(parent.getContext()).inflate(R.layout.item_venta, parent, false)
            )
        }

        override fun onBindViewHolder(h: VH, position: Int) {
            val x = datos.get(position)
            h.folio.setText(x.folio.toString())
            h.estado.setText(x.estado)
            h.cliente.setText(x.cliente)
            h.empleado.setText(x.empleado)
            h.modelo.setText(x.modelo)
            h.vin.setText(x.vin)
            h.formaPago.setText(x.formaPago)
            h.fecha.setText(x.fecha)
            h.precio.setText(dinero(x.precioFinal))

            // Igual que el PHP: Modificar y Cancelar solo si la venta está "Activa"
            val vis = if (x.activa()) View.VISIBLE else View.GONE
            h.btnModificar.setVisibility(vis)
            h.btnCancelar.setVisibility(vis)

            h.btnDetalles.setOnClickListener(View.OnClickListener { v: View? -> acciones.detalles(x) })
            h.btnModificar.setOnClickListener(View.OnClickListener { v: View? ->
                acciones.modificar(
                    x
                )
            })
            h.btnCancelar.setOnClickListener(View.OnClickListener { v: View? -> acciones.cancelar(x) })
        }

        override fun getItemCount(): Int {
            return datos.size
        }

        internal class VH(v: View) : RecyclerView.ViewHolder(v) {
            val folio: TextView
            val estado: TextView
            val cliente: TextView
            val empleado: TextView
            val modelo: TextView
            val vin: TextView
            val formaPago: TextView
            val fecha: TextView
            val precio: TextView
            val btnDetalles: View
            val btnModificar: View
            val btnCancelar: View

            init {
                folio = v.findViewById<TextView>(R.id.tvFolio)
                estado = v.findViewById<TextView>(R.id.tvEstado)
                cliente = v.findViewById<TextView>(R.id.tvCliente)
                empleado = v.findViewById<TextView>(R.id.tvEmpleado)
                modelo = v.findViewById<TextView>(R.id.tvModelo)
                vin = v.findViewById<TextView>(R.id.tvVin)
                formaPago = v.findViewById<TextView>(R.id.tvFormaPago)
                fecha = v.findViewById<TextView>(R.id.tvFecha)
                precio = v.findViewById<TextView>(R.id.tvPrecioFinal)
                btnDetalles = v.findViewById<View>(R.id.btnDetalles)
                btnModificar = v.findViewById<View>(R.id.btnModificar)
                btnCancelar = v.findViewById<View>(R.id.btnCancelarVenta)
            }
        }
    }

    override fun onDestroy() {
        if (llamadaActual != null) llamadaActual!!.cancel()
        if (llamadaBaja != null) llamadaBaja!!.cancel()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        private fun dinero(valor: Double): String {
            return String.format(Locale.US, "$%,.2f", valor)
        }
    }
}