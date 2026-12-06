package com.example.autos_amistosos_app.data.model.ventas;

import com.google.gson.annotations.SerializedName;

public class VentaDetalleResponse {

    public Venta datos;
    public String error;

    // Todo como String: Gson convierte números a texto sin problema
    public static class Venta {
        @SerializedName("Fecha_Venta")  public String fecha;
        @SerializedName("Precio_Final") public String precio;
        @SerializedName("Forma_Pago")   public String formaPago;
        @SerializedName("ID_Cliente")   public String idCliente;
        @SerializedName("ID_Empleado")  public String idEmpleado;
        @SerializedName("ID_Vehiculo")  public String idVehiculo;
        @SerializedName("Estado_Venta") public String estado;
    }
}