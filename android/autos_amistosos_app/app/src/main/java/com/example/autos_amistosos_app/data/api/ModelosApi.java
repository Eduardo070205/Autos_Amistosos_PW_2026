package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse;
import retrofit2.Call;
import retrofit2.http.GET;

import com.example.autos_amistosos_app.data.model.modelos.ModeloRequest;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Query;
import retrofit2.http.DELETE;
import com.example.autos_amistosos_app.data.model.modelos.ModeloDetalleResponse;

public interface ModelosApi {

    @GET("backend/controllers/modelos_api.php")
    Call<ModelosResponse> listar();

    @POST("backend/controllers/modelos_api.php")
    Call<ResultadoResponse> crear(@Body ModeloRequest modelo);

    @PUT("backend/controllers/modelos_api.php")
    Call<ResultadoResponse> actualizar(@Query("id") int id, @Body ModeloRequest modelo);

    @GET("backend/controllers/modelos_api.php")
    Call<ModeloDetalleResponse> obtener(@Query("id") int id);

    @DELETE("backend/controllers/modelos_api.php")
    Call<ResultadoResponse> eliminar(@Query("id") int id);

    @GET("backend/controllers/modelos_api.php")
    Call<ModelosResponse> buscar(@Query("criterio") String criterio,
                                 @Query("valor") String valor);

}