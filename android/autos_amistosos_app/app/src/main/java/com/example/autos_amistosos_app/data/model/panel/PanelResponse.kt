package com.example.autos_amistosos_app.data.model.panel

import com.google.gson.annotations.SerializedName

class PanelResponse {
    var ok: Boolean = false
    var mensaje: String? = null
    var datos: Datos? = null

    class Datos {
        var ventasDelMes: Int = 0
        var vehiculosDisponibles: Int = 0
        var clientesActivos: Int = 0

        @SerializedName("ventasUltimosSeisMeses")
        var ventasUltimosSeisMeses: MutableList<VentaPorMes?>? = null

        var ventasRecientes: MutableList<VentaReciente?>? = null
    }

    class VentaPorMes {
        var mes: String? = null
        var unidades: Int = 0
    }

    class VentaReciente {
        @SerializedName("ID_Venta")
        var id: Int = 0

        @SerializedName("Cliente")
        var cliente: String? = null

        @SerializedName("Nombre_Modelo")
        var modelo: String? = null

        @SerializedName("Numero_Serie")
        var numeroSerie: String? = null

        @SerializedName("Fecha_Venta")
        var fecha: String? = null

        @SerializedName("Precio_Final")
        var precioFinal: String? = null

        @SerializedName("Estado_Venta")
        var estado: String? = null
    }
}
