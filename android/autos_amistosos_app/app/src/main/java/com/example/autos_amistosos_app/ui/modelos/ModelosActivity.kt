package com.example.autos_amistosos_app.ui.modelos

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
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.adapter.VistaAdapter
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.ModelosApi
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse
import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse.ModeloJson
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.example.autos_amistosos_app.ui.panel.PanelActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ModelosActivity : BaseActivity() {
    private val modelos: MutableList<Modelo> = ArrayList<Modelo>()
    private var adapter: ModeloAdapter? = null
    private var tvVacio: TextView? = null
    private var tvResultados: TextView? = null
    private var llamadaBaja: Call<ResultadoResponse?>? = null
    private var llamadaActual: Call<ModelosResponse?>? = null
    private var spBuscarPor: Spinner? = null
    private var etFiltro: EditText? = null
    private var filtroCriterio = "todos"
    private var filtroValor = ""
    private val handler = Handler(Looper.getMainLooper())
    private var busquedaPendiente: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_modelos)
        configurarMenu()

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        val rv = findViewById<RecyclerView>(R.id.rvModelos)
        val header = getLayoutInflater().inflate(R.layout.header_modelos, rv, false)
        val footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false)
        tvVacio = footer.findViewById<TextView>(R.id.tvVacio)
        tvResultados = header.findViewById<TextView>(R.id.tvResultados)
        val tvNota = footer.findViewById<TextView>(R.id.tvNota)
        tvNota.setText("Modelos registrados en la base de datos.")
        tvNota.setVisibility(View.VISIBLE)

        findViewById<View?>(R.id.btnVolverPanel)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                PanelActivity::class.java
            )
        })
        header.findViewById<View?>(R.id.btnAgregarModelo)!!
            .setOnClickListener(View.OnClickListener { v: View? ->
                startActivity(
                    Intent(this, FormModelosActivity::class.java)
                )
            })

        spBuscarPor = header.findViewById<Spinner>(R.id.spBuscarPor)
        etFiltro = header.findViewById<EditText>(R.id.etFiltroValor)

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
                // Solo vuelve a buscar si ya hay texto escrito
                if (!etFiltro!!.getText().toString().trim { it <= ' ' }
                        .isEmpty()) programarBusqueda()
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        })

        adapter = ModeloAdapter(modelos, object : ModeloAdapter.Acciones {
            override fun detalles(m: Modelo) {
                mostrarDetalles(m)
            }

            override fun modificar(m: Modelo) {
                abrirFormulario(m)
            }

            override fun eliminar(m: Modelo) {
                confirmarEliminar(m)
            }
        })
        rv.setAdapter(ConcatAdapter(VistaAdapter(header), adapter, VistaAdapter(footer)))
    }

    override fun onResume() {
        super.onResume()
        cargarModelos() // se recarga al volver del formulario
    }

    private fun cargarModelos() {
        tvResultados!!.setText("Cargando modelos…")
        if (llamadaActual != null) llamadaActual!!.cancel()

        val api = ApiClient.get(this).create<ModelosApi>(ModelosApi::class.java)
        llamadaActual =
            if (filtroValor.isEmpty()) api.listar() else api.buscar(filtroCriterio, filtroValor)

        llamadaActual!!.enqueue(object : Callback<ModelosResponse?> {
            override fun onResponse(call: Call<ModelosResponse?>, r: Response<ModelosResponse?>) {
                if (isFinishing() || isDestroyed()) return

                // 404 = la búsqueda no encontró nada
                if (r.code() == 404) {
                    mostrarLista(ArrayList<ModeloJson>())
                    return
                }
                if (!r.isSuccessful() || r.body() == null || r.body()!!.datos == null) {
                    var msg = "No se pudieron cargar los modelos (código " + r.code() + ")."
                    try {
                        if (r.errorBody() != null) {
                            val e = Gson().fromJson<ModelosResponse?>(
                                r.errorBody()!!.string(),
                                ModelosResponse::class.java
                            )
                            if (e?.mensaje != null) msg = e.mensaje!!
                        }
                    } catch (ignorada: Exception) {
                    }
                    tvResultados!!.setText(msg)
                    return
                }
                mostrarLista(r.body()!!.datos)
            }

            override fun onFailure(call: Call<ModelosResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("MODELOS", "Fallo de red", t)
                tvResultados!!.setText("No se pudo conectar con el servidor.")
            }
        })
    }

    private fun mostrarLista(datos: List<ModeloJson?>?) {
        modelos.clear()
        if (datos != null) {
            for (j in datos) {
                if (j == null) continue
                modelos.add(
                    Modelo(
                        j.id, if (j.nombre != null) j.nombre else "",
                        if (j.fabricante != null) j.fabricante else "", j.anio,
                        if (j.color != null) j.color else ""
                    )
                )
            }
        }
        adapter!!.notifyDataSetChanged()
        tvResultados!!.setText(modelos.size.toString() + " modelos encontrados.")
        tvVacio!!.setVisibility(if (modelos.isEmpty()) View.VISIBLE else View.GONE)
    }

    private fun abrirFormulario(m: Modelo) {
        val intent = Intent(this, FormModelosActivity::class.java)
        intent.putExtra(FormModelosActivity.Companion.EXTRA_ID, m.id)
        startActivity(intent)
    }

    private fun mostrarDetalles(m: Modelo) {
        val d = crearDialogo(R.layout.dialog_detalles_modelo)
        (d.findViewById<View?>(R.id.tvDetId) as TextView).setText(m.id.toString())
        (d.findViewById<View?>(R.id.tvDetModelo) as TextView).setText(m.nombre)
        (d.findViewById<View?>(R.id.tvDetFabricante) as TextView).setText(m.fabricante)
        (d.findViewById<View?>(R.id.tvDetAnio) as TextView).setText(m.anio.toString())
        (d.findViewById<View?>(R.id.tvDetColor) as TextView).setText(m.color)
        d.findViewById<View?>(R.id.btnCerrarDetalles)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.show()
    }

    private fun confirmarEliminar(m: Modelo) {
        val d = crearDialogo(R.layout.dialog_eliminar_modelo)
        (d.findViewById<View?>(R.id.tvMensajeEliminar) as TextView)
            .setText("¿Seguro que deseas eliminar " + m.fabricante + " " + m.nombre + "?")

        val btnConfirmar = d.findViewById<View>(R.id.btnConfirmarEliminar)
        val tvAviso =
            d.findViewById<TextView?>(R.id.tvAviso) // si tu diálogo no lo tiene, ver nota abajo
        btnConfirmar.setEnabled(true)

        d.findViewById<View?>(R.id.btnCancelarEliminar)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })
        d.findViewById<View?>(R.id.btnCerrarEliminar)!!
            .setOnClickListener(View.OnClickListener { v: View? -> d.dismiss() })

        btnConfirmar.setOnClickListener(View.OnClickListener { v: View? ->
            btnConfirmar.setEnabled(false)
            if (tvAviso != null) tvAviso.setVisibility(View.GONE)

            llamadaBaja =
                ApiClient.get(this).create(ModelosApi::class.java).eliminar(m.id)
            llamadaBaja!!.enqueue(object : Callback<ResultadoResponse?> {
                override fun onResponse(
                    call: Call<ResultadoResponse?>,
                    r: Response<ResultadoResponse?>
                ) {
                    if (isFinishing() || isDestroyed()) return

                    val cuerpo = if (r.isSuccessful()) r.body() else leerErrorBaja(r)

                    if (r.isSuccessful() && cuerpo != null && cuerpo.baja) {
                        modelos.remove(m)
                        adapter!!.notifyDataSetChanged()
                        tvResultados!!.setText(modelos.size.toString() + " modelos encontrados.")
                        tvVacio!!.setVisibility(if (modelos.isEmpty()) View.VISIBLE else View.GONE)
                        toast("Modelo eliminado correctamente.")
                        d.dismiss()
                    } else {
                        btnConfirmar.setEnabled(true)
                        val msg = if (cuerpo != null && cuerpo.error != null)
                            cuerpo.error
                        else
                            "No se pudo eliminar (código " + r.code() + ")."
                        mostrarAviso(tvAviso, msg)
                    }
                }

                override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return
                    Log.e("MODELOS", "Fallo de red al eliminar", t)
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
            cargarModelos()
        }
        handler.postDelayed(busquedaPendiente!!, 500)
    }

    // ---------------- modelo de datos ----------------
    internal class Modelo(
        val id: Int,
        val nombre: String?,
        val fabricante: String?,
        val anio: Int,
        val color: String?
    )

    // ---------------- adapter (item_modelo.xml) ----------------
    internal class ModeloAdapter(
        private val datos: MutableList<Modelo>,
        private val acciones: Acciones
    ) : RecyclerView.Adapter<ModeloAdapter.VH?>() {
        internal interface Acciones {
            fun detalles(m: Modelo)
            fun modificar(m: Modelo)
            fun eliminar(m: Modelo)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            return VH(
                LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_modelo, parent, false)
            )
        }

        override fun onBindViewHolder(h: VH, position: Int) {
            val m = datos.get(position)
            h.nombre.setText(m.nombre)
            h.id.setText(m.id.toString())
            h.fabricante.setText(m.fabricante)
            h.anio.setText(m.anio.toString())
            h.color.setText(m.color)
            h.btnDetalles.setOnClickListener(View.OnClickListener { v: View? -> acciones.detalles(m) })
            h.btnModificar.setOnClickListener(View.OnClickListener { v: View? ->
                acciones.modificar(
                    m
                )
            })
            h.btnEliminar.setOnClickListener(View.OnClickListener { v: View? -> acciones.eliminar(m) })
        }

        override fun getItemCount(): Int {
            return datos.size
        }

        internal class VH(v: View) : RecyclerView.ViewHolder(v) {
            val nombre: TextView
            val id: TextView
            val fabricante: TextView
            val anio: TextView
            val color: TextView
            val btnDetalles: View
            val btnModificar: View
            val btnEliminar: View

            init {
                nombre = v.findViewById<TextView>(R.id.tvNombreModelo)
                id = v.findViewById<TextView>(R.id.tvIdModelo)
                fabricante = v.findViewById<TextView>(R.id.tvFabricante)
                anio = v.findViewById<TextView>(R.id.tvAnio)
                color = v.findViewById<TextView>(R.id.tvColor)
                btnDetalles = v.findViewById<View>(R.id.btnDetalles)
                btnModificar = v.findViewById<View>(R.id.btnModificar)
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
        // Debe tener el MISMO orden que las opciones de tu spinner spBuscarPor
        private val CRITERIOS = arrayOf<String>(
            "todos", "nombre_modelo", "fabricante", "anio", "color",
            "pais", "cilindros", "puertas", "peso", "pasajeros", "id"
        )
    }
}