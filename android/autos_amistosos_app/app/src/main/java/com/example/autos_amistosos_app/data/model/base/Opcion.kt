package com.example.autos_amistosos_app.data.model.base

class Opcion(// null en la opción "Selecciona…"
    val id: String?, val texto: String
) {
    override fun toString(): String {
        return texto
    }
}