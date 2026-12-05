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

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private TextView tvError;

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

        findViewById(R.id.btnIngresar).setOnClickListener(v -> iniciarSesion());

        // Estos enlaces aún no tienen pantalla
        findViewById(R.id.tvOlvidaste).setOnClickListener(v -> proximamente("Recuperar contraseña"));
        findViewById(R.id.tvRegistro).setOnClickListener(v -> proximamente("Registro"));
        findViewById(R.id.tvVolverInicio).setOnClickListener(v -> proximamente("Inicio"));
        findViewById(R.id.btnCatalogo).setOnClickListener(v -> proximamente("El catálogo"));
    }

    // Emulador de Android Studio
    //private static final String API_LOGIN = "http://10.0.2.2/proyecto_final_beta/backend/controllers/login_api.php";

    // Celular real (usa la IP de tu PC, la ves con ipconfig)
    private static final String API_LOGIN = "http://192.168.0.10/proyecto_final_beta/backend/controllers/login_api.php";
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

        View btn = findViewById(R.id.btnIngresar);
        btn.setEnabled(false);

        // La red NO puede usarse en el hilo principal
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("password", password);

                HttpURLConnection con = (HttpURLConnection) new URL(API_LOGIN).openConnection();
                con.setRequestMethod("POST");
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                con.setRequestProperty("Accept", "application/json");
                con.setConnectTimeout(10000);
                con.setReadTimeout(10000);
                con.setDoOutput(true);

                try (OutputStream os = con.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int codigo = con.getResponseCode();
                InputStream is = (codigo >= 400) ? con.getErrorStream() : con.getInputStream();
                String respuesta = leer(is);
                con.disconnect();

                JSONObject json = new JSONObject(respuesta);

                if (codigo == 200) {
                    String token = json.getString("access_token");
                    JSONObject datos = json.getJSONObject("datos");
                    String nombre = datos.optString("Nombre", "Usuario"); // ajusta al nombre real de la columna
                    String rol = datos.optString("Rol", "");
                    runOnUiThread(() -> sesionIniciada(token, nombre, rol));
                } else {
                    String msg = json.optString("mensaje", "Credenciales incorrectas.");
                    runOnUiThread(() -> { btn.setEnabled(true); mostrarError(msg); });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btn.setEnabled(true);
                    mostrarError("No se pudo conectar con el servidor.");
                });
            }
        }).start();
    }

    private String leer(InputStream is) throws IOException {
        if (is == null) return "{}";
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String linea;
        while ((linea = br.readLine()) != null) sb.append(linea);
        br.close();
        return sb.toString();
    }


    private void sesionIniciada(String token, String nombre, String rol) {
        new Sesion(this).guardar(token, nombre, rol);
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