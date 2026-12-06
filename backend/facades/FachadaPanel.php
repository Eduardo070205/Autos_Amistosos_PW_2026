<?php
declare(strict_types=1);

require_once __DIR__ . '/../repositories/usuario_dao.php';
require_once __DIR__ . '/../repositories/venta_dao.php';
require_once __DIR__ . '/../repositories/vehiculo_dao.php';

/** Simplifica las consultas de usuario y ventas que necesita el panel. */
final class FachadaPanel
{
    private UsuarioDAO $usuarios;
    private VentaDAO $ventas;
    private VehiculoDAO $vehiculos;

    public function __construct(PDO $pdo)
    {
        $this->usuarios = new UsuarioDAO($pdo);
        $this->ventas = new VentaDAO($pdo);
        $this->vehiculos = new VehiculoDAO($pdo);
    }

    public function obtenerRolPanel(string $idUsuario): string|false
    {
        return $this->usuarios->consultarRolUsuario($idUsuario);
    }

    /** @return array{ventasDelMes: int, vehiculosDisponibles: int, clientesActivos: int, ventasUltimosSeisMeses: list<array{mes: string, unidades: int}>, ventasRecientes: list<array<string, mixed>>} */
    public function obtenerIndicadoresPanel(DateTimeImmutable $fecha): array
    {
        return [
            'ventasDelMes' => $this->ventas->contarVentasMes(
                (int) $fecha->format('Y'),
                (int) $fecha->format('n')
            ),
            'vehiculosDisponibles' => $this->vehiculos->contarVehiculosDisponibles(),
            'clientesActivos' => $this->usuarios->contarClientes(),
            'ventasUltimosSeisMeses' => $this->ventas->consultarUnidadesVendidasUltimosSeisMeses($fecha),
            'ventasRecientes' => $this->ventas->consultarVentasRecientes(),
        ];
    }
}
