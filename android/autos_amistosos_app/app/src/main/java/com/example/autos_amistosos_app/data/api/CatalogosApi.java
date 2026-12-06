package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.base.PersonasResponse;
import retrofit2.Call;
import retrofit2.http.GET;

public interface CatalogosApi {

    @GET("backend/controllers/clientes_api.php")    // ajusta el nombre del archivo
    Call<PersonasResponse> clientes();

    @GET("backend/controllers/empleados_api.php")   // ajusta el nombre del archivo
    Call<PersonasResponse> empleados();
}