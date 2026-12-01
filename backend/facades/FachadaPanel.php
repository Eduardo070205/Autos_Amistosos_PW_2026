<?php
declare(strict_types=1);

require_once __DIR__ . '/../repositories/usuario_dao.php';
require_once __DIR__ . '/../repositories/venta_dao.php';

/** Simplifica las consultas de usuario y ventas que necesita el panel. */
final class FachadaPanel
{
    private UsuarioDAO $usuarios;
    private VentaDAO $ventas;

    public function __construct(PDO $pdo)
    {
        $this->usuarios = new UsuarioDAO($pdo);
        $this->ventas = new VentaDAO($pdo);
    }

    /** @return array{rol: string|false, ventasDelMes: int|null} */
    public function obtenerDatosPanel(string $idUsuario, DateTimeImmutable $fecha): array
    {
        $rol = $this->usuarios->consultarRolUsuario($idUsuario);
        $ventasDelMes = null;

        if (in_array($rol, ['Administrador', 'Empleado'], true)) {
            try {
                $ventasDelMes = $this->ventas->contarVentasMes(
                    (int) $fecha->format('Y'),
                    (int) $fecha->format('n')
                );
            } catch (PDOException $e) {
                error_log('Error al contar las ventas del mes: ' . $e->getCode());
            }
        }

        return [
            'rol' => $rol,
            'ventasDelMes' => $ventasDelMes,
        ];
    }
}
