package com.example.autos_amistosos_app.data.model.base

import com.google.gson.annotations.SerializedName

class PersonasResponse {
    var datos: MutableList<PersonaJson?>? = null
    var error: String? = null

    class PersonaJson {
        @SerializedName(value = "id_cliente", alternate = ["id_empleado"])
        var id: String? = null

        @SerializedName("nombre_completo")
        var nombre: String? = null
    }
}