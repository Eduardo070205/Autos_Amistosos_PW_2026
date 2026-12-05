package com.example.autos_amistosos_app;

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

import com.example.autos_amistosos_app.Adapter.VistaAdapter;

import java.util.ArrayList;
import java.util.List;

public class ModelosActivity extends BaseActivity {

    private final List<Modelo> modelos = new ArrayList<>();
    private ModeloAdapter adapter;
    private TextView tvVacio, tvResultados;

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

        EditText etFiltro = header.findViewById(R.id.etFiltroValor);
        header.findViewById(R.id.btnLimpiarFiltro).setOnClickListener(v -> etFiltro.setText(""));
        // TODO: filtrar la lista con spBuscarPor + etFiltroValor (filtro_catalogo.js)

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
        modelos.clear();
        // TODO: pedir los modelos a tu API (consultarModelos) y llenar la lista.
        // DATOS DE PRUEBA: bórralos cuando conectes la API.
        modelos.add(new Modelo(1, "Corolla", "Toyota", 2026, "Blanco perla"));
        modelos.add(new Modelo(2, "CX-5", "Mazda", 2026, "Rojo"));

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
        d.findViewById(R.id.btnConfirmarEliminar).setEnabled(true);   // en la web se habilita con modelos.js
        d.findViewById(R.id.btnCancelarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarEliminar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnConfirmarEliminar).setOnClickListener(v -> {
            // TODO: llamar a tu API (modelos_bajas_procesar.php) y mostrar tvAviso con el resultado
            modelos.remove(m);   // solo en los datos de prueba
            adapter.notifyDataSetChanged();
            tvVacio.setVisibility(modelos.isEmpty() ? View.VISIBLE : View.GONE);
            d.dismiss();
        });
        d.show();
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
}