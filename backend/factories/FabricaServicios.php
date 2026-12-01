<?php
declare(strict_types=1);

require_once __DIR__ . '/../repositories/modelo_dao.php';
require_once __DIR__ . '/../repositories/vehiculo_dao.php';
require_once __DIR__ . '/../repositories/venta_dao.php';
require_once __DIR__ . '/../repositories/usuario_dao.php';
require_once __DIR__ . '/../services/modelo_servicio.php';
require_once __DIR__ . '/../services/vehiculo_servicio.php';
require_once __DIR__ . '/../services/venta_servicio.php';
require_once __DIR__ . '/../services/usuario_servicio.php';

/** Centraliza la construccion de servicios y sus DAO. */
final class FabricaServicios
{
    public static function crearModeloServicio(PDO $pdo): ModeloServicio
    {
        return new ModeloServicio(new ModeloDAO($pdo));
    }

    public static function crearVehiculoServicio(PDO $pdo): VehiculoServicio
    {
        return new VehiculoServicio(new VehiculoDAO($pdo));
    }

    public static function crearVentaServicio(PDO $pdo): VentaServicio
    {
        return new VentaServicio(new VentaDAO($pdo));
    }

    public static function crearUsuarioServicio(PDO $pdo): UsuarioServicio
    {
        return new UsuarioServicio(new UsuarioDAO($pdo));
    }
}
