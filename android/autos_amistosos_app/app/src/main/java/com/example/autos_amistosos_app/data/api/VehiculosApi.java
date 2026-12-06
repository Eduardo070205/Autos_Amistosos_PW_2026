package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoRequest;
import retrofit2.http.Body;
import retrofit2.http.POST;
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse;
import retrofit2.http.PUT;
import retrofit2.http.Query;
import retrofit2.http.DELETE;

public interface VehiculosApi {

    @GET("backend/controllers/vehiculos_api.php")
    Call<VehiculosResponse> listar();
    @POST("backend/controllers/vehiculos_api.php")
    Call<ResultadoResponse> crear(@Body VehiculoRequest vehiculo);
    @GET("backend/controllers/vehiculos_api.php")
    Call<VehiculoDetalleResponse> obtener(@Query("id") String id);
    @PUT("backend/controllers/vehiculos_api.php")
    Call<ResultadoResponse> actualizar(@Query("id") String id, @Body VehiculoRequest vehiculo);
    @DELETE("backend/controllers/vehiculos_api.php")
    Call<ResultadoResponse> eliminar(@Query("id") String id);
    @GET("backend/controllers/vehiculos_api.php")
    Call<VehiculosResponse> buscar(@Query("criterio") String criterio,
                                   @Query("valor") String valor);
}