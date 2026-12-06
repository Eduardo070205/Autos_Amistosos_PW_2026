package com.example.autos_amistosos_app.data.model.panel;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class PanelResponse {

    public boolean ok;
    public String mensaje;
    public Datos datos;

    public static class Datos {
        public int ventasDelMes;
        public int vehiculosDisponibles;
        public int clientesActivos;

        @SerializedName("ventasUltimosSeisMeses")
        public List<VentaPorMes> ventasUltimosSeisMeses;

        public List<VentaReciente> ventasRecientes;
    }

    public static class VentaPorMes {
        public String mes;
        public int unidades;
    }

    public static class VentaReciente {
        @SerializedName("ID_Venta") public int id;
        @SerializedName("Cliente") public String cliente;
        @SerializedName("Nombre_Modelo") public String modelo;
        @SerializedName("Numero_Serie") public String numeroSerie;
        @SerializedName("Fecha_Venta") public String fecha;
        @SerializedName("Precio_Final") public String precioFinal;
        @SerializedName("Estado_Venta") public String estado;
    }
}
