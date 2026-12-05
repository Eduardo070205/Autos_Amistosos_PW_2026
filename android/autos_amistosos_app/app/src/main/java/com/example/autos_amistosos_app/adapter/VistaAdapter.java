package com.example.autos_amistosos_app.adapter;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Adapter de UNA sola fila que muestra una vista ya inflada.
 * Se usa para el encabezado (título, filtros) y el pie de la lista, de modo que
 * el RecyclerView sea lo único que se desplaza y las filas se creen de forma perezosa.
 */
public class VistaAdapter extends RecyclerView.Adapter<VistaAdapter.VH> {

    private final View vista;

    public VistaAdapter(View vista) {
        this.vista = vista;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        // Nada que enlazar: la vista ya está lista
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    static class VH extends RecyclerView.ViewHolder {
        VH(@NonNull View itemView) {
            super(itemView);
        }
    }
}