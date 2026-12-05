package com.example.autos_amistosos_app.ui.ventas;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;

/** Alta (sin extras) o modificación (con EXTRA_ID) de una venta. */
public class FormVentasActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private int idVenta = -1;       // -1 = alta
    private boolean esCambio;
    private EditText etFecha, etPrecioFinal;
    private Spinner spCliente, spVehiculo, spEmpleado, spFormaPago;
    private TextView tvErrores;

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
        findViewById(R.id.btnGuardarVenta).setOnClickListener(v -> guardar());

        // TODO: llenar spCliente, spEmpleado y spVehiculo con un ArrayAdapter desde tu API.
        //   Cliente/Empleado: "Nombre · ID". Vehículo: "Modelo · VIN".
        //   Al elegir un vehículo, llenar la ficha: tvFichaModelo, tvFichaVin, tvFichaEstado, tvFichaPrecio.
        //   En alta solo los vehículos Disponibles; en modificación solo el de esta venta.

        if (esCambio) {
            cargarVenta();
        }
    }

    private void cargarVenta() {
        // TODO: pedir la venta a tu API (consultarVentaID) y rellenar los campos:
        //   etFecha.setText(...); etPrecioFinal.setText(...); y seleccionar cliente, empleado, pago.
        // Si no existe o ya está cancelada:
        //   mostrar R.id.tvErrorEdicion ("La venta ya no existe." / "La venta ya fue cancelada.")
        //   y ocultar R.id.cardFormularioVenta.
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

        if (spCliente.getAdapter() != null && spCliente.getSelectedItemPosition() <= 0 && !esCambio)
            errores.append("Selecciona un cliente.\n");
        if (spVehiculo.getAdapter() != null && spVehiculo.getSelectedItemPosition() < 0)
            errores.append("Selecciona un vehículo.\n");
        if (spEmpleado.getAdapter() != null && spEmpleado.getSelectedItemPosition() <= 0)
            errores.append("Selecciona un empleado.\n");
        if (spFormaPago.getSelectedItemPosition() <= 0)
            errores.append("Selecciona una forma de pago.\n");

        boolean camposOk = requerido(etFecha) & requerido(etPrecioFinal);
        if (!camposOk) errores.append("Completa la fecha y el precio final.\n");

        if (errores.length() > 0) {
            tvErrores.setText(errores.toString().trim());
            tvErrores.setVisibility(View.VISIBLE);
            return;
        }
        tvErrores.setVisibility(View.GONE);

        // TODO: enviar a tu API: esCambio ? ventas_cambios (con idVenta) : ventas_altas
        // Cuando responda bien:
        //   toast("Venta guardada correctamente.");
        //   irA(VentasActivity.class);
        // Si responde errores: tvErrores con un mensaje por línea.
        toast("Datos válidos. Conecta la API para guardar.");
    }
}