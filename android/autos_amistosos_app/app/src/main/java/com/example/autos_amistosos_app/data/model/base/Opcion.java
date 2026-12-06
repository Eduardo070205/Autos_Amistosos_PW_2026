package com.example.autos_amistosos_app.data.model.base;

public class Opcion {
    public final String id;      // null en la opción "Selecciona…"
    public final String texto;

    public Opcion(String id, String texto) {
        this.id = id;
        this.texto = texto;
    }

    @Override public String toString() { return texto; }
}