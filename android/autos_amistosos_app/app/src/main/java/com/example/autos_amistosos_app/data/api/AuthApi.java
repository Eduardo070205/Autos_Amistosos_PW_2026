package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.LoginRequest;
import com.example.autos_amistosos_app.data.model.LoginResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** Endpoints de autenticación. La ruta es relativa a ApiConfig.BASE_URL. */
public interface AuthApi {

    @POST("backend/controllers/login_api.php")
    Call<LoginResponse> login(@Body LoginRequest solicitud);
}
