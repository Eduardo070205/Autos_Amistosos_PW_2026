package com.example.autos_amistosos_app.data.model.base;

import com.google.gson.JsonElement;

public class ResultadoResponse {
    public String id_vehiculo;
    public boolean alta;
    public boolean cambio;
    public int id_modelo;
    public String error;
    public String mensaje;
    public boolean baja;
    public JsonElement errores;   // detalle por campo cuando la validación falla
}