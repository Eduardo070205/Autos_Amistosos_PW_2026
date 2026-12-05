package com.example.autos_amistosos_app.ui.modelos;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.autos_amistosos_app.adapter.VistaAdapter;
import com.example.autos_amistosos_app.ui.panel.PanelActivity;
import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

import java.util.ArrayList;
import java.util.List;

import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.ModelosApi;
import com.example.autos_amistosos_app.data.model.ModelosResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.example.autos_amistosos_app.data.model.ResultadoResponse;
import com.google.gson.Gson;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import com.google.gson.Gson;


public class ModelosActivity extends BaseActivity {

    private final List<Modelo> modelos = new ArrayList<>();
    private ModeloAdapter adapter;
    private TextView tvVacio, tvResultados;
    private Call<ResultadoResponse> llamadaBaja;
    private Call<ModelosResponse> llamadaActual;
    // Debe tener el MISMO orden que las opciones de tu spinner spBuscarPor
    private static final String[] CRITERIOS = {
            "todos", "nombre_modelo", "fabricante", "anio", "color",
            "pais", "cilindros", "puertas", "peso", "pasajeros", "id"
    };

    private Spinner spBuscarPor;
    private EditText etFiltro;
    private String filtroCriterio = "todos";
    private String filtroValor = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modelos);
        configurarMenu();

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        RecyclerView rv = findViewById(R.id.rvModelos);
        View header = getLayoutInflater().inflate(R.layout.header_modelos, rv, false);
        View footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false);
        tvVacio = footer.findViewById(R.id.tvVacio);
        tvResultados = header.findViewById(R.id.tvResultados);
        TextView tvNota = footer.findViewById(R.id.tvNota);
        tvNota.setText("Modelos registrados en la base de datos.");
        tvNota.setVisibility(View.VISIBLE);

        findViewById(R.id.btnVolverPanel).setOnClickListener(v -> irA(PanelActivity.class));
        header.findViewById(R.id.btnAgregarModelo).setOnClickListener(v ->
                startActivity(new Intent(this, FormModelosActivity.class)));

        spBuscarPor = header.findViewById(R.id.spBuscarPor);
        etFiltro = header.findViewById(R.id.etFiltroValor);

        header.findViewById(R.id.btnLimpiarFiltro).setOnClickListener(v -> etFiltro.setText(""));

        // Busca solo, medio segundo después de que el usuario deja de escribir
        etFiltro.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { programarBusqueda(); }
        });

        spBuscarPor.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                // Solo vuelve a buscar si ya hay texto escrito
                if (!etFiltro.getText().toString().trim().isEmpty()) programarBusqueda();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        adapter = new ModeloAdapter(modelos, new ModeloAdapter.Acciones() {
            @Override public void detalles(Modelo m)   { mostrarDetalles(m); }
            @Override public void modificar(Modelo m)  { abrirFormulario(m); }
            @Override public void eliminar(Modelo m)   { confirmarEliminar(m); }
        });
        rv.setAdapter(new ConcatAdapter(new VistaAdapter(header), adapter, new VistaAdapter(footer)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarModelos();   // se recarga al volver del formulario
    }

    private void cargarModelos() {
        tvResultados.setText("Cargando modelos…");
        if (llamadaActual != null) llamadaActual.cancel();

        ModelosApi api = ApiClient.get(this).create(ModelosApi.class);
        llamadaActual = filtroValor.isEmpty() ? api.listar() : api.buscar(filtroCriterio, filtroValor);

        llamadaActual.enqueue(new Callback<ModelosResponse>() {

            @Override
            public void onResponse(@NonNull Call<ModelosResponse> call, @NonNull Response<ModelosResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                // 404 = la búsqueda no encontró nada
                if (r.code() == 404) {
                    mostrarLista(new ArrayList<>());
                    return;
                }
                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = "No se pudieron cargar los modelos (código " + r.code() + ").";
                    try {
                        if (r.errorBody() != null) {
                            ModelosResponse e = new Gson().fromJson(r.errorBody().string(), ModelosResponse.class);
                            if (e != null && e.mensaje != null) msg = e.mensaje;
                        }
                    } catch (Exception ignorada) { }
                    tvResultados.setText(msg);
                    return;
                }
                mostrarLista(r.body().datos);
            }

            @Override
            public void onFailure(@NonNull Call<ModelosResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("MODELOS", "Fallo de red", t);
                tvResultados.setText("No se pudo conectar con el servidor.");
            }
        });
    }

    private void mostrarLista(List<ModelosResponse.ModeloJson> datos) {
        modelos.clear();
        for (ModelosResponse.ModeloJson j : datos) {
            modelos.add(new Modelo(j.id, j.nombre != null ? j.nombre : "",
                    j.fabricante != null ? j.fabricante : "", j.anio,
                    j.color != null ? j.color : ""));
        }
        adapter.notifyDataSetChanged();
        tvResultados.setText(modelos.size() + " modelos encontrados.");
        tvVacio.setVisibility(modelos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void abrirFormulario(Modelo m) {
        Intent intent = new Intent(this, FormModelosActivity.class);
        intent.putExtra(FormModelosActivity.EXTRA_ID, m.id);
        startActivity(intent);
    }

    private void mostrarDetalles(Modelo m) {
        Dialog d = crearDialogo(R.layout.dialog_detalles_modelo);
        ((TextView) d.findViewById(R.id.tvDetId)).setText(String.valueOf(m.id));
        ((TextView) d.findViewById(R.id.tvDetModelo)).setText(m.nombre);
        ((TextView) d.findViewById(R.id.tvDetFabricante)).setText(m.fabricante);
        ((TextView) d.findViewById(R.id.tvDetAnio)).setText(String.valueOf(m.anio));
        ((TextView) d.findViewById(R.id.tvDetColor)).setText(m.color);
        d.findViewById(R.id.btnCerrarDetalles).setOnClickListener(v -> d.dismiss());
        d.show();
    }

    private void confirmarEliminar(Modelo m) {
        Dialog d = crearDialogo(R.layout.dialog_eliminar_modelo);
        ((TextView) d.findViewById(R.id.tvMensajeEliminar))
                .setText("¿Seguro que deseas eliminar " + m.fabricante + " " + m.nombre + "?");

        View btnConfirmar = d.findViewById(R.id.btnConfirmarEliminar);
        TextView tvAviso = d.findViewById(R.id.tvAviso);   // si tu diálogo no lo tiene, ver nota abajo
        btnConfirmar.setEnabled(true);

        d.findViewById(R.id.btnCancelarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarEliminar).setOnClickListener(v -> d.dismiss());

        btnConfirmar.setOnClickListener(v -> {
            btnConfirmar.setEnabled(false);
            if (tvAviso != null) tvAviso.setVisibility(View.GONE);

            llamadaBaja = ApiClient.get(this).create(ModelosApi.class).eliminar(m.id);
            llamadaBaja.enqueue(new Callback<ResultadoResponse>() {

                @Override
                public void onResponse(@NonNull Call<ResultadoResponse> call,
                                       @NonNull Response<ResultadoResponse> r) {
                    if (isFinishing() || isDestroyed()) return;

                    ResultadoResponse cuerpo = r.isSuccessful() ? r.body() : leerErrorBaja(r);

                    if (r.isSuccessful() && cuerpo != null && cuerpo.baja) {
                        modelos.remove(m);
                        adapter.notifyDataSetChanged();
                        tvResultados.setText(modelos.size() + " modelos encontrados.");
                        tvVacio.setVisibility(modelos.isEmpty() ? View.VISIBLE : View.GONE);
                        toast("Modelo eliminado correctamente.");
                        d.dismiss();
                    } else {
                        btnConfirmar.setEnabled(true);
                        String msg = (cuerpo != null && cuerpo.error != null)
                                ? cuerpo.error
                                : "No se pudo eliminar (código " + r.code() + ").";
                        mostrarAviso(tvAviso, msg);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                    android.util.Log.e("MODELOS", "Fallo de red al eliminar", t);
                    btnConfirmar.setEnabled(true);
                    mostrarAviso(tvAviso, "No se pudo conectar con el servidor.");
                }
            });
        });
        d.show();
    }

    private ResultadoResponse leerErrorBaja(Response<ResultadoResponse> r) {
        try {
            if (r.errorBody() != null) {
                return new Gson().fromJson(r.errorBody().string(), ResultadoResponse.class);
            }
        } catch (Exception ignorada) { }
        return null;
    }

    private void mostrarAviso(TextView tvAviso, String mensaje) {
        if (tvAviso != null) {
            tvAviso.setText(mensaje);
            tvAviso.setVisibility(View.VISIBLE);
        } else {
            toast(mensaje);
        }
    }

    private void programarBusqueda() {
        if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente);
        busquedaPendiente = () -> {
            int pos = spBuscarPor.getSelectedItemPosition();
            filtroCriterio = (pos >= 0 && pos < CRITERIOS.length) ? CRITERIOS[pos] : "todos";
            filtroValor = etFiltro.getText().toString().trim();
            cargarModelos();
        };
        handler.postDelayed(busquedaPendiente, 500);
    }

    // ---------------- modelo de datos ----------------
    static class Modelo {
        final int id, anio;
        final String nombre, fabricante, color;
        Modelo(int id, String nombre, String fabricante, int anio, String color) {
            this.id = id; this.nombre = nombre; this.fabricante = fabricante; this.anio = anio; this.color = color;
        }
    }

    // ---------------- adapter (item_modelo.xml) ----------------
    static class ModeloAdapter extends RecyclerView.Adapter<ModeloAdapter.VH> {

        interface Acciones {
            void detalles(Modelo m);
            void modificar(Modelo m);
            void eliminar(Modelo m);
        }

        private final List<Modelo> datos;
        private final Acciones acciones;

        ModeloAdapter(List<Modelo> datos, Acciones acciones) {
            this.datos = datos;
            this.acciones = acciones;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_modelo, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Modelo m = datos.get(position);
            h.nombre.setText(m.nombre);
            h.id.setText(String.valueOf(m.id));
            h.fabricante.setText(m.fabricante);
            h.anio.setText(String.valueOf(m.anio));
            h.color.setText(m.color);
            h.btnDetalles.setOnClickListener(v -> acciones.detalles(m));
            h.btnModificar.setOnClickListener(v -> acciones.modificar(m));
            h.btnEliminar.setOnClickListener(v -> acciones.eliminar(m));
        }

        @Override
        public int getItemCount() { return datos.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView nombre, id, fabricante, anio, color;
            final View btnDetalles, btnModificar, btnEliminar;
            VH(@NonNull View v) {
                super(v);
                nombre = v.findViewById(R.id.tvNombreModelo);
                id = v.findViewById(R.id.tvIdModelo);
                fabricante = v.findViewById(R.id.tvFabricante);
                anio = v.findViewById(R.id.tvAnio);
                color = v.findViewById(R.id.tvColor);
                btnDetalles = v.findViewById(R.id.btnDetalles);
                btnModificar = v.findViewById(R.id.btnModificar);
                btnEliminar = v.findViewById(R.id.btnEliminar);
            }
        }
    }


    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        if (llamadaBaja != null) llamadaBaja.cancel();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

}