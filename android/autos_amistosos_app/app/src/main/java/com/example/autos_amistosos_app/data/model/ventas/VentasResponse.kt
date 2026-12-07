package com.example.autos_amistosos_app.data.model.ventas

import com.google.gson.annotations.SerializedName

class VentasResponse {
    var datos: MutableList<VentaJson?>? = null
    var error: String? = null

    class VentaJson {
        @SerializedName(value = "ID_Venta", alternate = ["Folio"])
        var folio: Int = 0

        @SerializedName("Fecha_Venta")
        var fecha: String? = null

        @SerializedName(value = "Cliente", alternate = ["Nombre_Cliente"])
        var cliente: String? = null

        @SerializedName(value = "Empleado", alternate = ["Nombre_Empleado"])
        var empleado: String? = null

        @SerializedName(value = "Nombre_Modelo", alternate = ["Modelo"])
        var modelo: String? = null

        @SerializedName(value = "Numero_Serie", alternate = ["VIN"])
        var vin: String? = null

        @SerializedName("Forma_Pago")
        var formaPago: String? = null

        @SerializedName("Precio_Final")
        var precioFinal: Double = 0.0

        @SerializedName("Estado_Venta")
        var estado: String? = null
    }
}