package com.example.autos_amistosos_app.data.api

import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.ventas.VentaDetalleResponse
import com.example.autos_amistosos_app.data.model.ventas.VentaRequest
import com.example.autos_amistosos_app.data.model.ventas.VentasResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface VentasApi {
    @GET("backend/controllers/ventas_api.php")
    fun listar(): Call<VentasResponse?>

    @POST("backend/controllers/ventas_api.php")
    fun crear(@Body venta: VentaRequest?): Call<ResultadoResponse?>

    @GET("backend/controllers/ventas_api.php")
    fun obtener(@Query("id") id: Int): Call<VentaDetalleResponse?>

    @PUT("backend/controllers/ventas_api.php")
    fun actualizar(@Query("id") id: Int, @Body venta: VentaRequest?): Call<ResultadoResponse?>

    @DELETE("backend/controllers/ventas_api.php")
    fun cancelar(@Query("id") id: Int): Call<ResultadoResponse?>

    @GET("backend/controllers/ventas_api.php")
    fun filtrar(
        @Query("q") texto: String?,
        @Query("desde") desde: String?,
        @Query("hasta") hasta: String?
    ): Call<VentasResponse?>
}