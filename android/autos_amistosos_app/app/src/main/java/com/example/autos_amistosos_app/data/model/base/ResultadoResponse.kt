package com.example.autos_amistosos_app.data.model.base

import com.google.gson.JsonElement

class ResultadoResponse {
    var id_vehiculo: String? = null
    var alta: Boolean = false
    var cambio: Boolean = false
    var id_modelo: Int = 0
    var error: String? = null
    var mensaje: String? = null
    var baja: Boolean = false
    var errores: JsonElement? = null // detalle por campo cuando la validación falla
}