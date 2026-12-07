package com.example.autos_amistosos_app.ui.vehiculos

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
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.adapter.VistaAdapter
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.VehiculosApi
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse.VehiculoJson
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.example.autos_amistosos_app.ui.panel.PanelActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class VehiculosActivity : BaseActivity() {
    private val vehiculos: MutableList<Vehiculo> = ArrayList<Vehiculo>()
    private var adapter: VehiculoAdapter? = null
    private var tvVacio: TextView? = null
    private var tvResultados: TextView? = null
    private var llamadaActual: Call<VehiculosResponse?>? = null
    private var llamadaBaja: Call<ResultadoResponse?>? = null
    private var spBuscarPor: Spinner? = null
    private var etFiltro: EditText? = null
    private var filtroCriterio = "todos"
    private var filtroValor = ""
    private val handler = Handler(Looper.getMainLooper())
    private var busquedaPendiente: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vehiculos)
        configurarMenu()

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        val rv = findViewById<RecyclerView>(R.id.rvVehiculos)
        val header = getLayoutInflater().inflate(R.layout.header_vehiculos, rv, false)
        val footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false)
        tvVacio = footer.findViewById<TextView>(R.id.tvVacio)
        tvResultados = header.findViewById<TextView>(R.id.tvResultados)

        findViewById<View?>(R.id.btnVolverPanel)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                PanelActivity::class.java
            )
        })
        header.findViewById<View?>(R.id.btnAgregarVehiculo)!!
            .setOnClickListener(View.OnClickListener { v: View? ->
                startActivity(
                    Intent(this, FormVehiculosActivity::class.java)
                )
            })

        spBuscarPor = header.findViewById<Spinner>(R.id.spBuscarPor)
        etFiltro = header.findViewById<EditText>(R.id.etFiltroValor)

        // Solo si NO usaste android:entries en el XML:
        val adapterCriterios = ArrayAdapter.createFromResource(
            this, R.array.criterios_vehiculos, android.R.layout.simple_spinner_item
        )
        adapterCriterios.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spBuscarPor!!.setAdapter(adapterCriterios)

        header.findViewById<View?>(R.id.btnLimpiarFiltro)!!
            .setOnClickListener(View.OnClickListener { v: View? -> etFiltro!!.setText("") })

        // Busca solo, medio segundo después de que el usuario deja de escribir
        etFiltro!!.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                programarBusqueda()
            }
        })

        spBuscarPor!!.setOnItemSelectedListener(object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (!etFiltro!!.getText().toString().trim { it <= ' ' }
                        .isEmpty()) programarBusqueda()
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        })

        adapter = VehiculoAdapter(vehiculos, object : VehiculoAdapter.Acciones {
            override fun detalles(x: Vehiculo) {
                mostrarDetalles(x)
            }

            override fun editar(x: Vehiculo) {
                abrirFormulario(x)
            }

            override fun eliminar(x: Vehiculo) {
                confirmarEliminar(x)
            }
        })
        rv.setAdapter(ConcatAdapter(VistaAdapter(header), adapter, VistaAdapter(footer)))
    }

    override fun onResume() {
        super.onResume()
        cargarVehiculos()
    }

    private fun cargarVehiculos() {
        tvResultados!!.setText("Cargando vehículos…")
        if (llamadaActual != null) llamadaActual!!.cancel()

        val api = ApiClient.get(this).create(VehiculosApi::class.java)
        llamadaActual =
            if (filtroValor.isEmpty()) api.listar() else api.buscar(filtroCriterio, filtroValor)
        llamadaActual!!.enqueue(object : Callback<VehiculosResponse?> {
            override fun onResponse(
                call: Call<VehiculosResponse?>,
                r: Response<VehiculosResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return

                if (r.code() == 404) {
                    mostrarLista(ArrayList<VehiculoJson>())
                    return
                }
                if (!r.isSuccessful() || r.body() == null || r.body()!!.datos == null) {
                    var msg = "No se pudieron cargar los vehículos (código " + r.code() + ")."
                    try {
                        if (r.errorBody() != null) {
                            val e = Gson().fromJson<VehiculosResponse?>(
                                r.errorBody()!!.string(),
                                VehiculosResponse::class.java
                            )
                            if (e?.error != null) msg = e.error!!
                        }
                    } catch (ignorada: Exception) {
                    }
                    tvResultados!!.setText(msg)
                    return
                }
                mostrarLista(r.body()!!.datos)
            }

            override fun onFailure(call: Call<VehiculosResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("VEHICULOS", "Fallo de red", t)
                tvResultados!!.setText("No se pudo conectar con el servidor.")
            }
        })
    }

    private fun mostrarLista(datos: List<VehiculoJson?>?) {
        vehiculos.clear()
        if (datos != null) {
            for (j in datos) {
                if (j == null) continue
                vehiculos.add(
                    Vehiculo(
                        if (j.id != null) j.id else "",
                        if (j.serie != null) j.serie else "",
                        j.idModelo,
                        if (j.tipo != null) j.tipo else "",
                        j.precio, j.km,
                        if (j.estado != null) j.estado else ""
                    )
                )
            }
        }
        adapter!!.notifyDataSetChanged()
        tvResultados!!.setText(vehiculos.size.toString() + " vehículos encontrados.")
        tvVacio!!.setVisibility(if (vehiculos.isEmpty()) View.VISIBLE else View.GONE)
    }

    private fun abrirFormulario(x: Vehiculo) {
        val intent = Intent(this, FormVehiculosActivity::class.java)
        intent.putExtra(FormVehiculosActivity.Companion.EXTRA_ID, x.id)
        startActivity(intent)
    }

    private fun mostrarDetalles(x: Vehiculo) {
        val d = crearDialogo(R.layout.dialog_detalles_vehiculo)
        (d.findViewById<View?>(R.id.tvDetId) as TextView).setText(x.id)
        (d.findViewById<View?>(R.id.tvDetSerie) as TextView).setText(x.serie)
        (d.findViewById<View?>(R.id.tvDetModelo) as TextView).setText(x.idModelo.toString())
        (d.findViewById<View?>(R.id.tvDetTipo) as TextView).setText(x.tipo)
        (d.findViewById<View?>(R.id.tvDetPrecio) as TextView).setText(dinero(x.precio))
        (d.findViewById<View?>(R.id.tvDetKilometraje) as TextView).setText(x.km.toString())
        (d.findViewById<View?>(R.id.tvDetEstado) as TextView).setText(x.estado)
        d.findViewById<View?>(R.id.btnCerrarDetalles)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.show()
    }

    private fun confirmarEliminar(x: Vehiculo) {
        // Se reutiliza el modal de eliminar modelo, cambiando los textos
        val d = crearDialogo(R.layout.dialog_eliminar_modelo)
        (d.findViewById<View?>(R.id.tvEliminarTitulo) as TextView).setText("¿Eliminar vehículo?")
        (d.findViewById<View?>(R.id.tvMensajeEliminar) as TextView)
            .setText("¿Seguro que deseas eliminar el vehículo " + x.id + "?")

        val btnConfirmar = d.findViewById<View>(R.id.btnConfirmarEliminar)
        val tvAviso =
            d.findViewById<TextView?>(R.id.tvAviso) // si no existe en tu diálogo, usa Toast
        btnConfirmar.setEnabled(true)

        d.findViewById<View?>(R.id.btnCancelarEliminar)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.findViewById<View?>(R.id.btnCerrarEliminar)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })

        btnConfirmar.setOnClickListener(View.OnClickListener { v: View? ->
            btnConfirmar.setEnabled(false)
            if (tvAviso != null) tvAviso.setVisibility(View.GONE)

            llamadaBaja =
                ApiClient.get(this).create(VehiculosApi::class.java).eliminar(x.id)
            llamadaBaja!!.enqueue(object : Callback<ResultadoResponse?> {
                override fun onResponse(
                    call: Call<ResultadoResponse?>,
                    r: Response<ResultadoResponse?>
                ) {
                    if (isFinishing() || isDestroyed()) return

                    if (r.isSuccessful()) {
                        vehiculos.remove(x)
                        adapter!!.notifyDataSetChanged()
                        tvResultados!!.setText(vehiculos.size.toString() + " vehículos encontrados.")
                        tvVacio!!.setVisibility(if (vehiculos.isEmpty()) View.VISIBLE else View.GONE)
                        toast("Vehículo eliminado correctamente.")
                        d.dismiss()
                    } else {
                        btnConfirmar.setEnabled(true)
                        val cuerpo = leerErrorBaja(r)
                        val msg = if (cuerpo != null && cuerpo.error != null)
                            cuerpo.error
                        else
                            "No se pudo eliminar (código " + r.code() + ")."
                        mostrarAviso(tvAviso, msg)
                    }
                }

                override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return
                    Log.e("VEHICULOS", "Fallo de red al eliminar", t)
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

    private fun programarBusqueda() {
        if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente!!)
        busquedaPendiente = Runnable {
            val pos = spBuscarPor!!.selectedItemPosition
            filtroCriterio = if (pos >= 0 && pos < CRITERIOS.size) CRITERIOS[pos] else "todos"
            filtroValor = texto(etFiltro)
            cargarVehiculos()
        }
        handler.postDelayed(busquedaPendiente!!, 500)
    }

    // ---------------- modelo de datos ----------------
    internal class Vehiculo(
        val id: String?,
        val serie: String?,
        val idModelo: Int,
        val tipo: String?,
        val precio: Double,
        val km: Int,
        val estado: String?
    )

    // ---------------- adapter (item_vehiculo.xml) ----------------
    internal class VehiculoAdapter(
        private val datos: MutableList<Vehiculo>,
        private val acciones: Acciones
    ) : RecyclerView.Adapter<VehiculoAdapter.VH?>() {
        internal interface Acciones {
            fun detalles(v: Vehiculo)
            fun editar(v: Vehiculo)
            fun eliminar(v: Vehiculo)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(
                LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_vehiculo, parent, false)
            )
        }

        override fun onBindViewHolder(h: VH, position: Int) {
            val x = datos.get(position)
            h.serie.setText(x.serie)
            h.id.setText(x.id)
            h.tipo.setText(x.tipo)
            h.estado.setText(x.estado)
            h.modelo.setText(x.idModelo.toString())
            h.precio.setText(dinero(x.precio))
            h.km.setText(x.km.toString())
            h.btnDetalles.setOnClickListener(View.OnClickListener { v: View? -> acciones.detalles(x) })
            h.btnEditar.setOnClickListener(View.OnClickListener { v: View? -> acciones.editar(x) })
            h.btnEliminar.setOnClickListener(View.OnClickListener { v: View? -> acciones.eliminar(x) })
        }

        override fun getItemCount(): Int {
            return datos.size
        }

        internal class VH(v: View) : RecyclerView.ViewHolder(v) {
            val serie: TextView
            val id: TextView
            val tipo: TextView
            val estado: TextView
            val modelo: TextView
            val precio: TextView
            val km: TextView
            val btnDetalles: View
            val btnEditar: View
            val btnEliminar: View

            init {
                serie = v.findViewById<TextView>(R.id.tvNumeroSerie)
                id = v.findViewById<TextView>(R.id.tvIdVehiculo)
                tipo = v.findViewById<TextView>(R.id.tvTipo)
                estado = v.findViewById<TextView>(R.id.tvEstado)
                modelo = v.findViewById<TextView>(R.id.tvModelo)
                precio = v.findViewById<TextView>(R.id.tvPrecio)
                km = v.findViewById<TextView>(R.id.tvKilometraje)
                btnDetalles = v.findViewById<View>(R.id.btnDetalles)
                btnEditar = v.findViewById<View>(R.id.btnEditar)
                btnEliminar = v.findViewById<View>(R.id.btnEliminar)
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
        // Mismo orden que el arreglo criterios_vehiculos
        private val CRITERIOS = arrayOf<String>(
            "todos", "id_vehiculo", "numero_serie", "id_modelo", "fecha_fabricacion",
            "precio", "kilometraje", "fecha_entrada", "tipo", "estado"
        )

        private fun dinero(valor: Double): String {
            return String.format(Locale.US, "$%,.2f", valor)
        }
    }
}