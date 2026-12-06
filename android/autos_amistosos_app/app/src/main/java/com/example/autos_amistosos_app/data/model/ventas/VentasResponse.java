package com.example.autos_amistosos_app.data.model.ventas;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class VentasResponse {

    public List<VentaJson> datos;
    public String error;

    public static class VentaJson {
        @SerializedName(value = "ID_Venta", alternate = {"Folio"})
        public int folio;

        @SerializedName("Fecha_Venta")
        public String fecha;

        @SerializedName(value = "Cliente", alternate = {"Nombre_Cliente"})
        public String cliente;

        @SerializedName(value = "Empleado", alternate = {"Nombre_Empleado"})
        public String empleado;

        @SerializedName(value = "Nombre_Modelo", alternate = {"Modelo"})
        public String modelo;

        @SerializedName(value = "Numero_Serie", alternate = {"VIN"})
        public String vin;

        @SerializedName("Forma_Pago")
        public String formaPago;

        @SerializedName("Precio_Final")
        public double precioFinal;

        @SerializedName("Estado_Venta")
        public String estado;
    }
}