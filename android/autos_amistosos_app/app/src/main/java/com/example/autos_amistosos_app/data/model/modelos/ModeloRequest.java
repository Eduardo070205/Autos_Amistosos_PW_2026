package com.example.autos_amistosos_app.data.model.modelos;

public class ModeloRequest {
    public final String nombre_modelo, fabricante, anio, pais,
            cilindros, puertas, peso, pasajeros, color;

    public ModeloRequest(String nombre, String fabricante, String anio, String pais,
                         String cilindros, String puertas, String peso,
                         String pasajeros, String color) {
        this.nombre_modelo = nombre;
        this.fabricante = fabricante;
        this.anio = anio;
        this.pais = pais;
        this.cilindros = cilindros;
        this.puertas = puertas;
        this.peso = peso;
        this.pasajeros = pasajeros;
        this.color = color;
    }
}