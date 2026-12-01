<?php
declare(strict_types=1);

require_once __DIR__ . '/api_http.php';
require_once __DIR__ . '/../adapters/AdaptadorAutenticacionCookie.php';
require_once __DIR__ . '/../factories/FabricaServicios.php';
require_once __DIR__ . '/../repositories/venta_dao.php';
require_once __DIR__ . '/../repositories/usuario_dao.php';
require_once __DIR__ . '/../validaciones/validar_venta.php';

ejecutarApi(static function (string $metodo): array {
    $id = idApi($metodo, static fn (string $id): bool => filter_var($id, FILTER_VALIDATE_INT, [
        'options' => ['min_range' => 1, 'max_range' => 2147483647],
    ]) !== false);
    $id = $id === null ? null : (int) $id;
    $columnas = [
        'fecha_venta' => 'Fecha_Venta', 'precio_final' => 'Precio_Final',
        'forma_pago' => 'Forma_Pago', 'id_cliente' => 'ID_Cliente',
        'id_empleado' => 'ID_Empleado', 'id_vehiculo' => 'ID_Vehiculo',
    ];
    $datos = [];
    if (in_array($metodo, ['POST', 'PUT', 'PATCH'], true)) {
        $datos = datosApi(array_keys($columnas), [], ['precio_final']);
        if ($metodo !== 'PATCH') {
            validarDatosApi(validarVenta($datos));
        }
    }

    $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
    if ($metodo === 'GET') {
        $encabezados = function_exists('getallheaders') ? getallheaders() : [];
        $encabezados = is_array($encabezados) ? array_change_key_case($encabezados, CASE_LOWER) : [];
        $hayAutorizacion = isset($_SERVER['HTTP_AUTHORIZATION']) || isset($encabezados['authorization']);
        $autenticador = $hayAutorizacion
            ? new AutenticadorBearerApi()
            : new AdaptadorAutenticacionCookie();
        $autenticador->requerirActor($pdo, ['Administrador', 'Empleado']);
    } else {
        requerirActorApi($pdo, ['Administrador', 'Empleado']);
    }
    $dao = new VentaDAO($pdo);
    $servicio = FabricaServicios::crearVentaServicio($pdo);
    if ($metodo === 'GET') {
        $texto = $_GET['q'] ?? '';
        $desde = $_GET['desde'] ?? '';
        $hasta = $_GET['hasta'] ?? '';
        if (!is_string($texto) || !is_string($desde) || !is_string($hasta)) {
            throw new ErrorApi(400, 'Los filtros de búsqueda no son válidos.');
        }
        $texto = trim($texto);
        $desde = $desde === '' ? null : $desde;
        $hasta = $hasta === '' ? null : $hasta;
        if (strlen($texto) > 200) {
            throw new ErrorApi(400, 'El texto de búsqueda es demasiado largo.');
        }

        $fechaValida = static function (?string $fecha): bool {
            if ($fecha === null || preg_match('/\A\d{4}-\d{2}-\d{2}\z/', $fecha) !== 1) {
                return $fecha === null;
            }
            [$anio, $mes, $dia] = array_map('intval', explode('-', $fecha));
            return checkdate($mes, $dia, $anio);
        };
        if (!$fechaValida($desde) || !$fechaValida($hasta) || ($desde !== null && $hasta !== null && $desde > $hasta)) {
            throw new ErrorApi(400, 'El rango de fechas no es válido.');
        }
        if ($id !== null && ($texto !== '' || $desde !== null || $hasta !== null)) {
            throw new ErrorApi(400, 'Consulta una venta por ID o utiliza filtros, no ambos.');
        }

        $resultado = $id !== null
            ? $dao->consultarVentaID($id)
            : $dao->consultarVentasFiltro($texto, $desde, $hasta);
        if ($resultado === false) {
            throw new ErrorApi(404, 'La venta no existe.');
        }
        return [['datos' => $resultado]];
    }
    if ($metodo === 'POST') {
        $venta = $servicio->registrarVenta($datos);
        if ($venta === null) {
            throw new ErrorApi(500, 'No se pudo registrar la venta.');
        }
        return creadoApi('ventas_api.php', 'id_venta', $venta->getIdVenta());
    }
    if ($metodo === 'DELETE') {
        $actual = $dao->consultarVentaID($id);
        if ($actual === false) {
            throw new ErrorApi(404, 'La venta no existe.');
        }
        if ($actual['Estado_Venta'] !== 'Activa') {
            throw new ErrorApi(409, 'La venta ya está cancelada.');
        }
        if (!$servicio->cancelarVenta($id)) {
            throw new ErrorApi(500, 'No se pudo cancelar la venta.');
        }
        return [['baja' => true, 'id_venta' => $id]];
    }

    return enTransaccionApi($pdo, static function () use ($dao, $servicio, $id, $datos, $columnas): array {
        $actual = $dao->consultarVentaParaCambio($id);
        if ($actual === false) {
            throw new ErrorApi(404, 'La venta no existe.');
        }
        if ($actual['Estado_Venta'] !== 'Activa') {
            throw new ErrorApi(409, 'La venta ya está cancelada.');
        }
        $datos = completarDatosApi($datos, $actual, $columnas);
        validarDatosApi(validarVenta($datos));
        if ($datos['id_vehiculo'] !== $actual['ID_Vehiculo']) {
            throw new ErrorApi(409, 'El vehículo de una venta registrada se conserva.');
        }
        if (!$servicio->actualizarVenta($id, $datos)) {
            throw new ErrorApi(500, 'No se pudo actualizar la venta.');
        }
        return [['cambio' => true, 'id_venta' => $id]];
    });
});
