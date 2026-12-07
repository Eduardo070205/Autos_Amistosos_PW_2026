package com.example.autos_amistosos_app.data.model.login

import com.google.gson.annotations.SerializedName

/**
 * Respuesta correcta (200):
 * {"datos": {"ID_User": "..", "Nombre_User": "..", "Correo": "..", "ID_Rol": "..", "Rol": ".."},
 * "access_token": "..", "token_type": "Bearer", "expires_in": 3600}
 * Respuesta de error (401, etc.): trae un mensaje; revisa la llave real en Postman.
 */
class LoginResponse {
    @SerializedName("access_token")
    var token: String? = null

    @SerializedName("expires_in")
    var expiresIn: Long = 0

    @SerializedName("error")
    var mensaje: String? = null

    var datos: Datos? = null

    class Datos {
        @SerializedName("ID_User")
        var id: String? = null

        @SerializedName("Nombre_User")
        var nombre: String? = null

        @SerializedName("Correo")
        var correo: String? = null

        @SerializedName("ID_Rol")
        var idRol: String? = null

        @SerializedName("Rol")
        var rol: String? = null
    }
}