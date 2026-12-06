package com.example.autos_amistosos_app.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.autos_amistosos_app.ui.panel.PanelActivity;
import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.sesion.Sesion;
import com.example.autos_amistosos_app.data.api.AuthApi;
import com.example.autos_amistosos_app.data.model.login.LoginRequest;
import com.example.autos_amistosos_app.data.model.login.LoginResponse;
import com.google.gson.Gson;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private TextView tvError;
    private Button btnIngresar;
    private Call<LoginResponse> llamadaActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Si ya hay sesión guardada, entra directo al panel
        if (new Sesion(this).activa()) {
            abrirPanel();
            return;
        }

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tvError = findViewById(R.id.tvError);
        btnIngresar = findViewById(R.id.btnIngresar);

        btnIngresar.setOnClickListener(v -> iniciarSesion());

        // Estos enlaces aún no tienen pantalla
        findViewById(R.id.tvOlvidaste).setOnClickListener(v -> proximamente("Recuperar contraseña"));
        findViewById(R.id.tvRegistro).setOnClickListener(v -> proximamente("Registro"));
        findViewById(R.id.tvVolverInicio).setOnClickListener(v -> proximamente("Inicio"));
        findViewById(R.id.btnCatalogo).setOnClickListener(v -> proximamente("El catálogo"));
    }

    private void iniciarSesion() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            mostrarError("Ingresa tu correo y tu contraseña.");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarError("El correo electrónico no es válido.");
            return;
        }
        tvError.setVisibility(View.GONE);
        mostrarCargando(true);

        AuthApi api = ApiClient.get(this).create(AuthApi.class);
        llamadaActual = api.login(new LoginRequest(email, password));
        llamadaActual.enqueue(new Callback<LoginResponse>() {

            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> respuesta) {
                if (isFinishing() || isDestroyed()) return;
                mostrarCargando(false);

                // En un 401 el cuerpo viene en errorBody(), no en body()
                LoginResponse cuerpo = respuesta.isSuccessful() ? respuesta.body() : leerError(respuesta);

                boolean correcto = respuesta.isSuccessful() && cuerpo != null
                        && cuerpo.token != null && !cuerpo.token.isEmpty();

                if (correcto) {
                    String nombre = (cuerpo.datos != null && cuerpo.datos.nombre != null) ? cuerpo.datos.nombre : "";
                    String rol    = (cuerpo.datos != null && cuerpo.datos.rol != null)    ? cuerpo.datos.rol    : "";
                    sesionIniciada(cuerpo.token, nombre, rol);
                } else if (cuerpo != null && cuerpo.mensaje != null && !cuerpo.mensaje.isEmpty()) {
                    mostrarError(cuerpo.mensaje);
                } else {
                    mostrarError("No se pudo iniciar sesión (código " + respuesta.code() + ").");
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable error) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                mostrarCargando(false);
                android.util.Log.e("LOGIN", "Fallo de red", error);
                mostrarError("No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.");
            }
        });
    }

    private LoginResponse leerError(Response<LoginResponse> respuesta) {
        try {
            if (respuesta.errorBody() != null) {
                return new Gson().fromJson(respuesta.errorBody().string(), LoginResponse.class);
            }
        } catch (Exception ignorada) {
            // el servidor no devolvió JSON válido
        }
        return null;
    }

    private void sesionIniciada(String token, String nombre, String rol) {
        new Sesion(this).guardar(token, nombre, rol);
        abrirPanel();
    }

    private void abrirPanel() {
        startActivity(new Intent(this, PanelActivity.class));
        finish();   // para que "atrás" no regrese al login
    }

    private void mostrarCargando(boolean cargando) {
        btnIngresar.setEnabled(!cargando);
        btnIngresar.setText(cargando ? "Ingresando…" : "Ingresar");
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }

    private void proximamente(String nombre) {
        Toast.makeText(this, nombre + " estará disponible próximamente.", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        super.onDestroy();
    }
}
