package com.example.autos_amistosos_app.ui.modelos

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.TextView
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.ModelosApi
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.modelos.ModeloDetalleResponse
import com.example.autos_amistosos_app.data.model.modelos.ModeloRequest
import com.example.autos_amistosos_app.ui.base.BaseActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/** Alta (sin extras) o modificación (con EXTRA_ID) de un modelo.  */
class FormModelosActivity : BaseActivity() {
    private var idModelo = -1 // -1 = alta
    private var esCambio = false
    private var etNombre: EditText? = null
    private var etFabricante: EditText? = null
    private var etAnio: EditText? = null
    private var etPais: EditText? = null
    private var etCilindros: EditText? = null
    private var etPuertas: EditText? = null
    private var etPeso: EditText? = null
    private var etPasajeros: EditText? = null
    private var etColor: EditText? = null
    private var tvErrorGuardado: TextView? = null

    private var llamadaCarga: Call<ModeloDetalleResponse?>? = null

    private var llamadaActual: Call<ResultadoResponse?>? = null
    private var btnGuardar: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_formulario_modelo)
        configurarMenu()

        idModelo = getIntent().getIntExtra(EXTRA_ID, -1)
        esCambio = idModelo != -1

        val titulo = if (esCambio) "Modificar modelo" else "Agregar modelo"
        (findViewById<View?>(R.id.tvTituloTopbar) as TextView).setText(titulo)
        (findViewById<View?>(R.id.tvTituloPagina) as TextView).setText(titulo)

        etNombre = findViewById<EditText>(R.id.etNombreModelo)
        etFabricante = findViewById<EditText>(R.id.etFabricante)
        etAnio = findViewById<EditText>(R.id.etAnio)
        etPais = findViewById<EditText>(R.id.etPais)
        etCilindros = findViewById<EditText>(R.id.etCilindros)
        etPuertas = findViewById<EditText>(R.id.etPuertas)
        etPeso = findViewById<EditText>(R.id.etPeso)
        etPasajeros = findViewById<EditText>(R.id.etPasajeros)
        etColor = findViewById<EditText>(R.id.etColor)
        tvErrorGuardado = findViewById<TextView>(R.id.tvErrorGuardado)

        findViewById<View?>(R.id.btnVolverModelos)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                ModelosActivity::class.java
            )
        })
        findViewById<View?>(R.id.btnRestablecer)!!.setOnClickListener(View.OnClickListener { v: View? -> restablecer() })
        btnGuardar = findViewById<View>(R.id.btnGuardarModelo)
        btnGuardar!!.setOnClickListener(View.OnClickListener { v: View? -> guardar() })

        if (esCambio) {
            cargarModelo()
        }
    }

    private fun cargarModelo() {
        btnGuardar!!.setEnabled(false) // no guardar hasta que se carguen los datos
        llamadaCarga =
            ApiClient.get(this).create(ModelosApi::class.java).obtener(idModelo)
        llamadaCarga!!.enqueue(object : Callback<ModeloDetalleResponse?> {
            override fun onResponse(
                call: Call<ModeloDetalleResponse?>,
                r: Response<ModeloDetalleResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return

                val m = r.body()?.datos
                if (!r.isSuccessful() || r.body() == null || m == null) {
                    val msg = if (r.code() == 404)
                        "El modelo no existe."
                    else
                        "No se pudo cargar el modelo (código " + r.code() + ")."
                    tvErrorGuardado!!.setText(msg)
                    tvErrorGuardado!!.setVisibility(View.VISIBLE)
                    return  // el botón queda deshabilitado
                }
                etNombre!!.setText(valor(m.nombre))
                etFabricante!!.setText(valor(m.fabricante))
                etAnio!!.setText(valor(m.anio))
                etPais!!.setText(valor(m.pais))
                etCilindros!!.setText(valor(m.cilindros))
                etPuertas!!.setText(valor(m.puertas))
                etPeso!!.setText(valor(m.peso))
                etPasajeros!!.setText(valor(m.pasajeros))
                etColor!!.setText(valor(m.color))
                btnGuardar!!.setEnabled(true)
            }

            override fun onFailure(call: Call<ModeloDetalleResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                Log.e("FORM_MODELOS", "Fallo de red al cargar", t)
                tvErrorGuardado!!.setText("No se pudo conectar con el servidor.")
                tvErrorGuardado!!.setVisibility(View.VISIBLE)
            }
        })
    }

    private fun valor(s: String?): String {
        return if (s != null) s else ""
    }

    private fun restablecer() {
        limpiar(
            etNombre,
            etFabricante,
            etAnio,
            etPais,
            etCilindros,
            etPuertas,
            etPasajeros,
            etColor
        )
        etPeso!!.setText("0.00")
        tvErrorGuardado!!.setVisibility(View.GONE)
    }

    private fun guardar() {
        var ok = true
        for (campo in arrayOf<EditText?>(
            etNombre, etFabricante, etAnio, etPais,
            etCilindros, etPuertas, etPeso, etPasajeros, etColor
        )) {
            ok = ok and requerido(campo)
        }
        if (!ok) {
            tvErrorGuardado!!.setText("Revisa los campos marcados.")
            tvErrorGuardado!!.setVisibility(View.VISIBLE)
            return
        }
        tvErrorGuardado!!.setVisibility(View.GONE)
        btnGuardar!!.setEnabled(false)

        val datos = ModeloRequest(
            etNombre!!.getText().toString().trim { it <= ' ' },
            etFabricante!!.getText().toString().trim { it <= ' ' },
            etAnio!!.getText().toString().trim { it <= ' ' },
            etPais!!.getText().toString().trim { it <= ' ' },
            etCilindros!!.getText().toString().trim { it <= ' ' },
            etPuertas!!.getText().toString().trim { it <= ' ' },
            etPeso!!.getText().toString().trim { it <= ' ' },
            etPasajeros!!.getText().toString().trim { it <= ' ' },
            etColor!!.getText().toString().trim { it <= ' ' })

        val api = ApiClient.get(this).create<ModelosApi>(ModelosApi::class.java)
        llamadaActual = if (esCambio) api.actualizar(idModelo, datos) else api.crear(datos)

        llamadaActual!!.enqueue(object : Callback<ResultadoResponse?> {
            override fun onResponse(
                call: Call<ResultadoResponse?>,
                r: Response<ResultadoResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)

                val cuerpo = if (r.isSuccessful()) r.body() else leerError(r)
                val exito = r.isSuccessful() && cuerpo != null && (cuerpo.alta || cuerpo.cambio)

                if (exito) {
                    toast("Modelo guardado correctamente.")
                    irA(ModelosActivity::class.java)
                } else {
                    mostrarErrorServidor(cuerpo, r.code())
                }
            }

            override fun onFailure(call: Call<ResultadoResponse?>, t: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                btnGuardar!!.setEnabled(true)
                Log.e("FORM_MODELOS", "Fallo de red", t)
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

        // Si la validación del servidor devolvió detalle por campo, se agrega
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
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID: String = "id"
    }
}