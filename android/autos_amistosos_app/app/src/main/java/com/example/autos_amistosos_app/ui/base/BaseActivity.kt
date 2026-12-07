package com.example.autos_amistosos_app.ui.base

import android.app.Activity
import android.app.DatePickerDialog
import android.app.DatePickerDialog.OnDateSetListener
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputFilter
import android.text.InputFilter.AllCaps
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.DatePicker
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.example.autos_amistosos_app.R
import com.example.autos_amistosos_app.data.sesion.Sesion
import com.example.autos_amistosos_app.ui.login.LoginActivity
import com.example.autos_amistosos_app.ui.modelos.ModelosActivity
import com.example.autos_amistosos_app.ui.panel.PanelActivity
import com.example.autos_amistosos_app.ui.vehiculos.VehiculosActivity
import com.example.autos_amistosos_app.ui.ventas.VentasActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla base: contiene el menú lateral (botón de menú, opciones, cerrar sesión)
 * y utilidades comunes. Todas las pantallas con menú heredan de esta clase.
 */
abstract class BaseActivity : AppCompatActivity() {
    protected var drawerLayout: DrawerLayout? = null
    protected val sesion: Sesion by lazy { Sesion(this) }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)
        aplicarMayusculas(getWindow().getDecorView())
    }

    private fun aplicarMayusculas(vista: View?) {
        if (vista is EditText) {
            val campo = vista
            val tipo = campo.getInputType()
            val clase = tipo and InputType.TYPE_MASK_CLASS
            val variacion = tipo and InputType.TYPE_MASK_VARIATION
            val esContrasena = clase == InputType.TYPE_CLASS_TEXT
                    && (variacion == InputType.TYPE_TEXT_VARIATION_PASSWORD || variacion == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || variacion == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
            if (!esContrasena && clase == InputType.TYPE_CLASS_TEXT) {
                val filtros = campo.getFilters()
                for (filtro in filtros) {
                    if (filtro is AllCaps) return
                }
                val nuevos = arrayOfNulls<InputFilter>(filtros.size + 1)
                System.arraycopy(filtros, 0, nuevos, 0, filtros.size)
                nuevos[filtros.size] = AllCaps()
                campo.setFilters(nuevos)
            }
            return
        }
        if (vista is ViewGroup) {
            val grupo = vista
            for (i in 0..<grupo.getChildCount()) {
                aplicarMayusculas(grupo.getChildAt(i))
            }
        }
    }

    /** Llamar en onCreate DESPUÉS de setContentView().  */
    protected fun configurarMenu() {
        drawerLayout = findViewById<DrawerLayout?>(R.id.drawerLayout)

        // Botón de la barra superior
        findViewById<View?>(R.id.btnMenu)!!.setOnClickListener(View.OnClickListener { v: View? ->
            drawerLayout!!.openDrawer(
                GravityCompat.START
            )
        })

        // Botón "atrás": si el menú está abierto, solo lo cierra
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout!!.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout!!.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        // Opciones que ya tienen pantalla
        enlazar(R.id.navPanel, PanelActivity::class.java)
        enlazar(R.id.navModelos, ModelosActivity::class.java)
        enlazar(R.id.navVehiculos, VehiculosActivity::class.java)
        enlazar(R.id.navVentas, VentasActivity::class.java)

        // Opciones que todavía no tienen pantalla
        pendiente(R.id.navClientes, "Clientes")
        pendiente(R.id.navFinanciamiento, "Financiamiento")
        pendiente(R.id.navPruebas, "Pruebas de manejo")
        pendiente(R.id.navCitas, "Citas")
        pendiente(R.id.navReportes, "Reportes")
        pendiente(R.id.navConfiguracion, "Configuración")

        // "Registrar usuario" solo lo ve un administrador
        val registrar = findViewById<View>(R.id.navRegistrarUsuario)
        registrar.setVisibility(if (sesion.esAdministrador()) View.VISIBLE else View.GONE)
        pendiente(R.id.navRegistrarUsuario, "Registrar usuario")

        findViewById<View?>(R.id.navCerrarSesion)!!.setOnClickListener(View.OnClickListener { v: View? -> confirmarCierreSesion() })

        // Tarjeta de usuario del menú
        val sideUser = findViewById<View>(R.id.sideUser)
        if (sesion.nombre().isEmpty()) {
            sideUser.setVisibility(View.GONE)
        } else {
            (findViewById<View?>(R.id.tvNombreSidebar) as TextView).setText(sesion.nombre())
            (findViewById<View?>(R.id.tvInicialesSidebar) as TextView).setText(sesion.iniciales())
        }
    }

    private fun enlazar(idVista: Int, destino: Class<out Activity?>) {
        findViewById<View?>(idVista)!!.setOnClickListener(View.OnClickListener { v: View? ->
            irA(
                destino
            )
        })
    }

    private fun pendiente(idVista: Int, nombre: String?) {
        findViewById<View?>(idVista)!!.setOnClickListener(View.OnClickListener { v: View? ->
            drawerLayout!!.closeDrawer(GravityCompat.START)
            toast(nombre + " estará disponible próximamente.")
        })
    }

    /** Navega a una pantalla principal. Si ya existe en la pila, vuelve a ella.  */
    protected fun irA(destino: Class<out Activity?>) {
        if (drawerLayout != null) drawerLayout!!.closeDrawer(GravityCompat.START)
        if (destino == javaClass) return  // ya estamos aquí


        val intent = Intent(this, destino)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)

        // Entre secciones (no hacia el panel) se cierra la actual para no acumular pantallas
        if (this !is PanelActivity && destino != PanelActivity::class.java) {
            finish()
        }
    }

    private fun confirmarCierreSesion() {
        drawerLayout!!.closeDrawer(GravityCompat.START)
        MaterialAlertDialogBuilder(this)
            .setTitle("¿Cerrar sesión?")
            .setMessage("Tendrás que iniciar sesión de nuevo para entrar al panel.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(
                "Cerrar sesión",
                DialogInterface.OnClickListener { d: DialogInterface?, w: Int ->
                    sesion.cerrar()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    startActivity(intent)
                })
            .show()
    }

    // ---------------- utilidades ----------------
    protected fun toast(mensaje: String?) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
    }

    /** Crea un diálogo con uno de los layouts dialog_*.xml (fondo transparente, 92% del ancho).  */
    protected fun crearDialogo(layoutRes: Int): Dialog {
        val dialogo = Dialog(this)
        dialogo.setContentView(layoutRes)
        val ventana = dialogo.getWindow()
        if (ventana != null) {
            ventana.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val ancho = (getResources().getDisplayMetrics().widthPixels * 0.92).toInt()
            ventana.setLayout(ancho, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return dialogo
    }

    /** Hace que un EditText de solo lectura abra un selector de fecha (formato yyyy-MM-dd).  */
    protected fun configurarFecha(campo: EditText?) {
        if (campo == null) return
        campo.setOnClickListener(View.OnClickListener { v: View? ->
            val c = Calendar.getInstance()
            DatePickerDialog(
                this,
                OnDateSetListener { vista: DatePicker?, anio: Int, mes: Int, dia: Int ->
                    campo.setText(
                        String.format(
                            Locale.US, "%04d-%02d-%02d", anio, mes + 1, dia
                        )
                    )
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
            ).show()
        })
    }

    protected fun texto(campo: EditText?): String {
        return campo?.getText()?.toString()?.trim { it <= ' ' } ?: ""
    }

    protected fun requerido(campo: EditText?): Boolean {
        if (campo == null || texto(campo).isEmpty()) {
            campo?.setError("Campo obligatorio")
            return false
        }
        return true
    }

    protected fun limpiar(vararg campos: EditText?) {
        for (campo in campos) {
            campo?.setText("")
            campo?.setError(null)
        }
    }

    protected fun ocultarBarrasSistema() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false)
        val c =
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
        c.setSystemBarsBehavior(
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        )
        c.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ocultarBarrasSistema() // se vuelven a ocultar tras un diálogo o el teclado
    }
}
