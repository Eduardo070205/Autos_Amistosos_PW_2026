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

public class VentasActivity extends BaseActivity {

    private final List<Venta> ventas = new ArrayList<>();
    private VentaAdapter adapter;
    private TextView tvVacio, tvResultados;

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

        EditText etBuscar = header.findViewById(R.id.etBuscarVenta);
        EditText etDesde = header.findViewById(R.id.etVentaDesde);
        EditText etHasta = header.findViewById(R.id.etVentaHasta);
        configurarFecha(etDesde);
        configurarFecha(etHasta);
        header.findViewById(R.id.btnLimpiarVentas).setOnClickListener(v -> limpiar(etBuscar, etDesde, etHasta));
        // TODO: filtrar la lista por folio/cliente/VIN y por rango de fechas (ventas.js)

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

    private void cargarVentas() {
        ventas.clear();
        // TODO: pedir las ventas a tu API (consultarVentas).
        //       Si falla: tvVacio = "No se pudo cargar el historial de ventas." y deshabilitar los filtros.
        // DATOS DE PRUEBA: bórralos cuando conectes la API.
        ventas.add(new Venta(1042, "2026-09-02", "María González", "Diana P.", "Corolla",
                "1HGCM82633A004352", "Efectivo", 389900.0, "Activa"));
        ventas.add(new Venta(1041, "2026-09-01", "Jorge Ramírez", "Diana P.", "CX-5",
                "2T1BU4EE9AC123456", "Financiamiento", 524500.0, "Cancelada"));

        adapter.notifyDataSetChanged();
        tvResultados.setText(ventas.size() + " ventas encontradas.");
        tvVacio.setVisibility(ventas.isEmpty() ? View.VISIBLE : View.GONE);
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
        d.findViewById(R.id.btnConfirmarBaja).setEnabled(true);   // en la web se habilita con ventas.js
        d.findViewById(R.id.btnVolverBaja).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnCerrarCancelar).setOnClickListener(v -> d.dismiss());
        d.findViewById(R.id.btnConfirmarBaja).setOnClickListener(v -> {
            // TODO: llamar a tu API (ventas_bajas_procesar.php) y recargar la lista
            toast("Conecta la API para cancelar la venta.");
            d.dismiss();
        });
        d.show();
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
}