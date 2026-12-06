package com.example.autos_amistosos_app.ui.vehiculos;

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
import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;
import com.example.autos_amistosos_app.ui.panel.PanelActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.VehiculosApi;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse;
import com.google.gson.Gson;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

public class VehiculosActivity extends BaseActivity {

    private final List<Vehiculo> vehiculos = new ArrayList<>();
    private VehiculoAdapter adapter;
    private TextView tvVacio, tvResultados;
    private Call<VehiculosResponse> llamadaActual;
    private Call<ResultadoResponse> llamadaBaja;
    // Mismo orden que el arreglo criterios_vehiculos
    private static final String[] CRITERIOS = {
            "todos", "id_vehiculo", "numero_serie", "id_modelo", "fecha_fabricacion",
            "precio", "kilometraje", "fecha_entrada", "tipo", "estado"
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
        setContentView(R.layout.activity_vehiculos);
        configurarMenu();

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        RecyclerView rv = findViewById(R.id.rvVehiculos);
        View header = getLayoutInflater().inflate(R.layout.header_vehiculos, rv, false);
        View footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false);
        tvVacio = footer.findViewById(R.id.tvVacio);
        tvResultados = header.findViewById(R.id.tvResultados);

        findViewById(R.id.btnVolverPanel).setOnClickListener(v -> irA(PanelActivity.class));
        header.findViewById(R.id.btnAgregarVehiculo).setOnClickListener(v ->
                startActivity(new Intent(this, FormVehiculosActivity.class)));

        spBuscarPor = header.findViewById(R.id.spBuscarPor);
        etFiltro = header.findViewById(R.id.etFiltroValor);

        // Solo si NO usaste android:entries en el XML:
        ArrayAdapter<CharSequence> adapterCriterios = ArrayAdapter.createFromResource(
                this, R.array.criterios_vehiculos, android.R.layout.simple_spinner_item);
        adapterCriterios.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spBuscarPor.setAdapter(adapterCriterios);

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
                if (!etFiltro.getText().toString().trim().isEmpty()) programarBusqueda();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        adapter = new VehiculoAdapter(vehiculos, new VehiculoAdapter.Acciones() {
            @Override public void detalles(Vehiculo x) { mostrarDetalles(x); }
            @Override public void editar(Vehiculo x)   { abrirFormulario(x); }
            @Override public void eliminar(Vehiculo x) { confirmarEliminar(x); }
        });
        rv.setAdapter(new ConcatAdapter(new VistaAdapter(header), adapter, new VistaAdapter(footer)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarVehiculos();
    }

    private void cargarVehiculos() {
        tvResultados.setText("Cargando vehículos…");
        if (llamadaActual != null) llamadaActual.cancel();

        VehiculosApi api = ApiClient.get(this).create(VehiculosApi.class);
        llamadaActual = filtroValor.isEmpty() ? api.listar() : api.buscar(filtroCriterio, filtroValor);
        llamadaActual.enqueue(new Callback<VehiculosResponse>() {

            @Override
            public void onResponse(@NonNull Call<VehiculosResponse> call, @NonNull Response<VehiculosResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                if (r.code() == 404) {
                    mostrarLista(new ArrayList<>());
                    return;
                }
                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = "No se pudieron cargar los vehículos (código " + r.code() + ").";
                    try {
                        if (r.errorBody() != null) {
                            VehiculosResponse e = new Gson().fromJson(r.errorBody().string(), VehiculosResponse.class);
                            if (e != null && e.error != null) msg = e.error;
                        }
                    } catch (Exception ignorada) { }
                    tvResultados.setText(msg);
                    return;
                }
                mostrarLista(r.body().datos);
            }

            @Override
            public void onFailure(@NonNull Call<VehiculosResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("VEHICULOS", "Fallo de red", t);
                tvResultados.setText("No se pudo conectar con el servidor.");
            }
        });
    }

    private void mostrarLista(List<VehiculosResponse.VehiculoJson> datos) {
        vehiculos.clear();
        for (VehiculosResponse.VehiculoJson j : datos) {
            vehiculos.add(new Vehiculo(
                    j.id != null ? j.id : "",
                    j.serie != null ? j.serie : "",
                    j.idModelo,
                    j.tipo != null ? j.tipo : "",
                    j.precio, j.km,
                    j.estado != null ? j.estado : ""));
        }
        adapter.notifyDataSetChanged();
        tvResultados.setText(vehiculos.size() + " vehículos encontrados.");
        tvVacio.setVisibility(vehiculos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void abrirFormulario(Vehiculo x) {
        Intent intent = new Intent(this, FormVehiculosActivity.class);
        intent.putExtra(FormVehiculosActivity.EXTRA_ID, x.id);
        startActivity(intent);
    }

    private static String dinero(double valor) {
        return String.format(Locale.US, "$%,.2f", valor);
    }

    private void mostrarDetalles(Vehiculo x) {
        Dialog d = crearDialogo(R.layout.dialog_detalles_vehiculo);
        ((TextView) d.findViewById(R.id.tvDetId)).setText(x.id);
        ((TextView) d.findViewById(R.id.tvDetSerie)).setText(x.serie);
        ((TextView) d.findViewById(R.id.tvDetModelo)).setText(String.valueOf(x.idModelo));
        ((TextView) d.findViewById(R.id.tvDetTipo)).setText(x.tipo);
        ((TextView) d.findViewById(R.id.tvDetPrecio)).setText(dinero(x.precio));
        ((TextView) d.findViewById(R.id.tvDetKilometraje)).setText(String.valueOf(x.km));
        ((TextView) d.findViewById(R.id.tvDetEstado)).setText(x.estado);
        d.findViewById(R.id.btnCerrarDetalles).setOnClickListener(v -> d.dismiss());
        d.show();
    }

    private void confirmarEliminar(Vehiculo x) {
        // Se reutiliza el modal de eliminar modelo, cambiando los textos
        Dialog d = crearDialogo(R.layout.dialog_eliminar_modelo);
        ((TextView) d.findViewById(R.id.tvEliminarTitulo)).setText("¿Eliminar vehículo?");
        ((TextView) d.findViewById(R.id.tvMensajeEliminar))
                .setText("¿Seguro que deseas eliminar el vehículo " + x.id + "?");

        View btnConfirmar = d.findViewById(R.id.btnConfirmarEliminar);
        TextView tvAviso = d.findViewById(R.id.tvAviso);   // si no existe en tu diálogo, usa Toast
        btnConfirmar.setEnabled(true);

        d.findViewById(R.id.btnCancelarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarEliminar).setOnClickListener(v -> d.dismiss());

        btnConfirmar.setOnClickListener(v -> {
            btnConfirmar.setEnabled(false);
            if (tvAviso != null) tvAviso.setVisibility(View.GONE);

            llamadaBaja = ApiClient.get(this).create(VehiculosApi.class).eliminar(x.id);
            llamadaBaja.enqueue(new Callback<ResultadoResponse>() {

                @Override
                public void onResponse(@NonNull Call<ResultadoResponse> call,
                                       @NonNull Response<ResultadoResponse> r) {
                    if (isFinishing() || isDestroyed()) return;

                    if (r.isSuccessful()) {
                        vehiculos.remove(x);
                        adapter.notifyDataSetChanged();
                        tvResultados.setText(vehiculos.size() + " vehículos encontrados.");
                        tvVacio.setVisibility(vehiculos.isEmpty() ? View.VISIBLE : View.GONE);
                        toast("Vehículo eliminado correctamente.");
                        d.dismiss();
                    } else {
                        btnConfirmar.setEnabled(true);
                        ResultadoResponse cuerpo = leerErrorBaja(r);
                        String msg = (cuerpo != null && cuerpo.error != null)
                                ? cuerpo.error
                                : "No se pudo eliminar (código " + r.code() + ").";
                        mostrarAviso(tvAviso, msg);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                    android.util.Log.e("VEHICULOS", "Fallo de red al eliminar", t);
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
            cargarVehiculos();
        };
        handler.postDelayed(busquedaPendiente, 500);
    }

    // ---------------- modelo de datos ----------------
    static class Vehiculo {
        final String id, serie, tipo, estado;
        final int idModelo, km;
        final double precio;
        Vehiculo(String id, String serie, int idModelo, String tipo, double precio, int km, String estado) {
            this.id = id; this.serie = serie; this.idModelo = idModelo; this.tipo = tipo;
            this.precio = precio; this.km = km; this.estado = estado;
        }
    }

    // ---------------- adapter (item_vehiculo.xml) ----------------
    static class VehiculoAdapter extends RecyclerView.Adapter<VehiculoAdapter.VH> {

        interface Acciones {
            void detalles(Vehiculo v);
            void editar(Vehiculo v);
            void eliminar(Vehiculo v);
        }

        private final List<Vehiculo> datos;
        private final Acciones acciones;

        VehiculoAdapter(List<Vehiculo> datos, Acciones acciones) {
            this.datos = datos;
            this.acciones = acciones;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vehiculo, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Vehiculo x = datos.get(position);
            h.serie.setText(x.serie);
            h.id.setText(x.id);
            h.tipo.setText(x.tipo);
            h.estado.setText(x.estado);
            h.modelo.setText(String.valueOf(x.idModelo));
            h.precio.setText(dinero(x.precio));
            h.km.setText(String.valueOf(x.km));
            h.btnDetalles.setOnClickListener(v -> acciones.detalles(x));
            h.btnEditar.setOnClickListener(v -> acciones.editar(x));
            h.btnEliminar.setOnClickListener(v -> acciones.eliminar(x));
        }

        @Override
        public int getItemCount() { return datos.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView serie, id, tipo, estado, modelo, precio, km;
            final View btnDetalles, btnEditar, btnEliminar;
            VH(@NonNull View v) {
                super(v);
                serie = v.findViewById(R.id.tvNumeroSerie);
                id = v.findViewById(R.id.tvIdVehiculo);
                tipo = v.findViewById(R.id.tvTipo);
                estado = v.findViewById(R.id.tvEstado);
                modelo = v.findViewById(R.id.tvModelo);
                precio = v.findViewById(R.id.tvPrecio);
                km = v.findViewById(R.id.tvKilometraje);
                btnDetalles = v.findViewById(R.id.btnDetalles);
                btnEditar = v.findViewById(R.id.btnEditar);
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