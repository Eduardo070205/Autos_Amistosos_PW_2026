<?php
declare(strict_types=1);

require_once __DIR__ . '/../contracts/autenticador_api.php';
require_once __DIR__ . '/../controllers/api_http.php';

/** Adapta el JWT de la cookie web al contrato de autenticacion de la API. */
final class AdaptadorAutenticacionCookie implements AutenticadorApi
{
    public function requerirActor(PDO $pdo, array $roles): string
    {
        $token = $_COOKIE['autos_access_token'] ?? null;
        if (!is_string($token) || $token === '') {
            throw new ErrorApi(401, 'Inicia sesión para continuar.');
        }

        return validarTokenActorApi($pdo, $roles, $token);
    }
}
