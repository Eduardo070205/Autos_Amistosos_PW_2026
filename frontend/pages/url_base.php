<?php
declare(strict_types=1);

/** Devuelve la URL base desde la que las páginas existentes resuelven sus recursos. */
function obtenerBaseFrontend(): string
{
    return obtenerBaseAplicacion() . 'frontend/pages/';
}

function obtenerBaseAplicacion(): string
{
    $raizPublica = realpath(dirname(__DIR__, 2));
    $documentRoot = realpath((string) ($_SERVER['DOCUMENT_ROOT'] ?? ''));

    if ($raizPublica === false || $documentRoot === false) {
        return '/';
    }

    $raizPublica = str_replace('\\', '/', $raizPublica);
    $documentRoot = rtrim(str_replace('\\', '/', $documentRoot), '/');
    $prefijo = strcasecmp(substr($raizPublica, 0, strlen($documentRoot)), $documentRoot) === 0
        ? substr($raizPublica, strlen($documentRoot))
        : '';

    return '/' . trim($prefijo, '/') . (trim($prefijo, '/') === '' ? '' : '/');
}
