package com.example.autos_amistosos_app.data.model.vehiculos

import com.google.gson.annotations.SerializedName

class VehiculoDetalleResponse {
    var datos: Vehiculo? = null
    var error: String? = null

    // Todo como String: Gson convierte números a texto sin problema
    class Vehiculo {
        @SerializedName("Numero_Serie")
        var serie: String? = null

        @SerializedName("ID_Modelo")
        var idModelo: String? = null

        @SerializedName("Fecha_Fabricacion")
        var fechaFab: String? = null

        @SerializedName("Precio")
        var precio: String? = null

        @SerializedName("Kilometraje")
        var km: String? = null

        @SerializedName("Fecha_Entrada")
        var fechaEntrada: String? = null

        @SerializedName("Tipo")
        var tipo: String? = null

        @SerializedName("Estado")
        var estado: String? = null
    }
}