package com.example.autos_amistosos_app.ui.login

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.api.ApiClient
import com.example.autos_amistosos_app.data.api.AuthApi
import com.example.autos_amistosos_app.data.model.login.LoginRequest
import com.example.autos_amistosos_app.data.model.login.LoginResponse
import com.example.autos_amistosos_app.data.sesion.Sesion
import com.example.autos_amistosos_app.ui.panel.PanelActivity
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {
    private var etEmail: EditText? = null
    private var etPassword: EditText? = null
    private var tvError: TextView? = null
    private var btnIngresar: Button? = null
    private var llamadaActual: Call<LoginResponse?>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Si ya hay sesión guardada, entra directo al panel
        if (Sesion(this).activa()) {
            abrirPanel()
            return
        }

        setContentView(R.layout.activity_login)

        etEmail = findViewById<EditText>(R.id.etEmail)
        etPassword = findViewById<EditText>(R.id.etPassword)
        tvError = findViewById<TextView>(R.id.tvError)
        btnIngresar = findViewById<Button>(R.id.btnIngresar)

        btnIngresar!!.setOnClickListener(View.OnClickListener { v: View? -> iniciarSesion() })

        // Estos enlaces aún no tienen pantalla
        findViewById<View?>(R.id.tvOlvidaste)!!.setOnClickListener(View.OnClickListener { v: View? ->
            proximamente(
                "Recuperar contraseña"
            )
        })
        findViewById<View?>(R.id.tvRegistro)!!.setOnClickListener(View.OnClickListener { v: View? ->
            proximamente(
                "Registro"
            )
        })
        findViewById<View?>(R.id.tvVolverInicio)!!.setOnClickListener(View.OnClickListener { v: View? ->
            proximamente(
                "Inicio"
            )
        })
        findViewById<View?>(R.id.btnCatalogo)!!.setOnClickListener(View.OnClickListener { v: View? ->
            proximamente(
                "El catálogo"
            )
        })
    }

    private fun iniciarSesion() {
        val email = etEmail!!.getText().toString().trim { it <= ' ' }
        val password = etPassword!!.getText().toString()

        if (email.isEmpty() || password.isEmpty()) {
            mostrarError("Ingresa tu correo y tu contraseña.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarError("El correo electrónico no es válido.")
            return
        }
        tvError!!.setVisibility(View.GONE)
        mostrarCargando(true)

        val api = ApiClient.get(this).create<AuthApi>(AuthApi::class.java)
        llamadaActual = api.login(LoginRequest(email, password))
        llamadaActual!!.enqueue(object : Callback<LoginResponse?> {
            override fun onResponse(
                call: Call<LoginResponse?>,
                respuesta: Response<LoginResponse?>
            ) {
                if (isFinishing() || isDestroyed()) return
                mostrarCargando(false)

                // En un 401 el cuerpo viene en errorBody(), no en body()
                val cuerpo =
                    if (respuesta.isSuccessful()) respuesta.body() else leerError(respuesta)

                val token = cuerpo?.token
                val datos = cuerpo?.datos
                val mensaje = cuerpo?.mensaje
                val correcto = respuesta.isSuccessful() && !token.isNullOrEmpty()

                if (correcto) {
                    val nombre = datos?.nombre ?: ""
                    val rol = datos?.rol ?: ""
                    sesionIniciada(token, nombre, rol)
                } else if (!mensaje.isNullOrEmpty()) {
                    mostrarError(mensaje)
                } else {
                    mostrarError("No se pudo iniciar sesión (código " + respuesta.code() + ").")
                }
            }

            override fun onFailure(call: Call<LoginResponse?>, error: Throwable) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return
                mostrarCargando(false)
                Log.e("LOGIN", "Fallo de red", error)
                mostrarError("No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.")
            }
        })
    }

    private fun leerError(respuesta: Response<LoginResponse?>): LoginResponse? {
        try {
            if (respuesta.errorBody() != null) {
                return Gson().fromJson<LoginResponse?>(
                    respuesta.errorBody()!!.string(),
                    LoginResponse::class.java
                )
            }
        } catch (ignorada: Exception) {
            // el servidor no devolvió JSON válido
        }
        return null
    }

    private fun sesionIniciada(token: String?, nombre: String?, rol: String?) {
        Sesion(this).guardar(token, nombre, rol)
        abrirPanel()
    }

    private fun abrirPanel() {
        startActivity(Intent(this, PanelActivity::class.java))
        finish() // para que "atrás" no regrese al login
    }

    private fun mostrarCargando(cargando: Boolean) {
        btnIngresar!!.setEnabled(!cargando)
        btnIngresar!!.setText(if (cargando) "Ingresando…" else "Ingresar")
    }

    private fun mostrarError(mensaje: String?) {
        tvError!!.setText(mensaje)
        tvError!!.setVisibility(View.VISIBLE)
    }

    private fun proximamente(nombre: String?) {
        Toast.makeText(this, nombre + " estará disponible próximamente.", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        if (llamadaActual != null) llamadaActual!!.cancel()
        super.onDestroy()
    }
}
