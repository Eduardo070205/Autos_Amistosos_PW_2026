package com.example.autos_amistosos_app.data.api

import android.content.Context
import com.example.autos_amistosos_app.data.sesion.Sesion
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Cliente HTTP único de la app. Agrega el token de la sesión a cada petición.  */
object ApiClient {
    private var retrofit: Retrofit? = null

    @Synchronized
    fun get(contexto: Context): Retrofit {
        if (retrofit == null) {
            val sesion = Sesion(contexto.getApplicationContext())

            val cliente = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(Interceptor { chain: Interceptor.Chain? ->
                    val peticion = chain!!.request().newBuilder()
                        .header("Accept", "application/json")
                    val token = sesion.token()
                    if (!token.isEmpty()) {
                        peticion.header("Authorization", "Bearer " + token)
                    }
                    chain.proceed(peticion.build())
                })
                .build()

            retrofit = Retrofit.Builder()
                .baseUrl(ApiConfig.BASE_URL)
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit!!
    }
}