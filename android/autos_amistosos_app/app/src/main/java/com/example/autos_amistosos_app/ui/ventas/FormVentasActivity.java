package com.example.autos_amistosos_app.ui.ventas;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import androidx.annotation.NonNull;
import com.example.autos_amistosos_app.data.api.ApiClient;
import com.example.autos_amistosos_app.data.api.VehiculosApi;
import com.example.autos_amistosos_app.data.api.VentasApi;
import com.example.autos_amistosos_app.data.model.base.Opcion;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse;
import com.example.autos_amistosos_app.data.model.ventas.VentaRequest;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.autos_amistosos_app.data.api.CatalogosApi;
import com.example.autos_amistosos_app.data.model.base.PersonasResponse;

import com.example.autos_amistosos_app.data.model.ventas.VentaDetalleResponse;

/** Alta (sin extras) o modificación (con EXTRA_ID) de una venta. */
public class FormVentasActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private int idVenta = -1;       // -1 = alta
    private boolean esCambio;
    private EditText etFecha, etPrecioFinal;
    private Spinner spCliente, spVehiculo, spEmpleado, spFormaPago;
    private TextView tvErrores;
    private Call<ResultadoResponse> llamadaActual;
    private Call<VehiculosResponse> llamadaVehiculos;
    private View btnGuardar;
    private final List<VehiculosResponse.VehiculoJson> vehiculosDisponibles = new ArrayList<>();
    private Call<PersonasResponse> llamadaClientes, llamadaEmpleados;
    private Call<VentaDetalleResponse> llamadaCarga;
    private Call<VehiculoDetalleResponse> llamadaVehiculoVenta;
    private VentaDetalleResponse.Venta ventaCargada;
    private boolean seleccionAplicada = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario_venta);
        configurarMenu();

        idVenta = getIntent().getIntExtra(EXTRA_ID, -1);
        esCambio = idVenta != -1;

        etFecha = findViewById(R.id.etFechaVenta);
        etPrecioFinal = findViewById(R.id.etPrecioFinal);
        spCliente = findViewById(R.id.spCliente);
        spVehiculo = findViewById(R.id.spVehiculo);
        spEmpleado = findViewById(R.id.spEmpleado);
        spFormaPago = findViewById(R.id.spFormaPago);
        tvErrores = findViewById(R.id.tvErroresVenta);

        configurarFecha(etFecha);

        // Textos según el modo (alta / modificación)
        String titulo = esCambio ? "Modificar venta" : "Registrar venta";
        ((TextView) findViewById(R.id.tvTituloTopbar)).setText(titulo);
        ((TextView) findViewById(R.id.tvTituloCard)).setText(esCambio ? titulo + " #" + idVenta : titulo);
        ((Button) findViewById(R.id.btnGuardarVenta)).setText(esCambio ? "Guardar cambios" : "Guardar venta");

        Button btnSecundario = findViewById(R.id.btnSecundario);
        if (esCambio) {
            btnSecundario.setText("Cancelar");
            btnSecundario.setOnClickListener(v -> irA(VentasActivity.class));
        } else {
            btnSecundario.setText("Limpiar formulario");
            btnSecundario.setOnClickListener(v -> limpiarFormulario());
        }

        findViewById(R.id.btnVolverVentas).setOnClickListener(v -> irA(VentasActivity.class));
        btnGuardar = findViewById(R.id.btnGuardarVenta);
        btnGuardar.setOnClickListener(v -> guardar());

        if (!esCambio) cargarVehiculosDisponibles();
        cargarPersonas();



        if (esCambio) {
            cargarVenta();
        }
    }

    private void cargarPersonas() {
        CatalogosApi api = ApiClient.get(this).create(CatalogosApi.class);

        llamadaClientes = api.clientes();
        llamadaClientes.enqueue(callbackPersonas(spCliente, "Selecciona un cliente", "clientes"));

        llamadaEmpleados = api.empleados();
        llamadaEmpleados.enqueue(callbackPersonas(spEmpleado, "Selecciona un empleado", "empleados"));
    }

    private Callback<PersonasResponse> callbackPersonas(Spinner sp, String placeholder, String nombre) {
        return new Callback<PersonasResponse>() {
            @Override
            public void onResponse(@NonNull Call<PersonasResponse> call, @NonNull Response<PersonasResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    tvErrores.setText("No se pudieron cargar los " + nombre + " (código " + r.code() + ").");
                    tvErrores.setVisibility(View.VISIBLE);
                    return;
                }
                List<Opcion> opciones = new ArrayList<>();
                for (PersonasResponse.PersonaJson p : r.body().datos) {
                    String n = p.nombre != null ? p.nombre : "";
                    opciones.add(new Opcion(p.id, n + " · " + p.id));
                }
                llenarSpinner(sp, placeholder, opciones);
                aplicarSeleccion();
            }

            @Override
            public void onFailure(@NonNull Call<PersonasResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VENTAS", "Fallo al cargar " + nombre, t);
                tvErrores.setText("No se pudieron cargar los " + nombre + ".");
                tvErrores.setVisibility(View.VISIBLE);
            }
        };
    }

    private void cargarVenta() {
        btnGuardar.setEnabled(false);   // no guardar hasta que todo esté cargado
        llamadaCarga = ApiClient.get(this).create(VentasApi.class).obtener(idVenta);
        llamadaCarga.enqueue(new Callback<VentaDetalleResponse>() {

            @Override
            public void onResponse(@NonNull Call<VentaDetalleResponse> call,
                                   @NonNull Response<VentaDetalleResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                if (!r.isSuccessful() || r.body() == null || r.body().datos == null) {
                    String msg = (r.code() == 404) ? "La venta ya no existe."
                            : "No se pudo cargar la venta (código " + r.code() + ").";
                    mostrarErrorEdicion(msg);
                    return;
                }

                VentaDetalleResponse.Venta v = r.body().datos;
                if (v.estado != null && !"Activa".equals(v.estado)) {
                    mostrarErrorEdicion("La venta ya fue cancelada.");
                    return;
                }

                ventaCargada = v;
                etFecha.setText(soloFecha(v.fecha));
                etPrecioFinal.setText(valor(v.precio));
                seleccionar(spFormaPago, v.formaPago);
                cargarVehiculoDeVenta(v.idVehiculo);
                aplicarSeleccion();
            }

            @Override
            public void onFailure(@NonNull Call<VentaDetalleResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VENTAS", "Fallo de red al cargar", t);
                tvErrores.setText("No se pudo conectar con el servidor.");
                tvErrores.setVisibility(View.VISIBLE);
            }
        });
    }

    private void mostrarErrorEdicion(String msg) {
        TextView tv = findViewById(R.id.tvErrorEdicion);
        tv.setText(msg);
        tv.setVisibility(View.VISIBLE);
        findViewById(R.id.cardFormularioVenta).setVisibility(View.GONE);
    }

    /** El vehículo de una venta no cambia: el spinner solo tiene ese vehículo y queda bloqueado. */
    private void cargarVehiculoDeVenta(String idVehiculo) {
        if (idVehiculo == null) return;
        llamadaVehiculoVenta = ApiClient.get(this).create(VehiculosApi.class).obtener(idVehiculo);
        llamadaVehiculoVenta.enqueue(new Callback<VehiculoDetalleResponse>() {
            @Override
            public void onResponse(@NonNull Call<VehiculoDetalleResponse> call,
                                   @NonNull Response<VehiculoDetalleResponse> r) {
                if (isFinishing() || isDestroyed()) return;

                String serie = "", modelo = "", estado = "", precio = "";
                if (r.isSuccessful() && r.body() != null && r.body().datos != null) {
                    VehiculoDetalleResponse.Vehiculo x = r.body().datos;
                    serie = valor(x.serie);
                    modelo = "Modelo #" + valor(x.idModelo);
                    estado = valor(x.estado);
                    try { precio = String.format(Locale.US, "$%,.2f", Double.parseDouble(valor(x.precio))); }
                    catch (NumberFormatException e) { precio = valor(x.precio); }
                }

                List<Opcion> unica = new ArrayList<>();
                unica.add(new Opcion(idVehiculo, idVehiculo + " · " + serie));
                ArrayAdapter<Opcion> a = new ArrayAdapter<>(FormVentasActivity.this,
                        android.R.layout.simple_spinner_item, unica);
                a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spVehiculo.setAdapter(a);
                spVehiculo.setEnabled(false);

                ((TextView) findViewById(R.id.tvFichaModelo)).setText(modelo);
                ((TextView) findViewById(R.id.tvFichaVin)).setText(serie);
                ((TextView) findViewById(R.id.tvFichaEstado)).setText(estado);
                ((TextView) findViewById(R.id.tvFichaPrecio)).setText(precio);
                aplicarSeleccion();
            }

            @Override
            public void onFailure(@NonNull Call<VehiculoDetalleResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VENTAS", "Fallo al cargar el vehículo", t);
                tvErrores.setText("No se pudo cargar el vehículo de la venta.");
                tvErrores.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Cliente, empleado y vehículo llegan por llamadas distintas; cuando ya están todos, se selecciona. */
    private void aplicarSeleccion() {
        if (!esCambio || seleccionAplicada || ventaCargada == null) return;
        if (spCliente.getAdapter() == null || spEmpleado.getAdapter() == null
                || spVehiculo.getAdapter() == null) return;

        seleccionarPorId(spCliente, ventaCargada.idCliente);
        seleccionarPorId(spEmpleado, ventaCargada.idEmpleado);
        seleccionAplicada = true;
        btnGuardar.setEnabled(true);
    }

    private void seleccionarPorId(Spinner sp, String id) {
        if (id == null) return;
        for (int i = 0; i < sp.getCount(); i++) {
            Object o = sp.getItemAtPosition(i);
            if (o instanceof Opcion && id.equals(((Opcion) o).id)) {
                sp.setSelection(i);
                return;
            }
        }
    }

    private void seleccionar(Spinner sp, String texto) {
        if (texto == null) return;
        for (int i = 0; i < sp.getCount(); i++) {
            if (texto.equalsIgnoreCase(String.valueOf(sp.getItemAtPosition(i)))) {
                sp.setSelection(i);
                return;
            }
        }
    }

    private String valor(String s) { return s != null ? s : ""; }

    // Si la base devuelve "2026-09-02 00:00:00", se queda con "2026-09-02"
    private String soloFecha(String s) {
        if (s == null) return "";
        return s.length() > 10 ? s.substring(0, 10) : s;
    }

    private void limpiarFormulario() {
        limpiar(etFecha, etPrecioFinal);
        if (spCliente.getAdapter() != null) spCliente.setSelection(0);
        if (spVehiculo.getAdapter() != null) spVehiculo.setSelection(0);
        if (spEmpleado.getAdapter() != null) spEmpleado.setSelection(0);
        spFormaPago.setSelection(0);
        tvErrores.setVisibility(View.GONE);
    }

    private void guardar() {
        StringBuilder errores = new StringBuilder();

        String idCliente = idSeleccionado(spCliente);
        String idEmpleado = idSeleccionado(spEmpleado);
        String idVehiculo = idSeleccionado(spVehiculo);

        if (idCliente == null) errores.append("Selecciona un cliente.\n");
        if (idVehiculo == null) errores.append("Selecciona un vehículo.\n");
        if (idEmpleado == null) errores.append("Selecciona un empleado.\n");
        if (spFormaPago.getSelectedItemPosition() <= 0) errores.append("Selecciona una forma de pago.\n");

        boolean camposOk = requerido(etFecha) & requerido(etPrecioFinal);
        if (!camposOk) errores.append("Completa la fecha y el precio final.\n");

        double precio = 0;
        try { precio = Double.parseDouble(texto(etPrecioFinal).replace(",", "")); }
        catch (NumberFormatException e) { etPrecioFinal.setError("Precio no válido"); errores.append("El precio no es válido.\n"); }

        if (errores.length() > 0) {
            tvErrores.setText(errores.toString().trim());
            tvErrores.setVisibility(View.VISIBLE);
            return;
        }

        tvErrores.setVisibility(View.GONE);
        btnGuardar.setEnabled(false);

        VentaRequest datos = new VentaRequest(
                texto(etFecha), precio, spFormaPago.getSelectedItem().toString(),
                idCliente, idEmpleado, idVehiculo);

        VentasApi api = ApiClient.get(this).create(VentasApi.class);
        llamadaActual = esCambio ? api.actualizar(idVenta, datos) : api.crear(datos);
        llamadaActual.enqueue(new Callback<ResultadoResponse>() {
            @Override
            public void onResponse(@NonNull Call<ResultadoResponse> call, @NonNull Response<ResultadoResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);
                if (r.isSuccessful()) {
                    toast("Venta guardada correctamente.");
                    irA(VentasActivity.class);
                } else {
                    mostrarErrorServidor(leerError(r), r.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResultadoResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                btnGuardar.setEnabled(true);
                android.util.Log.e("FORM_VENTAS", "Fallo de red", t);
                tvErrores.setText("No se pudo conectar con el servidor.");
                tvErrores.setVisibility(View.VISIBLE);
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
        tvErrores.setText(sb.toString());
        tvErrores.setVisibility(View.VISIBLE);
    }



    /** Llena un spinner con "Selecciona…" como primera opción. */
    private void llenarSpinner(Spinner sp, String placeholder, List<Opcion> opciones) {
        List<Opcion> todas = new ArrayList<>();
        todas.add(new Opcion(null, placeholder));
        todas.addAll(opciones);
        ArrayAdapter<Opcion> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, todas);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(a);
    }

    private String idSeleccionado(Spinner sp) {
        Object o = sp.getSelectedItem();
        return (o instanceof Opcion) ? ((Opcion) o).id : null;
    }

    private void cargarVehiculosDisponibles() {
        llamadaVehiculos = ApiClient.get(this).create(VehiculosApi.class).buscar("estado", "Disponible");
        llamadaVehiculos.enqueue(new Callback<VehiculosResponse>() {
            @Override
            public void onResponse(@NonNull Call<VehiculosResponse> call, @NonNull Response<VehiculosResponse> r) {
                if (isFinishing() || isDestroyed()) return;
                vehiculosDisponibles.clear();
                List<Opcion> opciones = new ArrayList<>();
                if (r.isSuccessful() && r.body() != null && r.body().datos != null) {
                    vehiculosDisponibles.addAll(r.body().datos);
                    for (VehiculosResponse.VehiculoJson v : vehiculosDisponibles) {
                        opciones.add(new Opcion(v.id, v.id + " · " + v.serie));
                    }
                }
                llenarSpinner(spVehiculo, "Selecciona un vehículo", opciones);

                spVehiculo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        mostrarFicha(pos - 1);   // pos 0 es "Selecciona…"
                    }
                    @Override public void onNothingSelected(AdapterView<?> p) { }
                });
            }

            @Override
            public void onFailure(@NonNull Call<VehiculosResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) return;
                android.util.Log.e("FORM_VENTAS", "Fallo al cargar vehículos", t);
                tvErrores.setText("No se pudieron cargar los vehículos.");
                tvErrores.setVisibility(View.VISIBLE);
            }
        });
    }

    private void mostrarFicha(int indice) {
        TextView modelo = findViewById(R.id.tvFichaModelo);
        TextView vin = findViewById(R.id.tvFichaVin);
        TextView estado = findViewById(R.id.tvFichaEstado);
        TextView precio = findViewById(R.id.tvFichaPrecio);

        if (indice < 0 || indice >= vehiculosDisponibles.size()) {
            modelo.setText(""); vin.setText(""); estado.setText(""); precio.setText("");
            return;
        }
        VehiculosResponse.VehiculoJson v = vehiculosDisponibles.get(indice);
        modelo.setText("Modelo #" + v.idModelo);
        vin.setText(v.serie);
        estado.setText(v.estado);
        precio.setText(String.format(Locale.US, "$%,.2f", v.precio));

        // Sugiere el precio del vehículo si el campo está vacío
        if (texto(etPrecioFinal).isEmpty()) {
            etPrecioFinal.setText(String.format(Locale.US, "%.2f", v.precio));
        }
    }

    @Override
    protected void onDestroy() {
        if (llamadaActual != null) llamadaActual.cancel();
        if (llamadaVehiculos != null) llamadaVehiculos.cancel();
        if (llamadaClientes != null) llamadaClientes.cancel();
        if (llamadaEmpleados != null) llamadaEmpleados.cancel();
        if (llamadaCarga != null) llamadaCarga.cancel();
        if (llamadaVehiculoVenta != null) llamadaVehiculoVenta.cancel();
        super.onDestroy();
    }

}