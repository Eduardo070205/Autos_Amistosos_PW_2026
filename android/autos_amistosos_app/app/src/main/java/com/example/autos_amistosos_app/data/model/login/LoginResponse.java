package com.example.autos_amistosos_app.data.model.login;

import com.google.gson.annotations.SerializedName;

/**
 * Respuesta correcta (200):
 *   {"datos": {"ID_User": "..", "Nombre_User": "..", "Correo": "..", "ID_Rol": "..", "Rol": ".."},
 *    "access_token": "..", "token_type": "Bearer", "expires_in": 3600}
 * Respuesta de error (401, etc.): trae un mensaje; revisa la llave real en Postman.
 */
public class LoginResponse {

    @SerializedName("access_token")
    public String token;

    @SerializedName("expires_in")
    public long expiresIn;

    @SerializedName("error")
    public String mensaje;

    public Datos datos;

    public static class Datos {
        @SerializedName("ID_User")     public String id;
        @SerializedName("Nombre_User") public String nombre;
        @SerializedName("Correo")      public String correo;
        @SerializedName("ID_Rol")      public String idRol;
        @SerializedName("Rol")         public String rol;
    }
}