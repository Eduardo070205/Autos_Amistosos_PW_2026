<?php
declare(strict_types=1);

require_once __DIR__ . '/../../services/jwt_servicio.php';
require_once __DIR__ . '/../../repositories/usuario_dao.php';

function exigirAccesoWeb(
    array $roles,
    ?string $urlLogin = null,
    ?string &$idUsuario = null
): PDO
{
    $token = $_COOKIE['autos_access_token'] ?? null;

    try {
        $idUsuario = is_string($token) && $token !== ''
            ? obtenerIdDesdeJwt($token)
            : null;

        if ($idUsuario === null) {
            if ($urlLogin === null) {
                $raizAplicacion = realpath(dirname(__DIR__, 3));
                $documentRoot = realpath((string) ($_SERVER['DOCUMENT_ROOT'] ?? ''));
                $prefijo = '';
                if ($raizAplicacion !== false && $documentRoot !== false) {
                    $raizAplicacion = str_replace('\\', '/', $raizAplicacion);
                    $documentRoot = rtrim(str_replace('\\', '/', $documentRoot), '/');
                    if (strcasecmp(substr($raizAplicacion, 0, strlen($documentRoot)), $documentRoot) === 0) {
                        $prefijo = substr($raizAplicacion, strlen($documentRoot));
                    }
                }
                $urlLogin = '/' . trim(str_replace('\\', '/', $prefijo), '/') . (trim($prefijo, '/') === '' ? '' : '/') . 'login';
            }
            header('Location: ' . $urlLogin, true, 303);
            exit;
        }

        $pdo = require __DIR__ . '/../../config/database/conexion_bd.php';
        $rol = (new UsuarioDAO($pdo))->consultarRolUsuario($idUsuario);
    } catch (RuntimeException $e) {
        error_log('Error al verificar acceso web: ' . $e->getMessage());
        http_response_code(500);
        exit('No se pudo verificar el acceso.');
    }

    if (!in_array($rol, $roles, true)) {
        http_response_code(403);
        exit('No tienes permiso para acceder a esta página.');
    }

    return $pdo;
}
