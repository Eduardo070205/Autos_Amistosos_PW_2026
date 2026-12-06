package com.example.autos_amistosos_app.ui.modelos;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

import androidx.annotation.NonNull;
import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.ModelosApi;
import com.example.autos_amistosos_app.data.model.modelos.ModeloRequest;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.autos_amistosos_app.data.model.modelos.ModeloDetalleResponse;

/** Alta (sin extras) o modificación (con EXTRA_ID) de un modelo. */
public class FormModelosActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private int idModelo = -1;      // -1 = alta
    private boolean esCambio;
    private EditText etNombre, etFabricante, etAnio, etPais, etCilindros, etPuertas, etPeso, etPasajeros, etColor;
    private TextView tvErrorGuardado;

    private Call<ModeloDetalleResponse> llamadaCarga;

    private Call<ResultadoResponse> llamadaActual;
    private View btnGuardar;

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
        btnGuardar = findViewById(R.id.btnGuardarModelo);
        btnGuardar.setOnClickListener(v -> guardar());

        if (esCambio) {
            cargarModelo();
        }
    }

    private void cargarModelo() {
        btnGuardar.setEnabled(false);   // no guardar hasta que se carguen los datos
        llamadaCarga = ApiClient.get(this).create(ModelosApi.class).obtener(idModelo);
        llamadaCarga.enqueue(new Callback<ModeloDetalleResponse>() {

            @Override
            public void onResponse(@NonNull Call<ModeloDetalleResponse> call,
                                   @NonNull Response<ModeloDetalleResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = (r.code() == 404) ? "El modelo no existe."
                            : "No se pudo cargar el modelo (código " + r.code() + ").";
                    tvErrorGuardado.setText(msg);
                    tvErrorGuardado.setVisibility(View.VISIBLE);
                    return;   // el botón queda deshabilitado
                }

                ModeloDetalleResponse.ModeloCompleto m = r.body().datos;
                etNombre.setText(valor(m.nombre));
                etFabricante.setText(valor(m.fabricante));
                etAnio.setText(valor(m.anio));
                etPais.setText(valor(m.pais));
                etCilindros.setText(valor(m.cilindros));
                etPuertas.setText(valor(m.puertas));
                etPeso.setText(valor(m.peso));
                etPasajeros.setText(valor(m.pasajeros));
                etColor.setText(valor(m.color));
                btnGuardar.setEnabled(true);
            }

            @Override
            public void onFailure(@NonNull Call<ModeloDetalleResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_MODELOS", "Fallo de red al cargar", t);
                tvErrorGuardado.setText("No se pudo conectar con el servidor.");
                tvErrorGuardado.setVisibility(View.VISIBLE);
            }
        });
    }

    private String valor(String s) { return s != null ? s : ""; }

    private void restablecer() {
        limpiar(etNombre, etFabricante, etAnio, etPais, etCilindros, etPuertas, etPasajeros, etColor);
        etPeso.setText("0.00");
        tvErrorGuardado.setVisibility(View.GONE);
    }

    private void guardar() {
        boolean ok = true;
        for (EditText campo : new EditText[]{etNombre, etFabricante, etAnio, etPais,
                etCilindros, etPuertas, etPeso, etPasajeros, etColor}) {
            ok &= requerido(campo);
        }
        if (!ok) {
            tvErrorGuardado.setText("Revisa los campos marcados.");
            tvErrorGuardado.setVisibility(View.VISIBLE);
            return;
        }
        tvErrorGuardado.setVisibility(View.GONE);
        btnGuardar.setEnabled(false);

        ModeloRequest datos = new ModeloRequest(
                etNombre.getText().toString().trim(),
                etFabricante.getText().toString().trim(),
                etAnio.getText().toString().trim(),
                etPais.getText().toString().trim(),
                etCilindros.getText().toString().trim(),
                etPuertas.getText().toString().trim(),
                etPeso.getText().toString().trim(),
                etPasajeros.getText().toString().trim(),
                etColor.getText().toString().trim());

        ModelosApi api = ApiClient.get(this).create(ModelosApi.class);
        llamadaActual = esCambio ? api.actualizar(idModelo, datos) : api.crear(datos);

        llamadaActual.enqueue(new Callback<ResultadoResponse>() {
            @Override
            public void onResponse(@NonNull Call<ResultadoResponse> call,
                                   @NonNull Response<ResultadoResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);

                ResultadoResponse cuerpo = r.isSuccessful() ? r.body() : leerError(r);
                boolean exito = r.isSuccessful() && cuerpo != null && (cuerpo.alta || cuerpo.cambio);

                if (exito) {
                    toast("Modelo guardado correctamente.");
                    irA(ModelosActivity.class);
                } else {
                    mostrarErrorServidor(cuerpo, r.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);
                android.util.Log.e("FORM_MODELOS", "Fallo de red", t);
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

        // Si la validación del servidor devolvió detalle por campo, se agrega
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
        super.onDestroy();
    }
}