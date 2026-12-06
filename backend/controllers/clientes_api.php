<?php
declare(strict_types=1);

require_once __DIR__ . '/api_http.php';
require_once __DIR__ . '/../repositories/usuario_dao.php';

ejecutarApi(static function (): array {
    $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
    requerirActorApi($pdo, ['Administrador', 'Empleado']);

    $consulta = $pdo->query(
        "SELECT ID_Cliente AS id_cliente,
                CONCAT_WS(' ', Nombre, Primer_Apellido, Segundo_Apellido) AS nombre_completo
         FROM clientes
         ORDER BY Nombre, Primer_Apellido, Segundo_Apellido, ID_Cliente"
    );

    return [['datos' => $consulta->fetchAll(PDO::FETCH_ASSOC)]];
}, ['GET']);
