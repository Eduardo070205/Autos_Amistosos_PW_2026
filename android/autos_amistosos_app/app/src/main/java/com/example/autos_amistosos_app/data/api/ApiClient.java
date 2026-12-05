package com.example.autos_amistosos_app.data.api;

import android.content.Context;

import com.example.autos_amistosos_app.data.sesion.Sesion;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Cliente HTTP único de la app. Agrega el token de la sesión a cada petición. */
public final class ApiClient {

    private static Retrofit retrofit;

    private ApiClient() { }

    public static synchronized Retrofit get(Context contexto) {
        if (retrofit == null) {
            final Sesion sesion = new Sesion(contexto.getApplicationContext());

            OkHttpClient cliente = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request.Builder peticion = chain.request().newBuilder()
                                .header("Accept", "application/json");
                        String token = sesion.token();
                        if (!token.isEmpty()) {
                            peticion.header("Authorization", "Bearer " + token);
                        }
                        return chain.proceed(peticion.build());
                    })
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(ApiConfig.BASE_URL)
                    .client(cliente)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }
}