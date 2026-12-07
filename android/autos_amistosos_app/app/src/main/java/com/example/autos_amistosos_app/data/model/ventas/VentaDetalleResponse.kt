package com.example.autos_amistosos_app.data.model.ventas

import com.google.gson.annotations.SerializedName

class VentaDetalleResponse {
    var datos: Venta? = null
    var error: String? = null

    // Todo como String: Gson convierte números a texto sin problema
    class Venta {
        @SerializedName("Fecha_Venta")
        var fecha: String? = null

        @SerializedName("Precio_Final")
        var precio: String? = null

        @SerializedName("Forma_Pago")
        var formaPago: String? = null

        @SerializedName("ID_Cliente")
        var idCliente: String? = null

        @SerializedName("ID_Empleado")
        var idEmpleado: String? = null

        @SerializedName("ID_Vehiculo")
        var idVehiculo: String? = null

        @SerializedName("Estado_Venta")
        var estado: String? = null
    }
}