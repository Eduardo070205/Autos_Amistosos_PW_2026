package com.example.autos_amistosos_app.ui.base;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.text.InputType;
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

import com.example.autos_amistosos_app.ui.login.LoginActivity;
import com.example.autos_amistosos_app.ui.modelos.ModelosActivity;
import com.example.autos_amistosos_app.ui.panel.PanelActivity;
import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.vehiculos.VehiculosActivity;
import com.example.autos_amistosos_app.ui.ventas.VentasActivity;
import com.example.autos_amistosos_app.data.sesion.Sesion;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;
import java.util.Locale;

/**
 * Pantalla base: contiene el menú lateral (botón de menú, opciones, cerrar sesión)
 * y utilidades comunes. Todas las pantallas con menú heredan de esta clase.
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected DrawerLayout drawerLayout;
    protected Sesion sesion;

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        aplicarMayusculas(getWindow().getDecorView());
    }

    private void aplicarMayusculas(View vista) {
        if (vista instanceof EditText) {
            EditText campo = (EditText) vista;
            int tipo = campo.getInputType();
            int clase = tipo & InputType.TYPE_MASK_CLASS;
            int variacion = tipo & InputType.TYPE_MASK_VARIATION;
            boolean esContrasena = clase == InputType.TYPE_CLASS_TEXT
                    && (variacion == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variacion == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variacion == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD);
            if (!esContrasena && clase == InputType.TYPE_CLASS_TEXT) {
                InputFilter[] filtros = campo.getFilters();
                for (InputFilter filtro : filtros) {
                    if (filtro instanceof InputFilter.AllCaps) return;
                }
                InputFilter[] nuevos = new InputFilter[filtros.length + 1];
                System.arraycopy(filtros, 0, nuevos, 0, filtros.length);
                nuevos[filtros.length] = new InputFilter.AllCaps();
                campo.setFilters(nuevos);
            }
            return;
        }
        if (vista instanceof ViewGroup) {
            ViewGroup grupo = (ViewGroup) vista;
            for (int i = 0; i < grupo.getChildCount(); i++) {
                aplicarMayusculas(grupo.getChildAt(i));
            }
        }
    }

    /** Llamar en onCreate DESPUÉS de setContentView(). */
    protected void configurarMenu() {
        sesion = new Sesion(this);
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

    protected void ocultarBarrasSistema() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat c =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        c.hide(WindowInsetsCompat.Type.systemBars());
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) ocultarBarrasSistema();   // se vuelven a ocultar tras un diálogo o el teclado
    }
}
