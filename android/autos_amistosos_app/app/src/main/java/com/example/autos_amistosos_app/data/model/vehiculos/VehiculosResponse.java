package com.example.autos_amistosos_app.data.model.vehiculos;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class VehiculosResponse {

    public List<VehiculoJson> datos;
    public String error;

    public static class VehiculoJson {
        @SerializedName("ID_Vehiculo")  public String id;       // verifica este nombre en Postman
        @SerializedName("Numero_Serie") public String serie;
        @SerializedName("ID_Modelo")    public int idModelo;
        @SerializedName("Tipo")         public String tipo;
        @SerializedName("Precio")       public double precio;
        @SerializedName("Kilometraje")  public int km;
        @SerializedName("Estado")       public String estado;
    }
}