package com.example.autos_amistosos_app.ui.panel;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.example.autos_amistosos_app.R;
import com.example.autos_amistosos_app.ui.base.BaseActivity;
import com.example.autos_amistosos_app.ui.ventas.FormVentasActivity;

import java.util.Calendar;

public class PanelActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_panel);
        configurarMenu();

        // Saludo según la hora, como en el JavaScript de panel.php
        TextView tvSaludo = findViewById(R.id.tvSaludo);
        String nombre = sesion.nombre();
        tvSaludo.setText(saludo() + (nombre.isEmpty() ? "" : ", " + nombre));

        ((TextView) findViewById(R.id.tvIniciales)).setText(sesion.iniciales());

        findViewById(R.id.btnExportar).setOnClickListener(v -> toast("Exportar estará disponible próximamente."));
        findViewById(R.id.btnRegistrarVenta).setOnClickListener(v ->
                startActivity(new Intent(this, FormVentasActivity.class)));

        // TODO: cargar los indicadores desde tu API (panel_api.php):
        //   ((TextView) findViewById(R.id.tvVehiculosDisponibles)).setText(...);
        //   ((TextView) findViewById(R.id.tvVentasMes)).setText(...);
        //   ((TextView) findViewById(R.id.tvBadgeVehiculos)).setText(...);
    }

    private String saludo() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hora >= 5 && hora < 12) return "Buenos días";
        if (hora >= 12 && hora < 19) return "Buenas tardes";
        return "Buenas noches";
    }
}