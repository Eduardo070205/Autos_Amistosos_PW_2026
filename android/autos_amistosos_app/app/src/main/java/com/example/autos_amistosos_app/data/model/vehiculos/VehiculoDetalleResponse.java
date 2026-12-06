package com.example.autos_amistosos_app.data.model.vehiculos;

import com.google.gson.annotations.SerializedName;

public class VehiculoDetalleResponse {

    public Vehiculo datos;
    public String error;

    // Todo como String: Gson convierte números a texto sin problema
    public static class Vehiculo {
        @SerializedName("Numero_Serie")      public String serie;
        @SerializedName("ID_Modelo")         public String idModelo;
        @SerializedName("Fecha_Fabricacion") public String fechaFab;
        @SerializedName("Precio")            public String precio;
        @SerializedName("Kilometraje")       public String km;
        @SerializedName("Fecha_Entrada")     public String fechaEntrada;
        @SerializedName("Tipo")              public String tipo;
        @SerializedName("Estado")            public String estado;
    }
}