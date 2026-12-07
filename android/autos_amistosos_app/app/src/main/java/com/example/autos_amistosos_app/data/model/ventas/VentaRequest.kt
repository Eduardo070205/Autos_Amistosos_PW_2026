package com.example.autos_amistosos_app.data.model.ventas

class VentaRequest(
    val fecha_venta: String?, val precio_final: Double, val forma_pago: String?,
    val id_cliente: String?, val id_empleado: String?, val id_vehiculo: String?
) 