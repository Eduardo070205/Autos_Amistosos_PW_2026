<?php

declare(strict_types=1);

require_once __DIR__ . '/../models/vehiculo.php';
require_once __DIR__ . '/../contracts/vehiculo_escritura.php';
require_once __DIR__ . '/../contracts/vehiculo_lectura.php';

// Implementacion con SQL de los contratos de lectura y escritura.
class VehiculoDAO implements VehiculoEscritura, VehiculoLectura
{

    private PDO $conexion;

    // Usar la conexion recibida; permite probar con otro PDO sin cambiar la clase.
    public function __construct(PDO $conexion)
    {
        $this->conexion = $conexion;
    }

    // ---------------- ALTAS ----------------
    public function agregarVehiculo(Vehiculo $vehiculo): bool
    {
        $sql = 'INSERT INTO vehiculos
            (ID_Vehiculo, Numero_Serie, ID_Modelo, Fecha_Fabricacion, Precio, Kilometraje,
             Fecha_Entrada, Tipo, Estado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)';

        $stmt = $this->conexion->prepare($sql);
        $res = $stmt->execute([
            $vehiculo->getIdVehiculo(),
            $vehiculo->getNumeroSerie(),
            $vehiculo->getIdModelo(),
            $vehiculo->getFechaFabricacion()->format('Y-m-d'),
            $vehiculo->getPrecio(),
            $vehiculo->getKilometraje(),
            $vehiculo->getFechaEntrada()->format('Y-m-d'),
            $vehiculo->getTipo(),
            $vehiculo->getEstado(),
        ]);

        // ID_Vehiculo es CHAR(6): lo proporciona el objeto, no lastInsertId().

        return $res;
    }

    // ---------------- BAJAS ----------------
    public function eliminarVehiculo(string $idVehiculo): bool
    {
        // WHERE limita la baja al ID indicado. El ? se envia separado del SQL.
        $sql = 'DELETE FROM vehiculos WHERE ID_Vehiculo = ?';
        $stmt = $this->conexion->prepare($sql);
        // true indica ejecucion correcta; no garantiza por si solo que existiera una fila.
        return $stmt->execute([$idVehiculo]);
    }

    // ---------------- CAMBIOS ----------------
    public function actualizarVehiculo(Vehiculo $vehiculo): bool
    {
        if (trim($vehiculo->getIdVehiculo()) === '') {
            throw new InvalidArgumentException('El ID del vehículo no puede ser nulo para actualizar.');
        }

        $sql = 'UPDATE vehiculos SET
            Numero_Serie = ?,
            ID_Modelo = ?,
            Fecha_Fabricacion = ?,
            Precio = ?,
            Kilometraje = ?,
            Fecha_Entrada = ?,
            Tipo = ?,
            Estado = ?
            WHERE ID_Vehiculo = ?';

        $stmt = $this->conexion->prepare($sql);
        return $stmt->execute([
            $vehiculo->getNumeroSerie(),
            $vehiculo->getIdModelo(),
            $vehiculo->getFechaFabricacion()->format('Y-m-d'),
            $vehiculo->getPrecio(),
            $vehiculo->getKilometraje(),
            $vehiculo->getFechaEntrada()->format('Y-m-d'),
            $vehiculo->getTipo(),
            $vehiculo->getEstado(),
            $vehiculo->getIdVehiculo(),
        ]);

    }

    // ---------------- CONSULTAS ----------------
    public function contarVehiculosDisponibles(): int
    {
        $stmt = $this->conexion->query('SELECT total_vehiculos_disponibles()');
        return (int) $stmt->fetchColumn();
    }

    public function consultarVehiculos(): array
    {
        $sql = 'SELECT vehiculo.*, modelo.Nombre_Modelo
            FROM vehiculos AS vehiculo
            INNER JOIN modelos AS modelo ON modelo.ID_Modelo = vehiculo.ID_Modelo';
        $stmt = $this->conexion->query($sql);
        return $stmt->fetchAll(PDO::FETCH_ASSOC);
    }

    /** Sugiere el siguiente ID VH#### según el mayor ya registrado. */
    public function sugerirIdVehiculo(): ?string
    {
        $ids = $this->conexion->query(
            "SELECT ID_Vehiculo FROM vehiculos WHERE ID_Vehiculo REGEXP '^VH[0-9]{4}$'"
        )->fetchAll(PDO::FETCH_COLUMN);
        $ocupados = array_fill_keys(array_map('strtoupper', $ids), true);
        $mayor = 0;
        foreach ($ids as $id) {
            $mayor = max($mayor, (int) substr(strtoupper($id), 2));
        }

        // Mantener la secuencia creciente y, al llegar al límite, aprovechar un hueco.
        for ($numero = $mayor + 1; $numero <= 9999; $numero++) {
            $candidato = sprintf('VH%04d', $numero);
            if (!isset($ocupados[$candidato])) return $candidato;
        }
        for ($numero = 1; $numero <= $mayor; $numero++) {
            $candidato = sprintf('VH%04d', $numero);
            if (!isset($ocupados[$candidato])) return $candidato;
        }
        return null;
    }

    public function consultarVehiculoID(string $idVehiculo, bool $bloquear = false)
    {
        $sql = 'SELECT * FROM vehiculos WHERE ID_Vehiculo = ?';
        if ($bloquear) {
            $sql .= ' FOR UPDATE';
        }
        $stmt = $this->conexion->prepare($sql);
        $stmt->execute([$idVehiculo]);
        return $stmt->fetch(PDO::FETCH_ASSOC);
    }

    public function consultarVehiculosBusqueda(string $criterio, string $valor): array
    {
        $columnas = [
            'id_vehiculo' => 'ID_Vehiculo',
            'numero_serie' => 'Numero_Serie',
            'id_modelo' => 'ID_Modelo',
            'fecha_fabricacion' => 'Fecha_Fabricacion',
            'precio' => 'Precio',
            'kilometraje' => 'Kilometraje',
            'fecha_entrada' => 'Fecha_Entrada',
            'tipo' => 'Tipo',
            'estado' => 'Estado',
        ];

        if ($criterio === 'todos') {
            $listaColumnas = implode(', ', array_values($columnas));
            $sql = "SELECT * FROM vehiculos WHERE LOCATE(?, CONCAT_WS(' ', $listaColumnas)) > 0";
            $stmt = $this->conexion->prepare($sql);
            $stmt->execute([$valor]);
            return $stmt->fetchAll(PDO::FETCH_ASSOC);
        }

        if (!isset($columnas[$criterio])) {
            throw new InvalidArgumentException('Criterio de busqueda no valido.');
        }

        $columna = $columnas[$criterio];
        if (in_array($criterio, ['precio', 'kilometraje'], true) && str_contains($valor, ':')) {
            $limites = explode(':', $valor);
            if (count($limites) !== 2 || !is_numeric($limites[0]) || !is_numeric($limites[1])
                || (float) $limites[0] > (float) $limites[1]) {
                throw new InvalidArgumentException('Rango de busqueda no valido.');
            }

            $sql = "SELECT * FROM vehiculos WHERE $columna BETWEEN ? AND ?";
            $stmt = $this->conexion->prepare($sql);
            $stmt->execute([$limites[0], $limites[1]]);
            return $stmt->fetchAll(PDO::FETCH_ASSOC);
        }

        $condicion = in_array($criterio, ['tipo', 'estado'], true)
            ? "$columna = ?"
            : "LOCATE(?, $columna) > 0";
        $sql = "SELECT * FROM vehiculos WHERE $condicion";
        $stmt = $this->conexion->prepare($sql);
        $stmt->execute([$valor]);
        return $stmt->fetchAll(PDO::FETCH_ASSOC);
    }
    
}

