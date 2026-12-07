package com.example.autos_amistosos_app.data.sesion

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

/** Guarda los datos de la sesión del usuario (equivale a la cookie/JWT de la web).  */
class Sesion(contexto: Context) {
    private val prefs: SharedPreferences

    init {
        prefs = contexto.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    fun guardar(token: String?, nombre: String?, rol: String?) {
        prefs.edit().putString("token", token).putString("nombre", nombre).putString("rol", rol)
            .apply()
    }

    fun token(): String {
        return prefs.getString("token", "")!!
    }

    fun nombre(): String {
        return prefs.getString("nombre", "")!!
    }

    fun rol(): String {
        return prefs.getString("rol", "")!!
    }

    fun activa(): Boolean {
        return !token().isEmpty()
    }

    fun esAdministrador(): Boolean {
        return "Administrador" == rol()
    }

    fun cerrar() {
        prefs.edit().clear().apply()
    }

    /** Misma lógica que menu_lateral.php: inicial del primer y del último nombre.  */
    fun iniciales(): String {
        val n = nombre().trim { it <= ' ' }
        if (n.isEmpty()) return ""
        val partes: Array<String?> =
            n.split("\\s+".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        var r = partes[0]!!.substring(0, 1)
        if (partes.size > 1) r += partes[partes.size - 1]!!.substring(0, 1)
        return r.uppercase(Locale.getDefault())
    }

    companion object {
        private const val PREFS = "sesion_autos_amistosos"
    }
}
