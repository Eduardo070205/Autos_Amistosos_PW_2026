package com.example.autos_amistosos_app.data.model.vehiculos;

public class VehiculoRequest {
    public final String id_vehiculo;      // null en modificación: Gson no lo envía
    public final String numero_serie;
    public final int id_modelo;
    public final String fecha_fabricacion;
    public final double precio;
    public final int kilometraje;
    public final String fecha_entrada;
    public final String tipo;
    public final String estado;

    public VehiculoRequest(String id, String serie, int idModelo, String fechaFab,
                           double precio, int km, String fechaEntrada,
                           String tipo, String estado) {
        this.id_vehiculo = id;
        this.numero_serie = serie;
        this.id_modelo = idModelo;
        this.fecha_fabricacion = fechaFab;
        this.precio = precio;
        this.kilometraje = km;
        this.fecha_entrada = fechaEntrada;
        this.tipo = tipo;
        this.estado = estado;
    }

}