package com.example.autos_amistosos_app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.autos_amistosos_app.PanelActivity;
import com.example.autos_amistosos_app.R;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Si ya hay sesión guardada, entra directo al panel
        if (new com.example.autosamistosos.Sesion(this).activa()) {
            abrirPanel();
            return;
        }

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tvError = findViewById(R.id.tvError);

        findViewById(R.id.btnIngresar).setOnClickListener(v -> iniciarSesion());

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

        // TODO: reemplazar por la llamada a tu API (equivale a usuarios_login_procesar.php).
        //       Si responde error -> mostrarError(mensaje). Si responde bien -> sesionIniciada(...)
        //
        // SOLO PARA PRUEBAS: entra sin verificar las credenciales. Bórralo al conectar la API.
        sesionIniciada("token-de-prueba", "Usuario de prueba", "Administrador");
    }

    /** Llamar cuando la API confirme el inicio de sesión. */
    private void sesionIniciada(String token, String nombre, String rol) {
        new com.example.autosamistosos.Sesion(this).guardar(token, nombre, rol);
        abrirPanel();
    }

    private void abrirPanel() {
        startActivity(new Intent(this, PanelActivity.class));
        finish();   // para que "atrás" no regrese al login
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }

    private void proximamente(String nombre) {
        Toast.makeText(this, nombre + " estará disponible próximamente.", Toast.LENGTH_SHORT).show();
    }
}