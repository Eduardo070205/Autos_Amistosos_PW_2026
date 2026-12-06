<?php
declare(strict_types=1);

require_once __DIR__ . '/../contracts/venta_escritura.php';
require_once __DIR__ . '/../contracts/venta_lectura.php';

class VentaDAO implements VentaEscritura, VentaLectura
{
    private PDO $conexion;

    private const CONSULTA_VENTAS = 'SELECT v.*, venta.Estado_Venta
        FROM vista_ventas AS v INNER JOIN ventas AS venta ON venta.ID_Venta = v.ID_Venta';

    private const ORDEN_VENTAS = ' ORDER BY v.Fecha_Venta DESC, v.ID_Venta DESC';

    public function __construct(PDO $conexion)
    {
        $this->conexion = $conexion;
    }

    public function agregarVenta(Venta $venta): bool
    {
        $stmt = $this->conexion->prepare('CALL registrar_venta(?, ?, ?, ?, ?, ?)');
        try {
            $stmt->execute($this->datosVenta($venta));
            $idVenta = $stmt->fetchColumn();
            if ($idVenta === false) {
                return false;
            }
            $venta->setIdVenta((int) $idVenta);
            return true;
        } finally {
            $stmt->closeCursor();
        }
    }

    public function actualizarVenta(Venta $venta): bool
    {
        $idVenta = $venta->getIdVenta();
        if ($idVenta === null) {
            throw new InvalidArgumentException('Se necesita el ID para actualizar la venta.');
        }

        $stmt = $this->conexion->prepare(
            'UPDATE ventas SET Fecha_Venta = ?, Precio_Final = ?, Forma_Pago = ?,
                               ID_Cliente = ?, ID_Empleado = ?
             WHERE ID_Vehiculo = ? AND ID_Venta = ? AND Estado_Venta = \'Activa\''
        );
        $datos = $this->datosVenta($venta);
        $datos[] = $idVenta;
        $stmt->execute($datos);
        if ($stmt->rowCount() === 1) {
            return true;
        }

        // MySQL también devuelve cero cuando los valores ya son los mismos.
        $actual = $this->consultarVentaID($idVenta);
        return $actual !== false && $actual['Estado_Venta'] === 'Activa'
            && $actual['ID_Vehiculo'] === $venta->getIdVehiculo();
    }

    public function cancelarVenta(int $idVenta): bool
    {
        $stmt = $this->conexion->prepare('CALL cancelar_venta(?)');
        try {
            return $stmt->execute([$idVenta]);
        } finally {
            $stmt->closeCursor();
        }
    }

    public function consultarVentas(): array
    {
        return $this->conexion->query(self::CONSULTA_VENTAS . self::ORDEN_VENTAS)->fetchAll(PDO::FETCH_ASSOC);
    }

    /** @return list<array<string, mixed>> */
    public function consultarVentasRecientes(): array
    {
        return $this->conexion->query(
            self::CONSULTA_VENTAS . self::ORDEN_VENTAS . ' LIMIT 5'
        )->fetchAll(PDO::FETCH_ASSOC);
    }

    public function consultarBitacoraVentas(): array
    {
        $stmt = $this->conexion->query(
            'SELECT b.ID_Venta, b.Evento, b.Fecha_Evento
             FROM bitacora_ventas AS b INNER JOIN ventas AS v ON v.ID_Venta = b.ID_Venta
             ORDER BY b.ID_Venta, b.ID_Bitacora'
        );

        $bitacora = [];
        foreach ($stmt as $movimiento) {
            $bitacora[$movimiento['ID_Venta']][] = [
                'evento' => $movimiento['Evento'],
                'fecha' => $movimiento['Fecha_Evento'],
            ];
        }

        return $bitacora;
    }

    public function consultarVentaID(int $idVenta)
    {
        $stmt = $this->conexion->prepare(self::CONSULTA_VENTAS . ' WHERE v.ID_Venta = ?');
        $stmt->execute([$idVenta]);
        return $stmt->fetch(PDO::FETCH_ASSOC);
    }

    public function consultarVentaParaCambio(int $idVenta): array|false
    {
        $stmt = $this->conexion->prepare('SELECT * FROM ventas WHERE ID_Venta = ? FOR UPDATE');
        $stmt->execute([$idVenta]);
        return $stmt->fetch(PDO::FETCH_ASSOC);
    }

    public function consultarVentasBusqueda(string $criterio, string $valor): array
    {
        // Solo se agregan condiciones SQL definidas aquí. El valor se envía por separado.
        $condiciones = [
            'id' => 'v.ID_Venta = ?',
            'fecha_venta' => 'v.Fecha_Venta = ?',
            'precio_final' => 'v.Precio_Final = ?',
            'forma_pago' => 'v.Forma_Pago = ?',
            'id_cliente' => 'v.ID_Cliente = ?',
            'id_empleado' => 'v.ID_Empleado = ?',
            'id_vehiculo' => 'v.ID_Vehiculo = ?',
            'cliente' => 'LOCATE(?, v.Cliente) > 0',
            'vin' => 'LOCATE(?, v.Numero_Serie) > 0',
        ];
        if (!isset($condiciones[$criterio])) {
            throw new InvalidArgumentException('Criterio de búsqueda no permitido.');
        }

        $sql = self::CONSULTA_VENTAS . ' WHERE ' . $condiciones[$criterio] . self::ORDEN_VENTAS;
        $stmt = $this->conexion->prepare($sql);
        $stmt->execute([$valor]);
        return $stmt->fetchAll(PDO::FETCH_ASSOC);
    }

    public function consultarVentasFiltro(string $texto, ?string $desde, ?string $hasta): array
    {
        $condiciones = [];
        $parametros = [];

        if ($texto !== '') {
            $condiciones[] = '(LOCATE(?, CAST(v.ID_Venta AS CHAR)) > 0
                OR LOCATE(?, v.Cliente) > 0
                OR LOCATE(?, v.Numero_Serie) > 0)';
            array_push($parametros, $texto, $texto, $texto);
        }
        if ($desde !== null) {
            $condiciones[] = 'v.Fecha_Venta >= ?';
            $parametros[] = $desde;
        }
        if ($hasta !== null) {
            $condiciones[] = 'v.Fecha_Venta <= ?';
            $parametros[] = $hasta;
        }

        $sql = self::CONSULTA_VENTAS;
        if ($condiciones !== []) {
            $sql .= ' WHERE ' . implode(' AND ', $condiciones);
        }
        $sql .= self::ORDEN_VENTAS;
        $stmt = $this->conexion->prepare($sql);
        $stmt->execute($parametros);
        return $stmt->fetchAll(PDO::FETCH_ASSOC);
    }

    private function datosVenta(Venta $venta): array
    {
        return [
            $venta->getFechaVenta()->format('Y-m-d'),
            $venta->getPrecioFinal(),
            $venta->getFormaPago(),
            $venta->getIdCliente(),
            $venta->getIdEmpleado(),
            $venta->getIdVehiculo(),
        ];
    }

    public function contarVentasMes(int $anio, int $mes): int
    {
        $stmt = $this->conexion->prepare('SELECT total_ventas_mes(?, ?)');
        $stmt->execute([$anio, $mes]);

        return (int) $stmt->fetchColumn();
    }

    /** @return list<array{mes: string, unidades: int}> */
    public function consultarUnidadesVendidasUltimosSeisMeses(DateTimeImmutable $fecha): array
    {
        $inicio = $fecha->modify('first day of this month')->modify('-5 months');
        $fin = $fecha->modify('first day of next month');

        $stmt = $this->conexion->prepare(
            "SELECT DATE_FORMAT(Fecha_Venta, '%Y-%m') AS mes, COUNT(*) AS unidades
             FROM ventas
             WHERE Fecha_Venta >= ? AND Fecha_Venta < ? AND Estado_Venta = 'Activa'
             GROUP BY DATE_FORMAT(Fecha_Venta, '%Y-%m')
             ORDER BY mes"
        );
        $stmt->execute([$inicio->format('Y-m-d'), $fin->format('Y-m-d')]);
        $totales = [];
        foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $fila) {
            $totales[$fila['mes']] = (int) $fila['unidades'];
        }

        $resultado = [];
        for ($mes = $inicio; $mes < $fin; $mes = $mes->modify('+1 month')) {
            $periodo = $mes->format('Y-m');
            $resultado[] = [
                'mes' => $periodo,
                'unidades' => $totales[$periodo] ?? 0,
            ];
        }

        return $resultado;
    }
}
