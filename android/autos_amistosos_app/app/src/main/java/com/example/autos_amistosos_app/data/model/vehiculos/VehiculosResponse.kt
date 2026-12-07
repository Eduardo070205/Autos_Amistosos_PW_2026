package com.example.autos_amistosos_app.data.model.vehiculos

import com.google.gson.annotations.SerializedName

class VehiculosResponse {
    var datos: MutableList<VehiculoJson?>? = null
    var error: String? = null

    class VehiculoJson {
        @SerializedName("ID_Vehiculo")
        var id: String? = null // verifica este nombre en Postman

        @SerializedName("Numero_Serie")
        var serie: String? = null

        @SerializedName("ID_Modelo")
        var idModelo: Int = 0

        @SerializedName("Tipo")
        var tipo: String? = null

        @SerializedName("Precio")
        var precio: Double = 0.0

        @SerializedName("Kilometraje")
        var km: Int = 0

        @SerializedName("Estado")
        var estado: String? = null
    }
}