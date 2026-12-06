package com.example.autos_amistosos_app.ui.panel;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.PanelApi;
import com.example.autos_amistosos_app.data.model.panel.PanelResponse;
import com.example.autos_amistosos_app.ui.base.BaseActivity;
import com.example.autos_amistosos_app.ui.ventas.FormVentasActivity;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PanelActivity extends BaseActivity {

    private TextView tvVehiculosDisponibles;
    private TextView tvVentasMes;
    private TextView tvClientesActivos;
    private TextView tvBadgeVehiculos;
    private LinearLayout chartColumns;
    private LinearLayout chartMonths;
    private TextView tvResumenVentas;
    private TableLayout tableVentasRecientes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_panel);
        configurarMenu();

        TextView tvSaludo = findViewById(R.id.tvSaludo);
        String nombre = sesion.nombre();
        tvSaludo.setText(saludo() + (nombre.isEmpty() ? "" : ", " + nombre));
        ((TextView) findViewById(R.id.tvIniciales)).setText(sesion.iniciales());

        tvVehiculosDisponibles = findViewById(R.id.tvVehiculosDisponibles);
        tvVentasMes = findViewById(R.id.tvVentasMes);
        tvClientesActivos = findViewById(R.id.tvClientesActivos);
        tvBadgeVehiculos = findViewById(R.id.tvBadgeVehiculos);
        chartColumns = findViewById(R.id.chartColumns);
        chartMonths = findViewById(R.id.chartMonths);
        tvResumenVentas = findViewById(R.id.tvResumenVentas);
        tableVentasRecientes = findViewById(R.id.tableVentasRecientes);
        prepararGraficaCargando();
        mostrarMensajeTabla("Cargando ventas recientes…");

        findViewById(R.id.btnExportar).setOnClickListener(v -> toast("Exportar estará disponible próximamente."));
        findViewById(R.id.btnRegistrarVenta).setOnClickListener(v ->
                startActivity(new Intent(this, FormVentasActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDatosPanel();
    }

    private void cargarDatosPanel() {
        ApiClient.get(this).create(PanelApi.class).indicadores().enqueue(new Callback<PanelResponse>() {
            @Override
            public void onResponse(Call<PanelResponse> call, Response<PanelResponse> response) {
                if (isFinishing()) return;
                PanelResponse cuerpo = response.body();
                if (!response.isSuccessful() || cuerpo == null || !cuerpo.ok || cuerpo.datos == null) {
                    mostrarError(cuerpo == null || cuerpo.mensaje == null
                            ? "No se pudieron cargar los datos del panel."
                            : cuerpo.mensaje);
                    return;
                }

                PanelResponse.Datos datos = cuerpo.datos;
                tvVehiculosDisponibles.setText(String.valueOf(datos.vehiculosDisponibles));
                tvBadgeVehiculos.setText(String.valueOf(datos.vehiculosDisponibles));
                tvVentasMes.setText(String.valueOf(datos.ventasDelMes));
                tvClientesActivos.setText(String.valueOf(datos.clientesActivos));
                dibujarGrafica(datos.ventasUltimosSeisMeses);
                dibujarVentasRecientes(datos.ventasRecientes);
            }

            @Override
            public void onFailure(Call<PanelResponse> call, Throwable error) {
                if (!isFinishing()) mostrarError("No se pudo conectar con el servidor.");
            }
        });
    }

    private void mostrarError(String mensaje) {
        tvVehiculosDisponibles.setText("—");
        tvBadgeVehiculos.setText("—");
        tvVentasMes.setText("—");
        tvClientesActivos.setText("—");
        tvResumenVentas.setText(mensaje);
        mostrarMensajeTabla("No se pudieron cargar las ventas recientes.");
        toast(mensaje);
    }

    private void prepararGraficaCargando() {
        for (int i = 0; i < chartColumns.getChildCount(); i++) {
            LinearLayout columna = (LinearLayout) chartColumns.getChildAt(i);
            ((TextView) columna.getChildAt(0)).setText("—");
            LinearLayout pista = (LinearLayout) columna.getChildAt(1);
            pista.setWeightSum(100f);
            LinearLayout.LayoutParams parametrosVacio = (LinearLayout.LayoutParams) pista.getChildAt(0).getLayoutParams();
            parametrosVacio.weight = 100;
            pista.getChildAt(0).setLayoutParams(parametrosVacio);
            LinearLayout.LayoutParams parametrosBarra = (LinearLayout.LayoutParams) pista.getChildAt(1).getLayoutParams();
            parametrosBarra.weight = 0;
            pista.getChildAt(1).setLayoutParams(parametrosBarra);
            if (i < chartMonths.getChildCount()) ((TextView) chartMonths.getChildAt(i)).setText("—");
        }
        tvResumenVentas.setText("Cargando unidades vendidas…");
    }

    private void dibujarGrafica(List<PanelResponse.VentaPorMes> meses) {
        if (meses == null || meses.isEmpty()) {
            tvResumenVentas.setText("No hay datos de ventas para mostrar.");
            return;
        }

        int maximo = 0;
        for (PanelResponse.VentaPorMes mes : meses) {
            if (mes != null) maximo = Math.max(maximo, mes.unidades);
        }
        int escala = Math.max(5, ((maximo + 4) / 5) * 5);
        ((TextView) findViewById(R.id.tvChartMax)).setText(String.valueOf(escala));
        ((TextView) findViewById(R.id.tvChartMid)).setText(String.valueOf(escala / 2));

        int cantidad = Math.min(meses.size(), chartColumns.getChildCount());
        int total = 0;
        PanelResponse.VentaPorMes mejorMes = null;
        StringBuilder descripcion = new StringBuilder("Unidades vendidas: ");
        for (int i = 0; i < cantidad; i++) {
            PanelResponse.VentaPorMes dato = meses.get(i);
            if (dato == null) continue;
            total += dato.unidades;
            if (dato.unidades > 0 && (mejorMes == null || dato.unidades > mejorMes.unidades)) mejorMes = dato;

            String etiqueta = etiquetaMes(dato.mes);
            LinearLayout columna = (LinearLayout) chartColumns.getChildAt(i);
            ((TextView) columna.getChildAt(0)).setText(String.valueOf(dato.unidades));
            LinearLayout pista = (LinearLayout) columna.getChildAt(1);
            pista.setWeightSum(100f);
            int pesoBarra = Math.max(0, Math.round(dato.unidades * 100f / escala));
            LinearLayout.LayoutParams parametrosVacio = (LinearLayout.LayoutParams) pista.getChildAt(0).getLayoutParams();
            parametrosVacio.weight = 100 - pesoBarra;
            pista.getChildAt(0).setLayoutParams(parametrosVacio);
            LinearLayout.LayoutParams parametrosBarra = (LinearLayout.LayoutParams) pista.getChildAt(1).getLayoutParams();
            parametrosBarra.weight = pesoBarra;
            pista.getChildAt(1).setLayoutParams(parametrosBarra);

            if (i < chartMonths.getChildCount()) {
                ((TextView) chartMonths.getChildAt(i)).setText(etiqueta);
            }
            if (i > 0) descripcion.append(", ");
            descripcion.append(etiqueta).append(' ').append(dato.mes.substring(0, 4))
                    .append(": ").append(dato.unidades);
        }
        findViewById(R.id.chartVentas).setContentDescription(descripcion.toString());

        double promedio = (double) total / cantidad;
        String resumen = "Promedio del periodo: " + String.format(Locale.getDefault(), "%.1f", promedio)
                + " unidades / mes";
        if (mejorMes == null) {
            resumen += " · Sin ventas registradas.";
        } else {
            resumen += " · Mejor mes: " + etiquetaMes(mejorMes.mes) + " " + mejorMes.mes.substring(0, 4)
                    + " (" + mejorMes.unidades + ").";
        }
        tvResumenVentas.setText(resumen);
    }

    private String etiquetaMes(String periodo) {
        try {
            int anio = Integer.parseInt(periodo.substring(0, 4));
            int mes = Integer.parseInt(periodo.substring(5, 7));
            Calendar calendario = Calendar.getInstance();
            calendario.set(anio, mes - 1, 1);
            String nombre = new SimpleDateFormat("MMM", new Locale("es", "MX")).format(calendario.getTime());
            return nombre.replace(".", "").toUpperCase(new Locale("es", "MX"));
        } catch (RuntimeException error) {
            return periodo;
        }
    }

    private void dibujarVentasRecientes(List<PanelResponse.VentaReciente> ventas) {
        if (ventas == null) ventas = java.util.Collections.emptyList();
        limpiarFilasTabla();
        if (ventas.isEmpty()) {
            mostrarMensajeTabla("Aún no hay ventas registradas.");
            return;
        }

        for (int i = 0; i < ventas.size(); i++) {
            PanelResponse.VentaReciente venta = ventas.get(i);
            TableRow fila = new TableRow(this);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.addView(crearCelda(String.valueOf(venta.id)));
            fila.addView(crearCeldaCliente(venta.cliente));
            fila.addView(crearCelda(venta.modelo == null ? "" : venta.modelo));
            fila.addView(crearCelda(formatearFecha(venta.fecha)));
            TextView monto = crearCelda(formatearMonto(venta.precioFinal));
            monto.setTextColor(getColor(R.color.aa_ink_deep));
            monto.setTypeface(null, Typeface.BOLD);
            fila.addView(monto);
            fila.addView(crearCeldaEstado(venta.estado));
            tableVentasRecientes.addView(fila);

            if (i < ventas.size() - 1) {
                View separador = new View(this);
                separador.setBackgroundColor(getColor(R.color.aa_line));
                tableVentasRecientes.addView(separador,
                        new TableLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }
    }

    private TextView crearCelda(String texto) {
        TextView celda = new TextView(this);
        celda.setText(texto);
        celda.setTextColor(getColor(R.color.aa_ink));
        celda.setTextSize(14);
        celda.setPadding(dp(16), dp(13), dp(16), dp(13));
        return celda;
    }

    private View crearCeldaCliente(String nombre) {
        String texto = nombre == null ? "Sin nombre" : nombre;
        LinearLayout contenido = new LinearLayout(this);
        contenido.setGravity(Gravity.CENTER_VERTICAL);
        contenido.setPadding(dp(16), dp(13), dp(16), dp(13));

        TextView avatar = new TextView(this);
        avatar.setGravity(Gravity.CENTER);
        avatar.setText(iniciales(texto));
        avatar.setTextSize(11.5f);
        avatar.setTextColor(getColor(R.color.aa_ink));
        avatar.setBackgroundResource(R.drawable.bg_avatar_soft);
        contenido.addView(avatar, new LinearLayout.LayoutParams(dp(30), dp(30)));

        TextView etiqueta = new TextView(this);
        etiqueta.setText(texto);
        etiqueta.setTextSize(14);
        etiqueta.setTextColor(getColor(R.color.aa_ink));
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.setMarginStart(dp(10));
        contenido.addView(etiqueta, parametros);
        return contenido;
    }

    private View crearCeldaEstado(String estado) {
        String texto = estado == null ? "Desconocido" : estado;
        TextView etiqueta = new TextView(this);
        etiqueta.setText(texto);
        etiqueta.setTextSize(11.8f);
        etiqueta.setTypeface(null, Typeface.BOLD);
        etiqueta.setPadding(dp(10), dp(6), dp(10), dp(6));
        boolean activa = "Activa".equalsIgnoreCase(texto);
        etiqueta.setBackgroundResource(activa ? R.drawable.bg_tag_ok : R.drawable.bg_tag_late);
        etiqueta.setTextColor(getColor(activa ? R.color.aa_ok : R.color.aa_danger));

        FrameLayout contenedor = new FrameLayout(this);
        contenedor.setPadding(dp(16), dp(13), dp(16), dp(13));
        contenedor.addView(etiqueta);
        return contenedor;
    }

    private void limpiarFilasTabla() {
        int indicePrimerDato = Math.min(2, tableVentasRecientes.getChildCount());
        tableVentasRecientes.removeViews(indicePrimerDato, tableVentasRecientes.getChildCount() - indicePrimerDato);
    }

    private void mostrarMensajeTabla(String mensaje) {
        limpiarFilasTabla();
        TableRow fila = new TableRow(this);
        TextView celda = crearCelda(mensaje);
        TableRow.LayoutParams parametros = new TableRow.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.span = 6;
        fila.addView(celda, parametros);
        tableVentasRecientes.addView(fila);
    }

    private String iniciales(String nombre) {
        String[] partes = nombre.trim().split("\\s+");
        String resultado = partes.length == 0 || partes[0].isEmpty() ? "" : partes[0].substring(0, 1);
        if (partes.length > 1) resultado += partes[partes.length - 1].substring(0, 1);
        return resultado.toUpperCase(new Locale("es", "MX"));
    }

    private String formatearFecha(String valor) {
        if (valor == null || valor.length() < 10) return "—";
        try {
            Date fecha = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(valor.substring(0, 10));
            return new SimpleDateFormat("dd MMM yyyy", new Locale("es", "MX")).format(fecha);
        } catch (Exception error) {
            return valor;
        }
    }

    private String formatearMonto(String valor) {
        try {
            return NumberFormat.getCurrencyInstance(new Locale("es", "MX"))
                    .format(new BigDecimal(valor == null ? "0" : valor));
        } catch (NumberFormatException error) {
            return valor == null ? "—" : valor;
        }
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private String saludo() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hora >= 5 && hora < 12) return "Buenos días";
        if (hora >= 12 && hora < 19) return "Buenas tardes";
        return "Buenas noches";
    }
}
