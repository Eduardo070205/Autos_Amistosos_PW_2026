package com.example.autos_amistosos_app.data.model.base;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PersonasResponse {

    public List<PersonaJson> datos;
    public String error;

    public static class PersonaJson {
        @SerializedName(value = "id_cliente", alternate = {"id_empleado"})
        public String id;

        @SerializedName("nombre_completo")
        public String nombre;
    }
}