package com.example.autos_amistosos_app.ui.vehiculos;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

/** Alta (sin extras) o edición (con EXTRA_ID de 6 caracteres) de un vehículo. */
public class FormVehiculosActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private String idVehiculo;      // null = alta
    private boolean esCambio;
    private EditText etId, etSerie, etIdModelo, etFechaFab, etPrecio, etKm, etFechaEntrada;
    private Spinner spTipo, spEstado;
    private TextView tvErrorGuardado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_vehiculo);
        configurarMenu();

        idVehiculo = getIntent().getStringExtra(EXTRA_ID);
        esCambio = idVehiculo != null;

        String titulo = esCambio ? "Editar vehículo" : "Agregar vehículo";
        ((TextView) findViewById(R.id.tvTituloTopbar)).setText(titulo);
        ((TextView) findViewById(R.id.tvTituloPagina)).setText(titulo);

        etId = findViewById(R.id.etIdVehiculo);
        etSerie = findViewById(R.id.etNumeroSerie);
        etIdModelo = findViewById(R.id.etIdModelo);
        etFechaFab = findViewById(R.id.etFechaFabricacion);
        etPrecio = findViewById(R.id.etPrecio);
        etKm = findViewById(R.id.etKilometraje);
        etFechaEntrada = findViewById(R.id.etFechaEntrada);
        spTipo = findViewById(R.id.spTipo);
        spEstado = findViewById(R.id.spEstado);
        tvErrorGuardado = findViewById(R.id.tvErrorGuardado);

        configurarFecha(etFechaFab);
        configurarFecha(etFechaEntrada);

        findViewById(R.id.btnVolverVehiculos).setOnClickListener(v -> irA(VehiculosActivity.class));
        findViewById(R.id.btnRestablecer).setOnClickListener(v -> restablecer());
        findViewById(R.id.btnGuardarVehiculo).setOnClickListener(v -> guardar());

        if (esCambio) {
            etId.setText(idVehiculo);
            etId.setEnabled(false);     // el ID no se puede modificar
            cargarVehiculo();
        }
    }

    private void cargarVehiculo() {
        // TODO: pedir el vehículo a tu API (consultarVehiculoID) y rellenar los campos.
        //   Para los spinners: spTipo.setSelection(1 /* Nuevo */ o 2 /* Usado */);
        //                      spEstado.setSelection(0..2) -> Disponible, Reservado, Vendido
        // Si no existe: tvErrorGuardado "El vehículo ya no existe." y ocultar la tarjeta (R.id.cardFormulario).
    }

    private void restablecer() {
        limpiar(etSerie, etIdModelo, etFechaFab, etPrecio, etKm, etFechaEntrada);
        if (!esCambio) limpiar(etId);
        spTipo.setSelection(0);
        spEstado.setSelection(0);
        tvErrorGuardado.setVisibility(View.GONE);
    }

    private void guardar() {
        boolean ok = true;
        for (EditText campo : new EditText[]{etId, etSerie, etIdModelo, etFechaFab, etPrecio, etKm, etFechaEntrada}) {
            ok &= requerido(campo);
        }
        if (texto(etId).length() != 6) { etId.setError("Debe tener 6 caracteres"); ok = false; }
        if (texto(etSerie).length() != 17) { etSerie.setError("Debe tener 17 caracteres"); ok = false; }
        if (spTipo.getSelectedItemPosition() == 0) { toast("Selecciona el tipo."); ok = false; }

        if (!ok) {
            tvErrorGuardado.setText("Revisa los campos marcados.");
            tvErrorGuardado.setVisibility(View.VISIBLE);
            return;
        }
        tvErrorGuardado.setVisibility(View.GONE);

        // TODO: enviar a tu API: esCambio ? vehiculos_cambios (con idVehiculo) : vehiculos_altas
        // Cuando responda bien:
        //   toast("Vehículo guardado correctamente.");
        //   irA(VehiculosActivity.class);
        toast("Datos válidos. Conecta la API para guardar.");
    }
}