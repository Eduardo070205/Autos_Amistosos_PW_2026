package com.example.autos_amistosos_app.data.api

import com.example.autos_amistosos_app.data.model.base.PersonasResponse
import retrofit2.Call
import retrofit2.http.GET

interface CatalogosApi {
    @GET("backend/controllers/clientes_api.php")
    fun clientes(): Call<PersonasResponse?>

    @GET("backend/controllers/empleados_api.php")
    fun empleados(): Call<PersonasResponse?>
}