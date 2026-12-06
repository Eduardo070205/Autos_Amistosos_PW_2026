package com.example.autos_amistosos_app.data.model.ventas;

public class VentaRequest {
    public final String fecha_venta;
    public final double precio_final;
    public final String forma_pago;
    public final String id_cliente;
    public final String id_empleado;
    public final String id_vehiculo;

    public VentaRequest(String fecha, double precio, String formaPago,
                        String idCliente, String idEmpleado, String idVehiculo) {
        this.fecha_venta = fecha;
        this.precio_final = precio;
        this.forma_pago = formaPago;
        this.id_cliente = idCliente;
        this.id_empleado = idEmpleado;
        this.id_vehiculo = idVehiculo;
    }
}