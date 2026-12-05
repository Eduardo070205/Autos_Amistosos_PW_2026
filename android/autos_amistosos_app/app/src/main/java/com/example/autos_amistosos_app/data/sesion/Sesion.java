package com.example.autos_amistosos_app.data.sesion;

import android.content.Context;
import android.content.SharedPreferences;

/** Guarda los datos de la sesión del usuario (equivale a la cookie/JWT de la web). */
public class Sesion {

    private static final String PREFS = "sesion_autos_amistosos";
    private final SharedPreferences prefs;

    public Sesion(Context contexto) {
        prefs = contexto.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void guardar(String token, String nombre, String rol) {
        prefs.edit().putString("token", token).putString("nombre", nombre).putString("rol", rol).apply();
    }

    public String token()  { return prefs.getString("token", ""); }
    public String nombre() { return prefs.getString("nombre", ""); }
    public String rol()    { return prefs.getString("rol", ""); }

    public boolean activa()           { return !token().isEmpty(); }
    public boolean esAdministrador()  { return "Administrador".equals(rol()); }

    public void cerrar() { prefs.edit().clear().apply(); }

    /** Misma lógica que menu_lateral.php: inicial del primer y del último nombre. */
    public String iniciales() {
        String n = nombre().trim();
        if (n.isEmpty()) return "";
        String[] partes = n.split("\\s+");
        String r = partes[0].substring(0, 1);
        if (partes.length > 1) r += partes[partes.length - 1].substring(0, 1);
        return r.toUpperCase();
    }
}
