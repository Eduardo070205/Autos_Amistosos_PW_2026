package com.example.autos_amistosos_app.data.api

/** Dirección de tu servidor. Debe terminar con "/".  */
object ApiConfig {
    // EMULADOR de Android Studio: 10.0.2.2 es el "localhost" de tu PC.
    // CELULAR REAL: usa la IP de tu PC en la misma red wifi, p. ej. http://192.168.1.50/AutosAmistosos/
    // PRODUCCIÓN: siempre https://tudominio.com/
    // Cambia "AutosAmistosos" por la carpeta de tu proyecto web dentro de htdocs/www.
    const val BASE_URL: String =
        "https://app-56a90a19-f49c-4aba-9324-6100ce9f988a.cleverapps.io/" //public static final String BASE_URL = "http://192.168.0.10/proyecto_final_beta/";
}
