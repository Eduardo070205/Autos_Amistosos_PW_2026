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

public class VehiculosActivity extends BaseActivity {

    private final List<Vehiculo> vehiculos = new ArrayList<>();
    private VehiculoAdapter adapter;
    private TextView tvVacio, tvResultados;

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

        EditText etFiltro = header.findViewById(R.id.etFiltroValor);
        header.findViewById(R.id.btnLimpiarFiltro).setOnClickListener(v -> etFiltro.setText(""));
        // TODO: filtrar con spBuscarPor + etFiltroValor (filtro_catalogo.js)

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
        vehiculos.clear();
        // TODO: pedir los vehículos a tu API (consultarVehiculos).
        // DATOS DE PRUEBA: bórralos cuando conectes la API.
        vehiculos.add(new Vehiculo("VH0001", "1HGCM82633A004352", 1, "Nuevo", 389900.0, 0, "Disponible"));
        vehiculos.add(new Vehiculo("VH0002", "2T1BU4EE9AC123456", 2, "Usado", 245000.0, 48000, "Reservado"));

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
        ((TextView) d.findViewById(R.id.tvMensajeEliminar)).setText("¿Quieres eliminar este vehículo?");
        d.findViewById(R.id.btnConfirmarEliminar).setEnabled(true);
        d.findViewById(R.id.btnCancelarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnConfirmarEliminar).setOnClickListener(v -> {
            // TODO: llamar a tu API (vehiculos_bajas_procesar.php) y mostrar tvAviso con el resultado
            vehiculos.remove(x);   // solo en los datos de prueba
            adapter.notifyDataSetChanged();
            tvVacio.setVisibility(vehiculos.isEmpty() ? View.VISIBLE : View.GONE);
            d.dismiss();
        });
        d.show();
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
}