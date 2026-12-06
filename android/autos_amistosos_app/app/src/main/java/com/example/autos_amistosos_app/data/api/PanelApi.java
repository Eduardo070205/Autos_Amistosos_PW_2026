package com.example.autos_amistosos_app.data.api;

import com.example.autos_amistosos_app.data.model.panel.PanelResponse;

import retrofit2.Call;
import retrofit2.http.GET;

public interface PanelApi {

    @GET("backend/controllers/panel_api.php")
    Call<PanelResponse> indicadores();
}
