package com.example.autos_amistosos_app.ui.ventas;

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
import com.example.autos_amistosos_app.data.api.VentasApi;
import com.example.autos_amistosos_app.data.model.ventas.VentasResponse;
import com.google.gson.Gson;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;

public class VentasActivity extends BaseActivity {

    private final List<Venta> ventas = new ArrayList<>();
    private VentaAdapter adapter;
    private TextView tvVacio, tvResultados;
    private Call<VentasResponse> llamadaActual;
    private Call<ResultadoResponse> llamadaBaja;
    private EditText etBuscar, etDesde, etHasta;
    private String filtroTexto = "", filtroDesde = "", filtroHasta = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable busquedaPendiente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ventas);
        configurarMenu();

        // El encabezado (título, botón, filtros) y el pie son filas de la MISMA lista,
        // así el RecyclerView es lo único que se desplaza y las filas se crean de forma perezosa.
        RecyclerView rv = findViewById(R.id.rvVentas);
        View header = getLayoutInflater().inflate(R.layout.header_ventas, rv, false);
        View footer = getLayoutInflater().inflate(R.layout.footer_lista, rv, false);
        tvVacio = footer.findViewById(R.id.tvVacio);
        tvResultados = header.findViewById(R.id.tvResultados);

        findViewById(R.id.btnVolverPanel).setOnClickListener(v -> irA(PanelActivity.class));
        header.findViewById(R.id.btnRegistrarVenta).setOnClickListener(v ->
                startActivity(new Intent(this, FormVentasActivity.class)));

        etBuscar = header.findViewById(R.id.etBuscarVenta);
        etDesde = header.findViewById(R.id.etVentaDesde);
        etHasta = header.findViewById(R.id.etVentaHasta);
        configurarFecha(etDesde);
        configurarFecha(etHasta);
        header.findViewById(R.id.btnLimpiarVentas).setOnClickListener(v -> limpiar(etBuscar, etDesde, etHasta));

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { programarBusqueda(); }
        };
        etBuscar.addTextChangedListener(watcher);
        etDesde.addTextChangedListener(watcher);
        etHasta.addTextChangedListener(watcher);

        adapter = new VentaAdapter(ventas, new VentaAdapter.Acciones() {
            @Override public void detalles(Venta x)  { mostrarDetalles(x); }
            @Override public void modificar(Venta x) { abrirFormulario(x); }
            @Override public void cancelar(Venta x)  { confirmarCancelacion(x); }
        });
        rv.setAdapter(new ConcatAdapter(new VistaAdapter(header), adapter, new VistaAdapter(footer)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarVentas();
    }

    private void programarBusqueda() {
        if (busquedaPendiente != null) handler.removeCallbacks(busquedaPendiente);
        busquedaPendiente = () -> {
            filtroTexto = etBuscar.getText().toString().trim();
            filtroDesde = etDesde.getText().toString().trim();
            filtroHasta = etHasta.getText().toString().trim();

            // Se valida aquí para no gastar una petición que la API rechazaría con 400
            if (!filtroDesde.isEmpty() && !filtroHasta.isEmpty() && filtroDesde.compareTo(filtroHasta) > 0) {
                tvResultados.setText("La fecha \"desde\" no puede ser mayor que \"hasta\".");
                return;
            }
            cargarVentas();
        };
        handler.postDelayed(busquedaPendiente, 500);
    }



    private void cargarVentas() {
        tvResultados.setText("Cargando ventas…");
        if (llamadaActual != null) llamadaActual.cancel();

        llamadaActual = ApiClient.get(this).create(VentasApi.class).filtrar(
                filtroTexto.isEmpty() ? null : filtroTexto,
                filtroDesde.isEmpty() ? null : filtroDesde,
                filtroHasta.isEmpty() ? null : filtroHasta);
        llamadaActual.enqueue(new Callback<VentasResponse>() {

            @Override
            public void onResponse(@NonNull Call<VentasResponse> call, @NonNull Response<VentasResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                if (r.code() == 404) {
                    mostrarLista(new ArrayList<>());
                    return;
                }
                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = "No se pudo cargar el historial de ventas (código " + r.code() + ").";
                    try {
                        if (r.errorBody() != null) {
                            VentasResponse e = new Gson().fromJson(r.errorBody().string(), VentasResponse.class);
                            if (e != null && e.error != null) msg = e.error;
                        }
                    } catch (Exception ignorada) { }
                    tvResultados.setText(msg);
                    return;
                }
                mostrarLista(r.body().datos);
            }

            @Override
            public void onFailure(@NonNull Call<VentasResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("VENTAS", "Fallo de red", t);
                tvResultados.setText("No se pudo conectar con el servidor.");
            }
        });
    }

    private void mostrarLista(List<VentasResponse.VentaJson> datos) {
        ventas.clear();
        for (VentasResponse.VentaJson j : datos) {
            ventas.add(new Venta(
                    j.folio,
                    soloFecha(j.fecha),
                    j.cliente != null ? j.cliente : "",
                    j.empleado != null ? j.empleado : "",
                    j.modelo != null ? j.modelo : "",
                    j.vin != null ? j.vin : "",
                    j.formaPago != null ? j.formaPago : "",
                    j.precioFinal,
                    j.estado != null ? j.estado : ""));
        }
        adapter.notifyDataSetChanged();
        tvResultados.setText(ventas.size() + " ventas encontradas.");
        tvVacio.setVisibility(ventas.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Si la base devuelve "2026-09-02 00:00:00", se queda con "2026-09-02"
    private String soloFecha(String s) {
        if (s == null) return "";
        return s.length() > 10 ? s.substring(0, 10) : s;
    }

    private void abrirFormulario(Venta x) {
        Intent intent = new Intent(this, FormVentasActivity.class);
        intent.putExtra(FormVentasActivity.EXTRA_ID, x.folio);
        startActivity(intent);
    }

    private static String dinero(double valor) {
        return String.format(Locale.US, "$%,.2f", valor);
    }

    private void mostrarDetalles(Venta x) {
        Dialog d = crearDialogo(R.layout.dialog_detalles_venta);
        ((TextView) d.findViewById(R.id.tvDetFolio)).setText(String.valueOf(x.folio));
        ((TextView) d.findViewById(R.id.tvDetFecha)).setText(x.fecha);
        ((TextView) d.findViewById(R.id.tvDetCliente)).setText(x.cliente);
        ((TextView) d.findViewById(R.id.tvDetEmpleado)).setText(x.empleado);
        ((TextView) d.findViewById(R.id.tvDetVehiculo)).setText(x.modelo);
        ((TextView) d.findViewById(R.id.tvDetVin)).setText(x.vin);
        ((TextView) d.findViewById(R.id.tvDetFormaPago)).setText(x.formaPago);
        ((TextView) d.findViewById(R.id.tvDetPrecio)).setText(dinero(x.precioFinal));

        // TODO: cargar la bitácora de la venta y agregar un TextView por evento en llBitacoraEventos
        TextView aviso = d.findViewById(R.id.tvBitacoraAviso);
        aviso.setText("Esta venta aún no tiene eventos registrados.");
        aviso.setVisibility(View.VISIBLE);

        d.findViewById(R.id.btnCerrarDetalles).setOnClickListener(v -> d.dismiss());
        d.show();
    }

    private void confirmarCancelacion(Venta x) {
        Dialog d = crearDialogo(R.layout.dialog_cancelar_venta);
        ((TextView) d.findViewById(R.id.tvMensajeCancelarVenta))
                .setText("¿Seguro que deseas cancelar la venta con folio " + x.folio + "?");

        View btnConfirmar = d.findViewById(R.id.btnConfirmarBaja);
        TextView tvAviso = null;
        btnConfirmar.setEnabled(true);

        d.findViewById(R.id.btnVolverBaja).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarCancelar).setOnClickListener(v -> d.dismiss());

        btnConfirmar.setOnClickListener(v -> {
            btnConfirmar.setEnabled(false);
            if (tvAviso != null) tvAviso.setVisibility(View.GONE);

            llamadaBaja = ApiClient.get(this).create(VentasApi.class).cancelar(x.folio);
            llamadaBaja.enqueue(new Callback<ResultadoResponse>() {

                @Override
                public void onResponse(@NonNull Call<ResultadoResponse> call,
                                       @NonNull Response<ResultadoResponse> r) {
                    if (isFinishing() || isDestroyed()) return;

                    if (r.isSuccessful()) {
                        toast("Venta cancelada correctamente.");
                        d.dismiss();
                        cargarVentas();   // la venta ahora aparece como "Cancelada"
                    } else {
                        btnConfirmar.setEnabled(true);
                        ResultadoResponse cuerpo = leerErrorBaja(r);
                        String msg = (cuerpo != null && cuerpo.error != null)
                                ? cuerpo.error
                                : "No se pudo cancelar (código " + r.code() + ").";
                        mostrarAviso(tvAviso, msg);
                        if (r.code() == 409) cargarVentas();   // ya estaba cancelada: refresca el estado
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                    if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                    android.util.Log.e("VENTAS", "Fallo de red al cancelar", t);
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

    // ---------------- modelo de datos ----------------
    static class Venta {
        final int folio;
        final String fecha, cliente, empleado, modelo, vin, formaPago, estado;
        final double precioFinal;
        Venta(int folio, String fecha, String cliente, String empleado, String modelo,
              String vin, String formaPago, double precioFinal, String estado) {
            this.folio = folio; this.fecha = fecha; this.cliente = cliente; this.empleado = empleado;
            this.modelo = modelo; this.vin = vin; this.formaPago = formaPago;
            this.precioFinal = precioFinal; this.estado = estado;
        }
        boolean activa() { return "Activa".equals(estado); }
    }

    // ---------------- adapter (item_venta.xml) ----------------
    static class VentaAdapter extends RecyclerView.Adapter<VentaAdapter.VH> {

        interface Acciones {
            void detalles(Venta v);
            void modificar(Venta v);
            void cancelar(Venta v);
        }

        private final List<Venta> datos;
        private final Acciones acciones;

        VentaAdapter(List<Venta> datos, Acciones acciones) {
            this.datos = datos;
            this.acciones = acciones;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_venta, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Venta x = datos.get(position);
            h.folio.setText(String.valueOf(x.folio));
            h.estado.setText(x.estado);
            h.cliente.setText(x.cliente);
            h.empleado.setText(x.empleado);
            h.modelo.setText(x.modelo);
            h.vin.setText(x.vin);
            h.formaPago.setText(x.formaPago);
            h.fecha.setText(x.fecha);
            h.precio.setText(dinero(x.precioFinal));

            // Igual que el PHP: Modificar y Cancelar solo si la venta está "Activa"
            int vis = x.activa() ? View.VISIBLE : View.GONE;
            h.btnModificar.setVisibility(vis);
            h.btnCancelar.setVisibility(vis);

            h.btnDetalles.setOnClickListener(v -> acciones.detalles(x));
            h.btnModificar.setOnClickListener(v -> acciones.modificar(x));
            h.btnCancelar.setOnClickListener(v -> acciones.cancelar(x));
        }

        @Override
        public int getItemCount() { return datos.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView folio, estado, cliente, empleado, modelo, vin, formaPago, fecha, precio;
            final View btnDetalles, btnModificar, btnCancelar;
            VH(@NonNull View v) {
                super(v);
                folio = v.findViewById(R.id.tvFolio);
                estado = v.findViewById(R.id.tvEstado);
                cliente = v.findViewById(R.id.tvCliente);
                empleado = v.findViewById(R.id.tvEmpleado);
                modelo = v.findViewById(R.id.tvModelo);
                vin = v.findViewById(R.id.tvVin);
                formaPago = v.findViewById(R.id.tvFormaPago);
                fecha = v.findViewById(R.id.tvFecha);
                precio = v.findViewById(R.id.tvPrecioFinal);
                btnDetalles = v.findViewById(R.id.btnDetalles);
                btnModificar = v.findViewById(R.id.btnModificar);
                btnCancelar = v.findViewById(R.id.btnCancelarVenta);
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