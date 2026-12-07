package com.example.autos_amistosos_app.data.model.vehiculos

class VehiculoRequest(// null en modificación: Gson no lo envía
    val id_vehiculo: String?,
    val numero_serie: String?,
    val id_modelo: Int,
    val fecha_fabricacion: String?,
    val precio: Double,
    val kilometraje: Int,
    val fecha_entrada: String?,
    val tipo: String?,
    val estado: String?
) 