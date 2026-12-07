package com.example.autos_amistosos_app.ui.vehiculos

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.ModelosApi
import com.example.autos_amistosos_app.data.api.VehiculosApi
import com.example.autos_amistosos_app.data.model.base.Opcion
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoRequest
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

/** Alta (sin extras) o edición (con EXTRA_ID de 6 caracteres) de un vehículo.  */
class FormVehiculosActivity : BaseActivity() {
    private var idVehiculo: String? = null // null = alta
    private var esCambio = false
    private var etId: EditText? = null
    private var etSerie: EditText? = null
    private var etFechaFab: EditText? = null
    private var etPrecio: EditText? = null
    private var etKm: EditText? = null
    private var etFechaEntrada: EditText? = null
    private var spIdModelo: Spinner? = null
    private var spTipo: Spinner? = null
    private var spEstado: Spinner? = null
    private var tvErrorGuardado: TextView? = null
    private var llamadaActual: Call<ResultadoResponse?>? = null
    private var btnGuardar: View? = null
    private var llamadaCarga: Call<VehiculoDetalleResponse?>? = null
    private var llamadaModelos: Call<ModelosResponse?>? = null
    private var idModeloPendiente: String? = null
    private var modelosCargados = false
    private var vehiculoCargado = false
    private var idVehiculoCargado = false
    private var idVehiculoSugerido: String? = null
    private var llamadaVehiculos: Call<VehiculosResponse?>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_formulario_vehiculo)
        configurarMenu()

        idVehiculo = getIntent().getStringExtra(EXTRA_ID)
        esCambio = idVehiculo != null

        val titulo = if (esCambio) "Editar vehículo" else "Agregar vehículo"
        (findViewById<View?>(R.id.tvTituloTopbar) as TextView).setText(titulo)
        (findViewById<View?>(R.id.tvTituloPagina) as TextView).setText(titulo)

        etId = findViewById<EditText>(R.id.etIdVehiculo)
        etSerie = findViewById<EditText>(R.id.etNumeroSerie)
        spIdModelo = findViewById<Spinner>(R.id.spIdModelo)
        etFechaFab = findViewById<EditText>(R.id.etFechaFabricacion)
        etPrecio = findViewById<EditText>(R.id.etPrecio)
        etKm = findViewById<EditText>(R.id.etKilometraje)
        etFechaEntrada = findViewById<EditText>(R.id.etFechaEntrada)
        spTipo = findViewById<Spinner>(R.id.spTipo)
        spEstado = findViewById<Spinner>(R.id.spEstado)
        tvErrorGuardado = findViewById<TextView>(R.id.tvErrorGuardado)

        configurarFecha(etFechaFab)
        configurarFecha(etFechaEntrada)

        findViewById<View?>(R.id.btnVolverVehiculos)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                VehiculosActivity::class.java
            )
        })
        findViewById<View?>(R.id.btnRestablecer)!!.setOnClickListener(View.OnClickListener { v: View? -> restablecer() })
        btnGuardar = findViewById<View>(R.id.btnGuardarVehiculo)
        btnGuardar!!.setOnClickListener(View.OnClickListener { v: View? -> guardar() })
        btnGuardar!!.setEnabled(false)
        cargarModelos()

        if (esCambio) {
            etId!!.setText(idVehiculo)
            etId!!.setEnabled(false) // el ID no se puede modificar
            cargarVehiculo()
        } else {
            etId!!.keyListener = null
            cargarSugerenciaId()
        }
    }

    private fun cargarVehiculo() {
        btnGuardar!!.setEnabled(false) // no guardar hasta que lleguen los datos
        llamadaCarga = ApiClient.get(this).create(VehiculosApi::class.java)
            .obtener(idVehiculo)
        llamadaCarga!!.enqueue(object : Callback<VehiculoDetalleResponse?> {
            override fun onResponse(
                call: Call<VehiculoDetalleResponse?>,
                r: Response<VehiculoDetalleResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return

                val v = r.body()?.datos
                if (!r.isSuccessful() || r.body() == null || v == null) {
                    val msg = if (r.code() == 404)
                        "El vehículo ya no existe."
                    else
                        "No se pudo cargar el vehículo (código " + r.code() + ")."
                    tvErrorGuardado!!.setText(msg)
                    tvErrorGuardado!!.setVisibility(View.VISIBLE)
                    return  // el botón queda deshabilitado
                }
                etSerie!!.setText(valor(v.serie))
                idModeloPendiente = v.idModelo
                if (modelosCargados) seleccionarPorId(spIdModelo!!, idModeloPendiente)
                etFechaFab!!.setText(soloFecha(v.fechaFab))
                etPrecio!!.setText(valor(v.precio))
                etKm!!.setText(valor(v.km))
                etFechaEntrada!!.setText(soloFecha(v.fechaEntrada))
                seleccionar(spTipo!!, v.tipo)
                seleccionar(spEstado!!, v.estado)
                vehiculoCargado = true
                actualizarEstadoGuardar()
            }

            override fun onFailure(call: Call<VehiculoDetalleResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VEHICULOS", "Fallo de red al cargar", t)
                tvErrorGuardado!!.setText("No se pudo conectar con el servidor.")
                tvErrorGuardado!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun cargarModelos() {
        llamadaModelos = ApiClient.get(this).create(ModelosApi::class.java).listar()
        llamadaModelos!!.enqueue(object : Callback<ModelosResponse?> {
            override fun onResponse(
                call: Call<ModelosResponse?>,
                r: Response<ModelosResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                val lista = r.body()?.datos
                if (!r.isSuccessful() || r.body() == null || lista == null) {
                    tvErrorGuardado!!.setText("No se pudieron cargar los modelos.")
                    tvErrorGuardado!!.setVisibility(View.VISIBLE)
                    return
                }
                val opciones: MutableList<Opcion?> = ArrayList<Opcion?>()
                for (modelo in lista) {
                    if (modelo == null) continue
                    val nombre = if (modelo.nombre != null) modelo.nombre else ""
                    opciones.add(
                        Opcion(
                            modelo.id.toString(),
                            modelo.id.toString() + " · " + nombre
                        )
                    )
                }
                val todas: MutableList<Opcion?> = ArrayList<Opcion?>()
                todas.add(Opcion(null, "Selecciona un modelo"))
                todas.addAll(opciones)
                val adapter = ArrayAdapter<Opcion?>(
                    this@FormVehiculosActivity,
                    android.R.layout.simple_spinner_item, todas
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spIdModelo!!.setAdapter(adapter)
                modelosCargados = true
                if (idModeloPendiente != null) seleccionarPorId(spIdModelo!!, idModeloPendiente)
                actualizarEstadoGuardar()
            }

            override fun onFailure(call: Call<ModelosResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VEHICULOS", "Fallo al cargar modelos", t)
                tvErrorGuardado!!.setText("No se pudieron cargar los modelos.")
                tvErrorGuardado!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun cargarSugerenciaId() {
        llamadaVehiculos = ApiClient.get(this).create(VehiculosApi::class.java).listar()
        llamadaVehiculos!!.enqueue(object : Callback<VehiculosResponse?> {
            override fun onResponse(
                call: Call<VehiculosResponse?>,
                r: Response<VehiculosResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                val datos = r.body()?.datos
                if (!r.isSuccessful || datos == null) {
                    tvErrorGuardado!!.setText("No se pudo generar el ID del vehículo.")
                    tvErrorGuardado!!.setVisibility(View.VISIBLE)
                    return
                }

                val ocupados = datos.mapNotNull { it?.id?.uppercase() }
                    .filter { Regex("VH[0-9]{4}").matches(it) }
                    .toSet()
                val mayor = ocupados.mapNotNull { it.substring(2).toIntOrNull() }.maxOrNull() ?: 0
                val numero = ((mayor + 1)..9999).firstOrNull { "VH%04d".format(Locale.US, it) !in ocupados }
                    ?: (1..mayor).firstOrNull { "VH%04d".format(Locale.US, it) !in ocupados }
                if (numero == null) {
                    tvErrorGuardado!!.setText("Se agotaron los IDs automáticos de vehículo.")
                    tvErrorGuardado!!.setVisibility(View.VISIBLE)
                    return
                }

                idVehiculoSugerido = "VH%04d".format(Locale.US, numero)
                etId!!.setText(idVehiculoSugerido)
                idVehiculoCargado = true
                tvErrorGuardado!!.setVisibility(View.GONE)
                actualizarEstadoGuardar()
            }

            override fun onFailure(call: Call<VehiculosResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VEHICULOS", "Fallo al sugerir ID", t)
                tvErrorGuardado!!.setText("No se pudo generar el ID del vehículo.")
                tvErrorGuardado!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun actualizarEstadoGuardar() {
        btnGuardar?.isEnabled = modelosCargados && if (esCambio) vehiculoCargado else idVehiculoCargado
    }

    private fun seleccionarPorId(spinner: Spinner, id: String?) {
        if (id == null || spinner.getAdapter() == null) return
        for (i in 0..<spinner.getCount()) {
            val item = spinner.getItemAtPosition(i)
            if (item is Opcion && id == item.id) {
                spinner.setSelection(i)
                return
            }
        }
    }

    private fun valor(s: String?): String {
        return if (s != null) s else ""
    }

    // Si la base devuelve "2026-03-15 00:00:00", se queda con "2026-03-15"
    private fun soloFecha(s: String?): String {
        if (s == null) return ""
        return if (s.length > 10) s.substring(0, 10) else s
    }

    // Selecciona en el spinner el elemento cuyo texto coincide
    private fun seleccionar(sp: Spinner, texto: String?) {
        if (texto == null) return
        for (i in 0..<sp.getCount()) {
            if (texto.equals(sp.getItemAtPosition(i).toString(), ignoreCase = true)) {
                sp.setSelection(i)
                return
            }
        }
    }

    private fun restablecer() {
        limpiar(etSerie, etFechaFab, etPrecio, etKm, etFechaEntrada)
        if (!esCambio) etId!!.setText(idVehiculoSugerido ?: "")
        spIdModelo!!.setSelection(0)
        spTipo!!.setSelection(0)
        spEstado!!.setSelection(0)
        tvErrorGuardado!!.setVisibility(View.GONE)
    }

    private fun guardar() {
        var ok = true
        for (campo in arrayOf<EditText?>(
            etId,
            etSerie,
            etFechaFab,
            etPrecio,
            etKm,
            etFechaEntrada
        )) {
            ok = ok and requerido(campo)
        }
        if (texto(etId).length != 6) {
            etId!!.setError("Debe tener 6 caracteres")
            ok = false
        }
        if (texto(etSerie).length != 17) {
            etSerie!!.setError("Debe tener 17 caracteres")
            ok = false
        }
        if (spTipo!!.getSelectedItemPosition() == 0) {
            toast("Selecciona el tipo.")
            ok = false
        }

        var idModelo = 0
        var km = 0
        var precio = 0.0
        val opcionModelo = spIdModelo!!.getSelectedItem()
        if (opcionModelo is Opcion && opcionModelo.id != null) {
            try {
                idModelo = opcionModelo.id.toInt()
            } catch (e: NumberFormatException) {
                ok = false
            }
        } else {
            ok = false
        }
        try {
            km = texto(etKm).toInt()
        } catch (e: NumberFormatException) {
            etKm!!.setError("Debe ser un número entero")
            ok = false
        }
        try {
            precio = texto(etPrecio).replace(",", "").toDouble()
        } catch (e: NumberFormatException) {
            etPrecio!!.setError("Precio no válido")
            ok = false
        }

        if (!ok) {
            tvErrorGuardado!!.setText("Revisa los campos marcados.")
            tvErrorGuardado!!.setVisibility(View.VISIBLE)
            return
        }

        tvErrorGuardado!!.setVisibility(View.GONE)
        btnGuardar!!.setEnabled(false)

        val datos = VehiculoRequest(
            if (esCambio) null else texto(etId), texto(etSerie), idModelo,
            texto(etFechaFab), precio, km, texto(etFechaEntrada),
            spTipo!!.getSelectedItem().toString(),
            spEstado!!.getSelectedItem().toString()
        )

        val api = ApiClient.get(this).create<VehiculosApi>(VehiculosApi::class.java)
        llamadaActual = if (esCambio) api.actualizar(idVehiculo, datos) else api.crear(datos)
        llamadaActual!!.enqueue(object : Callback<ResultadoResponse?> {
            override fun onResponse(
                call: Call<ResultadoResponse?>,
                r: Response<ResultadoResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)

                if (r.isSuccessful()) {
                    toast("Vehículo guardado correctamente.")
                    irA(VehiculosActivity::class.java)
                } else {
                    mostrarErrorServidor(leerError(r), r.code())
                }
            }

            override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)
                Log.e("FORM_VEHICULOS", "Fallo de red", t)
                tvErrorGuardado!!.setText("No se pudo conectar con el servidor.")
                tvErrorGuardado!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun leerError(r: Response<ResultadoResponse?>): ResultadoResponse? {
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

    private fun mostrarErrorServidor(cuerpo: ResultadoResponse?, codigo: Int) {
        val sb = StringBuilder()
        if (cuerpo != null && cuerpo.error != null) sb.append(cuerpo.error)
        else sb.append("No se pudo guardar (código ").append(codigo).append(").")

        val erroresObj = cuerpo?.errores
        if (erroresObj != null && erroresObj.isJsonObject()) {
            val obj = erroresObj.getAsJsonObject()
            for (clave in obj.keySet()) {
                val v = obj.get(clave)
                sb.append("\n• ").append(if (v.isJsonPrimitive()) v.getAsString() else v.toString())
            }
        }
        tvErrorGuardado!!.setText(sb.toString())
        tvErrorGuardado!!.setVisibility(View.VISIBLE)
    }

    override fun onDestroy() {
        if (llamadaActual != null) llamadaActual!!.cancel()
        if (llamadaCarga != null) llamadaCarga!!.cancel()
        if (llamadaModelos != null) llamadaModelos!!.cancel()
        if (llamadaVehiculos != null) llamadaVehiculos!!.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID: String = "id"
    }
}
