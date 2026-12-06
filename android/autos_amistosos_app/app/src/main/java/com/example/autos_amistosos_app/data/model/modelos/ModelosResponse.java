package com.example.autos_amistosos_app.data.model.modelos;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ModelosResponse {

    public List<ModeloJson> datos;
    public String mensaje;   // errores del GET vienen con "mensaje"
    public String error;     // errores de POST/PUT/DELETE vienen con "error"



    public static class ModeloJson {
        @SerializedName("ID_Modelo")     public int id;
        @SerializedName("Nombre_Modelo") public String nombre;
        @SerializedName("Fabricante")    public String fabricante;
        @SerializedName("Año_Modelo")    public int anio;
        @SerializedName("Color_Base")    public String color;
    }
}