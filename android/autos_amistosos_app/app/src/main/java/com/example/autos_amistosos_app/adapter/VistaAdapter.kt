package com.example.autos_amistosos_app.adapter

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

/**
 * Adapter de UNA sola fila que muestra una vista ya inflada.
 * Se usa para el encabezado (título, filtros) y el pie de la lista, de modo que
 * el RecyclerView sea lo único que se desplaza y las filas se creen de forma perezosa.
 */
class VistaAdapter(private val vista: View) : RecyclerView.Adapter<VistaAdapter.VH>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        return VH(vista)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        // Nada que enlazar: la vista ya está lista
    }

    override fun getItemCount(): Int = 1

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView)
}