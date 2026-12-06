package com.example.autos_amistosos_app.data.model.login;

/** Cuerpo JSON que se envía al servidor: {"email": "...", "password": "..."} */
public class LoginRequest {

    public final String email;
    public final String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
