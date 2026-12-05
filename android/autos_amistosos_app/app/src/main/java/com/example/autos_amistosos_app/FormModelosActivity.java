package com.example.autos_amistosos_app;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.example.autos_amistosos_app.ModelosActivity;
import com.example.autos_amistosos_app.R;

/** Alta (sin extras) o modificación (con EXTRA_ID) de un modelo. */
public class FormModelosActivity extends com.example.autosamistosos.BaseActivity {

    public static final String EXTRA_ID = "id";

    private int idModelo = -1;      // -1 = alta
    private boolean esCambio;
    private EditText etNombre, etFabricante, etAnio, etPais, etCilindros, etPuertas, etPeso, etPasajeros, etColor;
    private TextView tvErrorGuardado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_modelo);
        configurarMenu();

        idModelo = getIntent().getIntExtra(EXTRA_ID, -1);
        esCambio = idModelo != -1;

        String titulo = esCambio ? "Modificar modelo" : "Agregar modelo";
        ((TextView) findViewById(R.id.tvTituloTopbar)).setText(titulo);
        ((TextView) findViewById(R.id.tvTituloPagina)).setText(titulo);

        etNombre = findViewById(R.id.etNombreModelo);
        etFabricante = findViewById(R.id.etFabricante);
        etAnio = findViewById(R.id.etAnio);
        etPais = findViewById(R.id.etPais);
        etCilindros = findViewById(R.id.etCilindros);
        etPuertas = findViewById(R.id.etPuertas);
        etPeso = findViewById(R.id.etPeso);
        etPasajeros = findViewById(R.id.etPasajeros);
        etColor = findViewById(R.id.etColor);
        tvErrorGuardado = findViewById(R.id.tvErrorGuardado);

        findViewById(R.id.btnVolverModelos).setOnClickListener(v -> irA(ModelosActivity.class));
        findViewById(R.id.btnRestablecer).setOnClickListener(v -> restablecer());
        findViewById(R.id.btnGuardarModelo).setOnClickListener(v -> guardar());

        if (esCambio) {
            cargarModelo();
        }
    }

    private void cargarModelo() {
        // TODO: pedir el modelo a tu API (consultarModeloID) y rellenar los campos:
        //   etNombre.setText(...); etFabricante.setText(...); etAnio.setText(...); etPais.setText(...);
        //   etCilindros.setText(...); etPuertas.setText(...); etPeso.setText(...); etPasajeros.setText(...); etColor.setText(...);
        // Si no existe: tvErrorGuardado "El modelo no existe." y ocultar la tarjeta del formulario.
    }

    private void restablecer() {
        limpiar(etNombre, etFabricante, etAnio, etPais, etCilindros, etPuertas, etPasajeros, etColor);
        etPeso.setText("0.00");
        tvErrorGuardado.setVisibility(View.GONE);
    }

    private void guardar() {
        boolean ok = true;
        for (EditText campo : new EditText[]{etNombre, etFabricante, etAnio, etPais,
                etCilindros, etPuertas, etPeso, etPasajeros, etColor}) {
            ok &= requerido(campo);   // &= para marcar TODOS los campos vacíos
        }
        if (!ok) {
            tvErrorGuardado.setText("Revisa los campos marcados.");
            tvErrorGuardado.setVisibility(View.VISIBLE);
            return;
        }
        tvErrorGuardado.setVisibility(View.GONE);

        // TODO: enviar a tu API:
        //   esCambio ? modelos_cambios (con idModelo) : modelos_altas
        // Cuando responda bien:
        //   toast("Modelo guardado correctamente.");
        //   irA(ModelosActivity.class);
        toast("Datos válidos. Conecta la API para guardar.");
    }
}