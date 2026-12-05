package com.example.autosamistosos;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.autos_amistosos_app.LoginActivity;
import com.example.autos_amistosos_app.ModelosActivity;
import com.example.autos_amistosos_app.PanelActivity;
import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.VehiculosActivity;
import com.example.autos_amistosos_app.VentasActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;
import java.util.Locale;

/**
 * Pantalla base: contiene el menú lateral (botón de menú, opciones, cerrar sesión)
 * y utilidades comunes. Todas las pantallas con menú heredan de esta clase.
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;
    protected com.example.autosamistosos.Sesion sesion;

    /** Llamar en onCreate DESPUÉS de setContentView(). */
    protected void configurarMenu() {
        sesion = new com.example.autosamistosos.Sesion(this);
        drawerLayout = findViewById(R.id.drawerLayout);

        // Botón de la barra superior
        findViewById(R.id.btnMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        // Botón "atrás": si el menú está abierto, solo lo cierra
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        // Opciones que ya tienen pantalla
        enlazar(R.id.navPanel, PanelActivity.class);
        enlazar(R.id.navModelos, ModelosActivity.class);
        enlazar(R.id.navVehiculos, VehiculosActivity.class);
        enlazar(R.id.navVentas, VentasActivity.class);

        // Opciones que todavía no tienen pantalla
        pendiente(R.id.navClientes, "Clientes");
        pendiente(R.id.navFinanciamiento, "Financiamiento");
        pendiente(R.id.navPruebas, "Pruebas de manejo");
        pendiente(R.id.navCitas, "Citas");
        pendiente(R.id.navReportes, "Reportes");
        pendiente(R.id.navConfiguracion, "Configuración");

        // "Registrar usuario" solo lo ve un administrador
        View registrar = findViewById(R.id.navRegistrarUsuario);
        registrar.setVisibility(sesion.esAdministrador() ? View.VISIBLE : View.GONE);
        pendiente(R.id.navRegistrarUsuario, "Registrar usuario");

        findViewById(R.id.navCerrarSesion).setOnClickListener(v -> confirmarCierreSesion());

        // Tarjeta de usuario del menú
        View sideUser = findViewById(R.id.sideUser);
        if (sesion.nombre().isEmpty()) {
            sideUser.setVisibility(View.GONE);
        } else {
            ((TextView) findViewById(R.id.tvNombreSidebar)).setText(sesion.nombre());
            ((TextView) findViewById(R.id.tvInicialesSidebar)).setText(sesion.iniciales());
        }
    }

    private void enlazar(int idVista, Class<? extends Activity> destino) {
        findViewById(idVista).setOnClickListener(v -> irA(destino));
    }

    private void pendiente(int idVista, String nombre) {
        findViewById(idVista).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            toast(nombre + " estará disponible próximamente.");
        });
    }

    /** Navega a una pantalla principal. Si ya existe en la pila, vuelve a ella. */
    protected void irA(Class<? extends Activity> destino) {
        if (drawerLayout != null) drawerLayout.closeDrawer(GravityCompat.START);
        if (destino.equals(getClass())) return;   // ya estamos aquí

        Intent intent = new Intent(this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);

        // Entre secciones (no hacia el panel) se cierra la actual para no acumular pantallas
        if (!(this instanceof PanelActivity) && !destino.equals(PanelActivity.class)) {
            finish();
        }
    }

    private void confirmarCierreSesion() {
        drawerLayout.closeDrawer(GravityCompat.START);
        new MaterialAlertDialogBuilder(this)
                .setTitle("¿Cerrar sesión?")
                .setMessage("Tendrás que iniciar sesión de nuevo para entrar al panel.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Cerrar sesión", (d, w) -> {
                    sesion.cerrar();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .show();
    }

    // ---------------- utilidades ----------------

    protected void toast(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    /** Crea un diálogo con uno de los layouts dialog_*.xml (fondo transparente, 92% del ancho). */
    protected Dialog crearDialogo(int layoutRes) {
        Dialog dialogo = new Dialog(this);
        dialogo.setContentView(layoutRes);
        Window ventana = dialogo.getWindow();
        if (ventana != null) {
            ventana.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int ancho = (int) (getResources().getDisplayMetrics().widthPixels * 0.92);
            ventana.setLayout(ancho, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dialogo;
    }

    /** Hace que un EditText de solo lectura abra un selector de fecha (formato yyyy-MM-dd). */
    protected void configurarFecha(EditText campo) {
        campo.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this,
                    (vista, anio, mes, dia) ->
                            campo.setText(String.format(Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia)),
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    protected String texto(EditText campo) {
        return campo.getText().toString().trim();
    }

    protected boolean requerido(EditText campo) {
        if (texto(campo).isEmpty()) {
            campo.setError("Campo obligatorio");
            return false;
        }
        return true;
    }

    protected void limpiar(EditText... campos) {
        for (EditText campo : campos) {
            campo.setText("");
            campo.setError(null);
        }
    }
}
