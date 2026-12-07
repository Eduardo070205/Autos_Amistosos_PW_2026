package com.example.autos_amistosos_app.ui.ventas

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.CatalogosApi
import com.example.autos_amistosos_app.data.api.VehiculosApi
import com.example.autos_amistosos_app.data.api.VentasApi
import com.example.autos_amistosos_app.data.model.base.Opcion
import com.example.autos_amistosos_app.data.model.base.PersonasResponse
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse.VehiculoJson
import com.example.autos_amistosos_app.data.model.ventas.VentaDetalleResponse
import com.example.autos_amistosos_app.data.model.ventas.VentaRequest
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

/** Alta (sin extras) o modificación (con EXTRA_ID) de una venta.  */
class FormVentasActivity : BaseActivity() {
    private var idVenta = -1 // -1 = alta
    private var esCambio = false
    private var etFecha: EditText? = null
    private var etPrecioFinal: EditText? = null
    private var spCliente: Spinner? = null
    private var spVehiculo: Spinner? = null
    private var spEmpleado: Spinner? = null
    private var spFormaPago: Spinner? = null
    private var tvErrores: TextView? = null
    private var llamadaActual: Call<ResultadoResponse?>? = null
    private var llamadaVehiculos: Call<VehiculosResponse?>? = null
    private var btnGuardar: View? = null
    private val vehiculosDisponibles: MutableList<VehiculoJson> = ArrayList<VehiculoJson>()
    private var llamadaClientes: Call<PersonasResponse?>? = null
    private var llamadaEmpleados: Call<PersonasResponse?>? = null
    private var llamadaCarga: Call<VentaDetalleResponse?>? = null
    private var llamadaVehiculoVenta: Call<VehiculoDetalleResponse?>? = null
    private var ventaCargada: VentaDetalleResponse.Venta? = null
    private var seleccionAplicada = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_formulario_venta)
        configurarMenu()

        idVenta = getIntent().getIntExtra(EXTRA_ID, -1)
        esCambio = idVenta != -1

        etFecha = findViewById<EditText>(R.id.etFechaVenta)
        etPrecioFinal = findViewById<EditText>(R.id.etPrecioFinal)
        spCliente = findViewById<Spinner>(R.id.spCliente)
        spVehiculo = findViewById<Spinner>(R.id.spVehiculo)
        spEmpleado = findViewById<Spinner>(R.id.spEmpleado)
        spFormaPago = findViewById<Spinner>(R.id.spFormaPago)
        tvErrores = findViewById<TextView>(R.id.tvErroresVenta)

        configurarFecha(etFecha)

        // Textos según el modo (alta / modificación)
        val titulo = if (esCambio) "Modificar venta" else "Registrar venta"
        (findViewById<View?>(R.id.tvTituloTopbar) as TextView).setText(titulo)
        (findViewById<View?>(R.id.tvTituloCard) as TextView).setText(if (esCambio) titulo + " #" + idVenta else titulo)
        (findViewById<View?>(R.id.btnGuardarVenta) as Button).setText(if (esCambio) "Guardar cambios" else "Guardar venta")

        val btnSecundario = findViewById<Button>(R.id.btnSecundario)
        if (esCambio) {
            btnSecundario.setText("Cancelar")
            btnSecundario.setOnClickListener(View.OnClickListener { v: View? -> irA(VentasActivity::class.java) })
        } else {
            btnSecundario.setText("Limpiar formulario")
            btnSecundario.setOnClickListener(View.OnClickListener { v: View? -> limpiarFormulario() })
        }

        findViewById<View?>(R.id.btnVolverVentas)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                VentasActivity::class.java
            )
        })
        btnGuardar = findViewById<View>(R.id.btnGuardarVenta)
        btnGuardar!!.setOnClickListener(View.OnClickListener { v: View? -> guardar() })

        if (!esCambio) cargarVehiculosDisponibles()
        cargarPersonas()



        if (esCambio) {
            cargarVenta()
        }
    }

    private fun cargarPersonas() {
        val api = ApiClient.get(this).create<CatalogosApi>(CatalogosApi::class.java)

        llamadaClientes = api.clientes()
        llamadaClientes!!.enqueue(
            callbackPersonas(
                spCliente!!,
                "Selecciona un cliente",
                "clientes"
            )
        )

        llamadaEmpleados = api.empleados()
        llamadaEmpleados!!.enqueue(
            callbackPersonas(
                spEmpleado!!,
                "Selecciona un empleado",
                "empleados"
            )
        )
    }

    private fun callbackPersonas(
        sp: Spinner,
        placeholder: String?,
        nombre: String?
    ): Callback<PersonasResponse?> {
        return object : Callback<PersonasResponse?> {
            override fun onResponse(call: Call<PersonasResponse?>, r: Response<PersonasResponse?>) {
                if (isFinishing() || isDestroyed()) return
                if (!r.isSuccessful() || r.body() == null || r.body()!!.datos == null) {
                    tvErrores!!.setText("No se pudieron cargar los " + nombre + " (código " + r.code() + ").")
                    tvErrores!!.setVisibility(View.VISIBLE)
                    return
                }
                val opciones: MutableList<Opcion?> = ArrayList<Opcion?>()
                val lista = r.body()?.datos
                if (lista != null) {
                    for (p in lista) {
                        if (p == null) continue
                        val n = if (p.nombre != null) p.nombre else ""
                        opciones.add(Opcion(p.id, n + " · " + p.id))
                    }
                }
                llenarSpinner(sp, placeholder, opciones)
                aplicarSeleccion()
            }

            override fun onFailure(call: Call<PersonasResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VENTAS", "Fallo al cargar " + nombre, t)
                tvErrores!!.setText("No se pudieron cargar los " + nombre + ".")
                tvErrores!!.setVisibility(View.VISIBLE)
            }
        }
    }

    private fun cargarVenta() {
        btnGuardar!!.setEnabled(false) // no guardar hasta que todo esté cargado
        llamadaCarga =
            ApiClient.get(this).create(VentasApi::class.java).obtener(idVenta)
        llamadaCarga!!.enqueue(object : Callback<VentaDetalleResponse?> {
            override fun onResponse(
                call: Call<VentaDetalleResponse?>,
                r: Response<VentaDetalleResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return

                val v = r.body()?.datos
                if (!r.isSuccessful() || r.body() == null || v == null) {
                    val msg = if (r.code() == 404)
                        "La venta ya no existe."
                    else
                        "No se pudo cargar la venta (código " + r.code() + ")."
                    mostrarErrorEdicion(msg)
                    return
                }

                if (v.estado != null && "Activa" != v.estado) {
                    mostrarErrorEdicion("La venta ya fue cancelada.")
                    return
                }

                ventaCargada = v
                etFecha!!.setText(soloFecha(v.fecha))
                etPrecioFinal!!.setText(valor(v.precio))
                seleccionar(spFormaPago!!, v.formaPago)
                cargarVehiculoDeVenta(v.idVehiculo)
                aplicarSeleccion()
            }

            override fun onFailure(call: Call<VentaDetalleResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VENTAS", "Fallo de red al cargar", t)
                tvErrores!!.setText("No se pudo conectar con el servidor.")
                tvErrores!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun mostrarErrorEdicion(msg: String?) {
        val tv = findViewById<TextView>(R.id.tvErrorEdicion)
        tv.setText(msg)
        tv.setVisibility(View.VISIBLE)
        findViewById<View?>(R.id.cardFormularioVenta)!!.setVisibility(View.GONE)
    }

    /** El vehículo de una venta no cambia: el spinner solo tiene ese vehículo y queda bloqueado.  */
    private fun cargarVehiculoDeVenta(idVehiculo: String?) {
        if (idVehiculo == null) return
        llamadaVehiculoVenta = ApiClient.get(this).create(VehiculosApi::class.java)
            .obtener(idVehiculo)
        llamadaVehiculoVenta!!.enqueue(object : Callback<VehiculoDetalleResponse?> {
            override fun onResponse(
                call: Call<VehiculoDetalleResponse?>,
                r: Response<VehiculoDetalleResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return

                var serie = ""
                var modelo = ""
                var estado = ""
                var precio = ""
                val x = r.body()?.datos
                if (r.isSuccessful() && r.body() != null && x != null) {
                    serie = valor(x.serie)
                    modelo = "Modelo #" + valor(x.idModelo)
                    estado = valor(x.estado)
                    try {
                        precio = String.format(Locale.US, "$%,.2f", valor(x.precio).toDouble())
                    } catch (e: NumberFormatException) {
                        precio = valor(x.precio)
                    }
                }

                val unica: MutableList<Opcion?> = ArrayList<Opcion?>()
                unica.add(Opcion(idVehiculo, idVehiculo + " · " + serie))
                val a = ArrayAdapter<Opcion?>(
                    this@FormVentasActivity,
                    android.R.layout.simple_spinner_item, unica
                )
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spVehiculo!!.setAdapter(a)
                spVehiculo!!.setEnabled(false)

                (findViewById<View?>(R.id.tvFichaModelo) as TextView).setText(modelo)
                (findViewById<View?>(R.id.tvFichaVin) as TextView).setText(serie)
                (findViewById<View?>(R.id.tvFichaEstado) as TextView).setText(estado)
                (findViewById<View?>(R.id.tvFichaPrecio) as TextView).setText(precio)
                aplicarSeleccion()
            }

            override fun onFailure(call: Call<VehiculoDetalleResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VENTAS", "Fallo al cargar el vehículo", t)
                tvErrores!!.setText("No se pudo cargar el vehículo de la venta.")
                tvErrores!!.setVisibility(View.VISIBLE)
            }
        })
    }

    /** Cliente, empleado y vehículo llegan por llamadas distintas; cuando ya están todos, se selecciona.  */
    private fun aplicarSeleccion() {
        if (!esCambio || seleccionAplicada || ventaCargada == null) return
        if (spCliente!!.getAdapter() == null || spEmpleado!!.getAdapter() == null || spVehiculo!!.getAdapter() == null) return

        seleccionarPorId(spCliente!!, ventaCargada!!.idCliente)
        seleccionarPorId(spEmpleado!!, ventaCargada!!.idEmpleado)
        seleccionAplicada = true
        btnGuardar!!.setEnabled(true)
    }

    private fun seleccionarPorId(sp: Spinner, id: String?) {
        if (id == null) return
        for (i in 0..<sp.getCount()) {
            val o = sp.getItemAtPosition(i)
            if (o is Opcion && id == o.id) {
                sp.setSelection(i)
                return
            }
        }
    }

    private fun seleccionar(sp: Spinner, texto: String?) {
        if (texto == null) return
        for (i in 0..<sp.getCount()) {
            if (texto.equals(sp.getItemAtPosition(i).toString(), ignoreCase = true)) {
                sp.setSelection(i)
                return
            }
        }
    }

    private fun valor(s: String?): String {
        return if (s != null) s else ""
    }

    // Si la base devuelve "2026-09-02 00:00:00", se queda con "2026-09-02"
    private fun soloFecha(s: String?): String {
        if (s == null) return ""
        return if (s.length > 10) s.substring(0, 10) else s
    }

    private fun limpiarFormulario() {
        limpiar(etFecha, etPrecioFinal)
        if (spCliente!!.getAdapter() != null) spCliente!!.setSelection(0)
        if (spVehiculo!!.getAdapter() != null) spVehiculo!!.setSelection(0)
        if (spEmpleado!!.getAdapter() != null) spEmpleado!!.setSelection(0)
        spFormaPago!!.setSelection(0)
        tvErrores!!.setVisibility(View.GONE)
    }

    private fun guardar() {
        val errores = StringBuilder()

        val idCliente = idSeleccionado(spCliente!!)
        val idEmpleado = idSeleccionado(spEmpleado!!)
        val idVehiculo = idSeleccionado(spVehiculo!!)

        if (idCliente == null) errores.append("Selecciona un cliente.\n")
        if (idVehiculo == null) errores.append("Selecciona un vehículo.\n")
        if (idEmpleado == null) errores.append("Selecciona un empleado.\n")
        if (spFormaPago!!.getSelectedItemPosition() <= 0) errores.append("Selecciona una forma de pago.\n")

        val camposOk = requerido(etFecha) and requerido(etPrecioFinal)
        if (!camposOk) errores.append("Completa la fecha y el precio final.\n")

        var precio = 0.0
        try {
            precio = texto(etPrecioFinal).replace(",", "").toDouble()
        } catch (e: NumberFormatException) {
            etPrecioFinal!!.setError("Precio no válido")
            errores.append("El precio no es válido.\n")
        }

        if (errores.length > 0) {
            tvErrores!!.setText(errores.toString().trim { it <= ' ' })
            tvErrores!!.setVisibility(View.VISIBLE)
            return
        }

        tvErrores!!.setVisibility(View.GONE)
        btnGuardar!!.setEnabled(false)

        val datos = VentaRequest(
            texto(etFecha), precio, spFormaPago!!.getSelectedItem().toString(),
            idCliente, idEmpleado, idVehiculo
        )

        val api = ApiClient.get(this).create<VentasApi>(VentasApi::class.java)
        llamadaActual = if (esCambio) api.actualizar(idVenta, datos) else api.crear(datos)
        llamadaActual!!.enqueue(object : Callback<ResultadoResponse?> {
            override fun onResponse(
                call: Call<ResultadoResponse?>,
                r: Response<ResultadoResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)
                if (r.isSuccessful()) {
                    toast("Venta guardada correctamente.")
                    irA(VentasActivity::class.java)
                } else {
                    mostrarErrorServidor(leerError(r), r.code())
                }
            }

            override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)
                Log.e("FORM_VENTAS", "Fallo de red", t)
                tvErrores!!.setText("No se pudo conectar con el servidor.")
                tvErrores!!.setVisibility(View.VISIBLE)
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
        tvErrores!!.setText(sb.toString())
        tvErrores!!.setVisibility(View.VISIBLE)
    }


    /** Llena un spinner con "Selecciona…" como primera opción.  */
    private fun llenarSpinner(sp: Spinner, placeholder: String?, opciones: MutableList<Opcion?>) {
        val todas: MutableList<Opcion?> = ArrayList<Opcion?>()
        todas.add(Opcion(null, placeholder ?: ""))
        todas.addAll(opciones)
        val a = ArrayAdapter<Opcion?>(this, android.R.layout.simple_spinner_item, todas)
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sp.setAdapter(a)
    }

    private fun idSeleccionado(sp: Spinner): String? {
        val o = sp.getSelectedItem()
        return if (o is Opcion) o.id else null
    }

    private fun cargarVehiculosDisponibles() {
        llamadaVehiculos = ApiClient.get(this).create(VehiculosApi::class.java)
            .buscar("estado", "Disponible")
        llamadaVehiculos!!.enqueue(object : Callback<VehiculosResponse?> {
            override fun onResponse(
                call: Call<VehiculosResponse?>,
                r: Response<VehiculosResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                vehiculosDisponibles.clear()
                val opciones: MutableList<Opcion?> = ArrayList<Opcion?>()
                val listaVehiculos = r.body()?.datos
                if (r.isSuccessful() && r.body() != null && listaVehiculos != null) {
                    for (v in listaVehiculos) {
                        if (v != null) {
                            vehiculosDisponibles.add(v)
                            opciones.add(Opcion(v.id, v.id + " · " + v.serie))
                        }
                    }
                }
                llenarSpinner(spVehiculo!!, "Selecciona un vehículo", opciones)

                spVehiculo!!.setOnItemSelectedListener(object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                        mostrarFicha(pos - 1) // pos 0 es "Selecciona…"
                    }

                    override fun onNothingSelected(p: AdapterView<*>?) {}
                })
            }

            override fun onFailure(call: Call<VehiculosResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_VENTAS", "Fallo al cargar vehículos", t)
                tvErrores!!.setText("No se pudieron cargar los vehículos.")
                tvErrores!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun mostrarFicha(indice: Int) {
        val modelo = findViewById<TextView>(R.id.tvFichaModelo)
        val vin = findViewById<TextView>(R.id.tvFichaVin)
        val estado = findViewById<TextView>(R.id.tvFichaEstado)
        val precio = findViewById<TextView>(R.id.tvFichaPrecio)

        if (indice < 0 || indice >= vehiculosDisponibles.size) {
            modelo.setText("")
            vin.setText("")
            estado.setText("")
            precio.setText("")
            return
        }
        val v = vehiculosDisponibles.get(indice)
        modelo.setText("Modelo #" + v.idModelo)
        vin.setText(v.serie)
        estado.setText(v.estado)
        precio.setText(String.format(Locale.US, "$%,.2f", v.precio))

        // Sugiere el precio del vehículo si el campo está vacío
        if (texto(etPrecioFinal).isEmpty()) {
            etPrecioFinal!!.setText(String.format(Locale.US, "%.2f", v.precio))
        }
    }

    override fun onDestroy() {
        if (llamadaActual != null) llamadaActual!!.cancel()
        if (llamadaVehiculos != null) llamadaVehiculos!!.cancel()
        if (llamadaClientes != null) llamadaClientes!!.cancel()
        if (llamadaEmpleados != null) llamadaEmpleados!!.cancel()
        if (llamadaCarga != null) llamadaCarga!!.cancel()
        if (llamadaVehiculoVenta != null) llamadaVehiculoVenta!!.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID: String = "id"
    }
}