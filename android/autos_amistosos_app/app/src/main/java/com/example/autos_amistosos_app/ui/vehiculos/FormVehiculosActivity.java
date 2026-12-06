package com.example.autos_amistosos_app.ui.vehiculos;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

import androidx.annotation.NonNull;
import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.VehiculosApi;
import com.example.autos_amistosos_app.data.api.ModelosApi;
import com.example.autos_amistosos_app.data.model.base.Opcion;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoRequest;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse;

/** Alta (sin extras) o edición (con EXTRA_ID de 6 caracteres) de un vehículo. */
public class FormVehiculosActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private String idVehiculo;      // null = alta
    private boolean esCambio;
    private EditText etId, etSerie, etFechaFab, etPrecio, etKm, etFechaEntrada;
    private Spinner spIdModelo, spTipo, spEstado;
    private TextView tvErrorGuardado;
    private Call<ResultadoResponse> llamadaActual;
    private View btnGuardar;
    private Call<VehiculoDetalleResponse> llamadaCarga;
    private Call<ModelosResponse> llamadaModelos;
    private String idModeloPendiente;
    private boolean modelosCargados;
    private boolean vehiculoCargado;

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
        spIdModelo = findViewById(R.id.spIdModelo);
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
        btnGuardar = findViewById(R.id.btnGuardarVehiculo);
        btnGuardar.setOnClickListener(v -> guardar());
        btnGuardar.setEnabled(false);
        cargarModelos();

        if (esCambio) {
            etId.setText(idVehiculo);
            etId.setEnabled(false);     // el ID no se puede modificar
            cargarVehiculo();
        }
    }

    private void cargarVehiculo() {
        btnGuardar.setEnabled(false);   // no guardar hasta que lleguen los datos
        llamadaCarga = ApiClient.get(this).create(VehiculosApi.class).obtener(idVehiculo);
        llamadaCarga.enqueue(new Callback<VehiculoDetalleResponse>() {

            @Override
            public void onResponse(@NonNull Call<VehiculoDetalleResponse> call,
                                   @NonNull Response<VehiculoDetalleResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = (r.code() == 404) ? "El vehículo ya no existe."
                            : "No se pudo cargar el vehículo (código " + r.code() + ").";
                    tvErrorGuardado.setText(msg);
                    tvErrorGuardado.setVisibility(View.VISIBLE);
                    return;   // el botón queda deshabilitado
                }

                VehiculoDetalleResponse.Vehiculo v = r.body().datos;
                etSerie.setText(valor(v.serie));
                idModeloPendiente = v.idModelo;
                if (modelosCargados) seleccionarPorId(spIdModelo, idModeloPendiente);
                etFechaFab.setText(soloFecha(v.fechaFab));
                etPrecio.setText(valor(v.precio));
                etKm.setText(valor(v.km));
                etFechaEntrada.setText(soloFecha(v.fechaEntrada));
                seleccionar(spTipo, v.tipo);
                seleccionar(spEstado, v.estado);
                vehiculoCargado = true;
                btnGuardar.setEnabled(modelosCargados);
            }

            @Override
            public void onFailure(@NonNull Call<VehiculoDetalleResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VEHICULOS", "Fallo de red al cargar", t);
                tvErrorGuardado.setText("No se pudo conectar con el servidor.");
                tvErrorGuardado.setVisibility(View.VISIBLE);
            }
        });
    }

    private void cargarModelos() {
        llamadaModelos = ApiClient.get(this).create(ModelosApi.class).listar();
        llamadaModelos.enqueue(new Callback<ModelosResponse>() {
            @Override
            public void onResponse(@NonNull Call<ModelosResponse> call,
                                   @NonNull Response<ModelosResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    tvErrorGuardado.setText("No se pudieron cargar los modelos.");
                    tvErrorGuardado.setVisibility(View.VISIBLE);
                    return;
                }
                List<Opcion> opciones = new ArrayList<>();
                for (ModelosResponse.ModeloJson modelo : r.body().datos) {
                    String nombre = modelo.nombre != null ? modelo.nombre : "";
                    opciones.add(new Opcion(String.valueOf(modelo.id), modelo.id + " · " + nombre));
                }
                List<Opcion> todas = new ArrayList<>();
                todas.add(new Opcion(null, "Selecciona un modelo"));
                todas.addAll(opciones);
                ArrayAdapter<Opcion> adapter = new ArrayAdapter<>(FormVehiculosActivity.this,
                        android.R.layout.simple_spinner_item, todas);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spIdModelo.setAdapter(adapter);
                modelosCargados = true;
                if (idModeloPendiente != null) seleccionarPorId(spIdModelo, idModeloPendiente);
                btnGuardar.setEnabled(!esCambio || vehiculoCargado);
            }

            @Override
            public void onFailure(@NonNull Call<ModelosResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VEHICULOS", "Fallo al cargar modelos", t);
                tvErrorGuardado.setText("No se pudieron cargar los modelos.");
                tvErrorGuardado.setVisibility(View.VISIBLE);
            }
        });
    }

    private void seleccionarPorId(Spinner spinner, String id) {
        if (id == null || spinner.getAdapter() == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            Object item = spinner.getItemAtPosition(i);
            if (item instanceof Opcion && id.equals(((Opcion) item).id)) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private String valor(String s) { return s != null ? s : ""; }

    // Si la base devuelve "2026-03-15 00:00:00", se queda con "2026-03-15"
    private String soloFecha(String s) {
        if (s == null) return "";
        return s.length() > 10 ? s.substring(0, 10) : s;
    }

    // Selecciona en el spinner el elemento cuyo texto coincide
    private void seleccionar(Spinner sp, String texto) {
        if (texto == null) return;
        for (int i = 0; i < sp.getCount(); i++) {
            if (texto.equalsIgnoreCase(String.valueOf(sp.getItemAtPosition(i)))) {
                sp.setSelection(i);
                return;
            }
        }
    }

    private void restablecer() {
        limpiar(etSerie, etFechaFab, etPrecio, etKm, etFechaEntrada);
        if (!esCambio) limpiar(etId);
        spIdModelo.setSelection(0);
        spTipo.setSelection(0);
        spEstado.setSelection(0);
        tvErrorGuardado.setVisibility(View.GONE);
    }

    private void guardar() {
        boolean ok = true;
        for (EditText campo : new EditText[]{etId, etSerie, etFechaFab, etPrecio, etKm, etFechaEntrada}) {
            ok &= requerido(campo);
        }
        if (texto(etId).length() != 6) { etId.setError("Debe tener 6 caracteres"); ok = false; }
        if (texto(etSerie).length() != 17) { etSerie.setError("Debe tener 17 caracteres"); ok = false; }
        if (spTipo.getSelectedItemPosition() == 0) { toast("Selecciona el tipo."); ok = false; }

        int idModelo = 0, km = 0;
        double precio = 0;
        Object opcionModelo = spIdModelo.getSelectedItem();
        if (opcionModelo instanceof Opcion && ((Opcion) opcionModelo).id != null) {
            try { idModelo = Integer.parseInt(((Opcion) opcionModelo).id); }
            catch (NumberFormatException e) { ok = false; }
        } else {
            ok = false;
        }
        try { km = Integer.parseInt(texto(etKm)); }
        catch (NumberFormatException e) { etKm.setError("Debe ser un número entero"); ok = false; }
        try { precio = Double.parseDouble(texto(etPrecio).replace(",", "")); }
        catch (NumberFormatException e) { etPrecio.setError("Precio no válido"); ok = false; }

        if (!ok) {
            tvErrorGuardado.setText("Revisa los campos marcados.");
            tvErrorGuardado.setVisibility(View.VISIBLE);
            return;
        }

        tvErrorGuardado.setVisibility(View.GONE);
        btnGuardar.setEnabled(false);

        VehiculoRequest datos = new VehiculoRequest(
                esCambio ? null : texto(etId), texto(etSerie), idModelo,
                texto(etFechaFab), precio, km, texto(etFechaEntrada),
                spTipo.getSelectedItem().toString(),
                spEstado.getSelectedItem().toString());

        VehiculosApi api = ApiClient.get(this).create(VehiculosApi.class);
        llamadaActual = esCambio ? api.actualizar(idVehiculo, datos) : api.crear(datos);
        llamadaActual.enqueue(new Callback<ResultadoResponse>() {
            @Override
            public void onResponse(@NonNull Call<ResultadoResponse> call,
                                   @NonNull Response<ResultadoResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);

                if (r.isSuccessful()) {
                    toast("Vehículo guardado correctamente.");
                    irA(VehiculosActivity.class);
                } else {
                    mostrarErrorServidor(leerError(r), r.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);
                android.util.Log.e("FORM_VEHICULOS", "Fallo de red", t);
                tvErrorGuardado.setText("No se pudo conectar con el servidor.");
                tvErrorGuardado.setVisibility(View.VISIBLE);
            }
        });
    }

    private ResultadoResponse leerError(Response<ResultadoResponse> r) {
        try {
            if (r.errorBody() != null) {
                return new Gson().fromJson(r.errorBody().string(), ResultadoResponse.class);
            }
        } catch (Exception ignorada) { }
        return null;
    }

    private void mostrarErrorServidor(ResultadoResponse cuerpo, int codigo) {
        StringBuilder sb = new StringBuilder();
        if (cuerpo != null && cuerpo.error != null) sb.append(cuerpo.error);
        else sb.append("No se pudo guardar (código ").append(codigo).append(").");

        if (cuerpo != null && cuerpo.errores != null && cuerpo.errores.isJsonObject()) {
            JsonObject obj = cuerpo.errores.getAsJsonObject();
            for (String clave : obj.keySet()) {
                JsonElement v = obj.get(clave);
                sb.append("\n• ").append(v.isJsonPrimitive() ? v.getAsString() : v.toString());
            }
        }
        tvErrorGuardado.setText(sb.toString());
        tvErrorGuardado.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        if (llamadaCarga != null) llamadaCarga.cancel();
        if (llamadaModelos != null) llamadaModelos.cancel();
        super.onDestroy();
    }
}
