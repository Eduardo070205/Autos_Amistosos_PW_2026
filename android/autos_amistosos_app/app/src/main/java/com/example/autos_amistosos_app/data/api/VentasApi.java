package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.ventas.VentasResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import com.example.autos_amistosos_app.data.model.base.ResultadoResponse;
import com.example.autos_amistosos_app.data.model.ventas.VentaRequest;
import retrofit2.http.Body;
import retrofit2.http.POST;
import com.example.autos_amistosos_app.data.model.ventas.VentaDetalleResponse;
import retrofit2.http.PUT;
import retrofit2.http.Query;
import retrofit2.http.DELETE;

public interface VentasApi {

    @GET("backend/controllers/ventas_api.php")
    Call<VentasResponse> listar();
    @POST("backend/controllers/ventas_api.php")
    Call<ResultadoResponse> crear(@Body VentaRequest venta);
    @GET("backend/controllers/ventas_api.php")
    Call<VentaDetalleResponse> obtener(@Query("id") int id);
    @PUT("backend/controllers/ventas_api.php")
    Call<ResultadoResponse> actualizar(@Query("id") int id, @Body VentaRequest venta);
    @DELETE("backend/controllers/ventas_api.php")
    Call<ResultadoResponse> cancelar(@Query("id") int id);

    @GET("backend/controllers/ventas_api.php")
    Call<VentasResponse> filtrar(@Query("q") String texto,
                                 @Query("desde") String desde,
                                 @Query("hasta") String hasta);
}