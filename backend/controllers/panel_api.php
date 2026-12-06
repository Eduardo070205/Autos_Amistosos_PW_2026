<?php
declare(strict_types=1);

require_once __DIR__ . '/../services/jwt_servicio.php';
require_once __DIR__ . '/../facades/FachadaPanel.php';

header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');

$token = $_COOKIE['autos_access_token'] ?? null;
try {
    $idUsuario = is_string($token) ? obtenerIdDesdeJwt($token) : null;
} catch (RuntimeException $e) {
    error_log($e->getMessage());
    http_response_code(500);
    echo json_encode(['ok' => false, 'mensaje' => 'No se pudo verificar la sesión.']);
    exit;
}

if ($idUsuario === null) {
    http_response_code(401);
    echo json_encode(['ok' => false, 'mensaje' => 'La sesión no es válida.']);
    exit;
}

try {
    $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
    $panel = new FachadaPanel($pdo);
    $rol = $panel->obtenerRolPanel($idUsuario);
    if (!in_array($rol, ['Administrador', 'Empleado'], true)) {
        http_response_code(403);
        echo json_encode(['ok' => false, 'mensaje' => 'No tienes permiso para consultar el panel.']);
        exit;
    }

    $hoy = new DateTimeImmutable('now', new DateTimeZone('America/Mexico_City'));
    echo json_encode(['ok' => true, 'datos' => $panel->obtenerIndicadoresPanel($hoy)]);
} catch (PDOException $e) {
    error_log('Error al cargar indicadores del panel: ' . $e->getMessage());
    http_response_code(500);
    echo json_encode(['ok' => false, 'mensaje' => 'No se pudieron cargar los indicadores.']);
}
