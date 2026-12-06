package com.example.autos_amistosos_app.data.model.modelos;

import com.google.gson.annotations.SerializedName;

public class ModeloDetalleResponse {

    public ModeloCompleto datos;
    public String mensaje;   // el GET manda los errores con "mensaje" (ej. 404 "El modelo no existe.")

    // Todo como String: Gson convierte números a texto sin problema
    // y así no importa si PDO los devuelve como int, float o string.
    public static class ModeloCompleto {
        @SerializedName("Nombre_Modelo")       public String nombre;
        @SerializedName("Fabricante")          public String fabricante;
        @SerializedName("Año_Modelo")          public String anio;
        @SerializedName("Pais_Fabricacion")    public String pais;
        @SerializedName("Numero_Cilindros")    public String cilindros;
        @SerializedName("Numero_Puertas")      public String puertas;
        @SerializedName("Peso_KG")             public String peso;
        @SerializedName("Capacidad_Pasajeros") public String pasajeros;
        @SerializedName("Color_Base")          public String color;
    }
}