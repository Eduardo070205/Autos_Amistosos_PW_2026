package com.example.autos_amistosos_app.data.model.modelos

import com.google.gson.annotations.SerializedName

class ModelosResponse {
    var datos: MutableList<ModeloJson?>? = null
    var mensaje: String? = null // errores del GET vienen con "mensaje"
    var error: String? = null // errores de POST/PUT/DELETE vienen con "error"


    class ModeloJson {
        @SerializedName("ID_Modelo")
        var id: Int = 0

        @SerializedName("Nombre_Modelo")
        var nombre: String? = null

        @SerializedName("Fabricante")
        var fabricante: String? = null

        @SerializedName("Año_Modelo")
        var anio: Int = 0

        @SerializedName("Color_Base")
        var color: String? = null
    }
}