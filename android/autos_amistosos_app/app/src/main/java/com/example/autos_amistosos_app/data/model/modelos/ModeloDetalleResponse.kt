package com.example.autos_amistosos_app.data.model.modelos

import com.google.gson.annotations.SerializedName

class ModeloDetalleResponse {
    var datos: ModeloCompleto? = null
    var mensaje: String? =
        null // el GET manda los errores con "mensaje" (ej. 404 "El modelo no existe.")

    // Todo como String: Gson convierte números a texto sin problema
    // y así no importa si PDO los devuelve como int, float o string.
    class ModeloCompleto {
        @SerializedName("Nombre_Modelo")
        var nombre: String? = null

        @SerializedName("Fabricante")
        var fabricante: String? = null

        @SerializedName("Año_Modelo")
        var anio: String? = null

        @SerializedName("Pais_Fabricacion")
        var pais: String? = null

        @SerializedName("Numero_Cilindros")
        var cilindros: String? = null

        @SerializedName("Numero_Puertas")
        var puertas: String? = null

        @SerializedName("Peso_KG")
        var peso: String? = null

        @SerializedName("Capacidad_Pasajeros")
        var pasajeros: String? = null

        @SerializedName("Color_Base")
        var color: String? = null
    }
}