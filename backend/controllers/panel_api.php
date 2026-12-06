<?php
declare(strict_types=1);

require_once __DIR__ . '/../services/jwt_servicio.php';
require_once __DIR__ . '/../facades/FachadaPanel.php';
require_once __DIR__ . '/api_http.php';

header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');

try {
    $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
    $panel = new FachadaPanel($pdo);

    $encabezados = function_exists('getallheaders') ? getallheaders() : [];
    $encabezados = is_array($encabezados) ? array_change_key_case($encabezados, CASE_LOWER) : [];
    $hayAutorizacion = isset($_SERVER['HTTP_AUTHORIZATION']) || isset($encabezados['authorization']);

    if ($hayAutorizacion) {
        // Android envía el JWT en Authorization: Bearer <token>.
        requerirActorApi($pdo, ['Administrador', 'Empleado']);
    } else {
        // El panel web conserva la autenticación mediante su cookie de sesión.
        $token = $_COOKIE['autos_access_token'] ?? null;
        try {
            $idUsuario = is_string($token) ? obtenerIdDesdeJwt($token) : null;
        } catch (RuntimeException $e) {
            http_response_code(401);
            echo json_encode(['ok' => false, 'mensaje' => 'La sesión no es válida.']);
            exit;
        }

        if ($idUsuario === null) {
            http_response_code(401);
            echo json_encode(['ok' => false, 'mensaje' => 'La sesión no es válida.']);
            exit;
        }

        $rol = $panel->obtenerRolPanel($idUsuario);
        if (!in_array($rol, ['Administrador', 'Empleado'], true)) {
            http_response_code(403);
            echo json_encode(['ok' => false, 'mensaje' => 'No tienes permiso para consultar el panel.']);
            exit;
        }
    }

    $hoy = new DateTimeImmutable('now', new DateTimeZone('America/Mexico_City'));
    echo json_encode(['ok' => true, 'datos' => $panel->obtenerIndicadoresPanel($hoy)]);
} catch (ErrorApi $e) {
    http_response_code($e->getCode());
    echo json_encode(['ok' => false, 'mensaje' => $e->getMessage()]);
} catch (PDOException $e) {
    error_log('Error al cargar indicadores del panel: ' . $e->getMessage());
    http_response_code(500);
    echo json_encode(['ok' => false, 'mensaje' => 'No se pudieron cargar los indicadores.']);
}
