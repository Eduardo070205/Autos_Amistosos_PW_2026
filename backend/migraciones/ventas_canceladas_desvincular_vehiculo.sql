-- Conserva una instantánea del vehículo en la venta y libera la FK al cancelar.
ALTER TABLE ventas
    ADD COLUMN ID_Vehiculo_Referencia CHAR(6) NULL AFTER ID_Vehiculo,
    ADD COLUMN Numero_Serie_Historico CHAR(17) NULL AFTER ID_Vehiculo_Referencia,
    ADD COLUMN Nombre_Modelo_Historico VARCHAR(100) NULL AFTER Numero_Serie_Historico;

UPDATE ventas AS venta
INNER JOIN vehiculos AS vehiculo ON vehiculo.ID_Vehiculo = venta.ID_Vehiculo
INNER JOIN modelos AS modelo ON modelo.ID_Modelo = vehiculo.ID_Modelo
SET venta.ID_Vehiculo_Referencia = vehiculo.ID_Vehiculo,
    venta.Numero_Serie_Historico = vehiculo.Numero_Serie,
    venta.Nombre_Modelo_Historico = modelo.Nombre_Modelo;

UPDATE ventas
SET ID_Vehiculo = NULL
WHERE Estado_Venta = 'Cancelada';

ALTER TABLE ventas
    DROP FOREIGN KEY FK_ID_Vehiculo_Ventas_RESTRICT,
    MODIFY COLUMN ID_Vehiculo CHAR(6) NULL,
    ADD CONSTRAINT FK_ID_Vehiculo_Ventas_SET_NULL
        FOREIGN KEY (ID_Vehiculo) REFERENCES vehiculos (ID_Vehiculo)
        ON DELETE SET NULL ON UPDATE CASCADE;

DROP TRIGGER IF EXISTS registrar_cancelacion_venta;
DELIMITER $$
CREATE TRIGGER registrar_cancelacion_venta
AFTER UPDATE ON ventas
FOR EACH ROW
BEGIN
    IF OLD.Estado_Venta = 'Activa' AND NEW.Estado_Venta = 'Cancelada' THEN
        INSERT INTO bitacora_ventas (ID_Venta, ID_Vehiculo, Evento)
        VALUES (NEW.ID_Venta, COALESCE(NEW.ID_Vehiculo, NEW.ID_Vehiculo_Referencia), 'Cancelada');
    END IF;
END$$

DROP PROCEDURE IF EXISTS cancelar_venta$$
CREATE PROCEDURE cancelar_venta(IN p_id_venta INT)
BEGIN
    DECLARE v_id_vehiculo CHAR(6) DEFAULT NULL;
    DECLARE v_numero_serie CHAR(17) DEFAULT NULL;
    DECLARE v_nombre_modelo VARCHAR(100) DEFAULT NULL;

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    SELECT venta.ID_Vehiculo, vehiculo.Numero_Serie, modelo.Nombre_Modelo
    INTO v_id_vehiculo, v_numero_serie, v_nombre_modelo
    FROM ventas AS venta
    INNER JOIN vehiculos AS vehiculo ON vehiculo.ID_Vehiculo = venta.ID_Vehiculo
    INNER JOIN modelos AS modelo ON modelo.ID_Modelo = vehiculo.ID_Modelo
    WHERE venta.ID_Venta = p_id_venta AND venta.Estado_Venta = 'Activa'
    FOR UPDATE;

    IF v_id_vehiculo IS NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La venta no existe o ya fue cancelada.';
    END IF;

    UPDATE ventas
    SET Estado_Venta = 'Cancelada',
        ID_Vehiculo_Referencia = v_id_vehiculo,
        Numero_Serie_Historico = v_numero_serie,
        Nombre_Modelo_Historico = v_nombre_modelo,
        ID_Vehiculo = NULL
    WHERE ID_Venta = p_id_venta AND Estado_Venta = 'Activa';

    IF ROW_COUNT() <> 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'La venta no existe o ya fue cancelada.';
    END IF;

    UPDATE vehiculos
    SET Estado = 'Disponible'
    WHERE ID_Vehiculo = v_id_vehiculo
      AND Estado = 'Vendido'
      AND NOT EXISTS (
          SELECT 1 FROM ventas
          WHERE ID_Vehiculo = v_id_vehiculo
            AND Estado_Venta = 'Activa'
      );

    IF ROW_COUNT() <> 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede devolver el vehículo al inventario.';
    END IF;

    COMMIT;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS impedir_baja_vehiculo_venta_activa;
DELIMITER $$
CREATE TRIGGER impedir_baja_vehiculo_venta_activa
BEFORE DELETE ON vehiculos
FOR EACH ROW
BEGIN
    IF EXISTS (
        SELECT 1 FROM ventas
        WHERE ID_Vehiculo = OLD.ID_Vehiculo AND Estado_Venta = 'Activa'
    ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'No se puede eliminar un vehículo con una venta activa.';
    END IF;
END$$
DELIMITER ;

CREATE OR REPLACE VIEW vista_ventas AS
SELECT venta.ID_Venta,
       venta.Fecha_Venta,
       venta.Precio_Final,
       venta.Forma_Pago,
       venta.ID_Cliente,
       venta.ID_Empleado,
       COALESCE(venta.ID_Vehiculo, venta.ID_Vehiculo_Referencia) AS ID_Vehiculo,
       CONCAT_WS(' ', cliente.Nombre, cliente.Primer_Apellido, cliente.Segundo_Apellido) AS Cliente,
       CONCAT_WS(' ', empleado.Nombre, empleado.Primer_Apellido, empleado.Segundo_Apellido) AS Empleado,
       COALESCE(vehiculo.Numero_Serie, venta.Numero_Serie_Historico) AS Numero_Serie,
       COALESCE(modelo.Nombre_Modelo, venta.Nombre_Modelo_Historico) AS Nombre_Modelo
FROM ventas AS venta
INNER JOIN clientes AS cliente ON cliente.ID_Cliente = venta.ID_Cliente
INNER JOIN empleados AS empleado ON empleado.ID_Empleado = venta.ID_Empleado
LEFT JOIN vehiculos AS vehiculo ON vehiculo.ID_Vehiculo = venta.ID_Vehiculo
LEFT JOIN modelos AS modelo ON modelo.ID_Modelo = vehiculo.ID_Modelo;
