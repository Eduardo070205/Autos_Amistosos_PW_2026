<?php
declare(strict_types=1);

require_once __DIR__ . '/../repositories/modelo_dao.php';
require_once __DIR__ . '/../repositories/usuario_dao.php';
require_once __DIR__ . '/api_http.php';
header('Content-Type: application/json; charset=utf-8');
$modelo = null;

function responder(array $datos, int $codigo = 200): void
{
    http_response_code($codigo);
    echo json_encode($datos, JSON_UNESCAPED_UNICODE | JSON_INVALID_UTF8_SUBSTITUTE);
    exit;
}

const CAMPOS_MODELO = [
    'nombre_modelo' => 'Nombre_Modelo',
    'fabricante' => 'Fabricante',
    'anio' => 'Año_Modelo',
    'pais' => 'Pais_Fabricacion',
    'cilindros' => 'Numero_Cilindros',
    'puertas' => 'Numero_Puertas',
    'peso' => 'Peso_KG',
    'pasajeros' => 'Capacidad_Pasajeros',
    'color' => 'Color_Base',
];

function normalizarDatosModelo(array $entrada): array
{
    $datos = [];
    $camposTexto = ['nombre_modelo', 'fabricante', 'pais', 'color'];
    foreach ($entrada as $campo => $valor) {
        $esNumero = !in_array($campo, $camposTexto, true)
            && (is_int($valor) || ($campo === 'peso' && is_float($valor)));
        $datos[$campo] = is_string($valor) || $esNumero ? trim((string) $valor) : '';
    }
    return $datos;
}

$metodo = $_SERVER['REQUEST_METHOD'] ?? '';
if (in_array($metodo, ['POST', 'PUT', 'PATCH', 'DELETE'], true)) {
    header('Cache-Control: no-store');
    try {
        $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
        requerirActorApi($pdo, ['Administrador', 'Empleado']);
    } catch (ErrorApi $e) {
        responder(['error' => $e->getMessage()], $e->getCode());
    } catch (PDOException $e) {
        error_log('Error al verificar acceso a modelos: ' . $e->getCode());
        responder(['error' => 'No se pudo verificar el acceso a modelos.'], 500);
    }
}

$camposVacios = array_fill_keys(array_keys(CAMPOS_MODELO), '');
if ($metodo === 'POST') {
    require_once __DIR__ . '/../validaciones/validar_modelo.php';
    require_once __DIR__ . '/../services/modelo_servicio.php';

    $entrada = json_decode(file_get_contents('php://input'));
    if (!$entrada instanceof stdClass) {
        responder(['alta' => false, 'error' => 'Se esperaba un objeto JSON válido.'], 400);
    }

    $datos = normalizarDatosModelo(array_intersect_key((array) $entrada, $camposVacios) + $camposVacios);

    $errores = validarModelo($datos);
    if ($errores !== []) {
        responder(['alta' => false, 'error' => 'Hay campos inválidos.', 'errores' => $errores], 400);
    }

    try {
        $servicio = new ModeloServicio(new ModeloDAO($pdo));
        $modelo = $servicio->registrarModelo($datos);
    } catch (PDOException $e) {
        if ((int) ($e->errorInfo[1] ?? 0) === 1062) {
            responder(['alta' => false, 'error' => 'Ya existe un modelo con esos datos.'], 409);
        }
        error_log($e->getMessage());
        responder(['alta' => false, 'error' => 'No se pudo registrar el modelo.'], 500);
    }

    if ($modelo === null) {
        responder(['alta' => false, 'error' => 'No se pudo registrar el modelo.'], 500);
    }

    $idModelo = $modelo->getIdModelo();
    header('Location: modelos_api.php?id=' . $idModelo);
    responder(['alta' => true, 'id_modelo' => $idModelo], 201);
}

if (!in_array($metodo, ['GET', 'DELETE', 'PUT', 'PATCH'], true)) {
    header('Allow: GET, POST, DELETE, PUT, PATCH');
    responder(['mensaje' => 'Método no permitido.'], 405);
}
$id = isset($_GET['id']) ? filter_var($_GET['id'], FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]) : null;
if ($metodo === 'PUT' || $metodo === 'PATCH') {
    if ($id === null || $id === false) {
        responder(['cambio' => false, 'error' => 'Se requiere un ID entero positivo.'], 400);
    }

    require_once __DIR__ . '/../validaciones/validar_modelo.php';
    require_once __DIR__ . '/../services/modelo_servicio.php';
    $entrada = json_decode(file_get_contents('php://input'));
    if (!$entrada instanceof stdClass) {
        responder(['cambio' => false, 'error' => 'Se esperaba un objeto JSON válido.'], 400);
    }

    $entrada = (array) $entrada;
    if ($entrada === [] || array_diff_key($entrada, $camposVacios) !== []) {
        responder(['cambio' => false, 'error' => 'Envía al menos un campo editable y usa solo campos reconocidos.'], 400);
    }

    $datos = normalizarDatosModelo($entrada);
    $errores = validarModelo($datos + $camposVacios);
    if ($metodo === 'PATCH') {
        $errores = array_intersect_key($errores, $datos);
    }
    if ($errores !== []) {
        responder(['cambio' => false, 'error' => 'Hay campos inválidos.', 'errores' => $errores], 400);
    }

    try {
        $dao = new ModeloDAO($pdo);
        $servicio = new ModeloServicio($dao);
        $pdo->beginTransaction();
        $actual = $dao->consultarModeloID($id, true);
        if ($actual === false) {
            $pdo->rollBack();
            responder(['cambio' => false, 'error' => 'El modelo no existe.'], 404);
        }

        foreach (array_diff_key(CAMPOS_MODELO, $datos) as $campo => $columna) {
            $datos[$campo] = (string) $actual[$columna];
        }
        if (!$servicio->actualizarModelo($id, $datos)) {
            $pdo->rollBack();
            responder(['cambio' => false, 'error' => 'No se pudo actualizar el modelo.'], 500);
        }
        $pdo->commit();
    } catch (PDOException $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        if ((int) ($e->errorInfo[1] ?? 0) === 1062) {
            responder(['cambio' => false, 'error' => 'Ya existe un modelo con esos datos.'], 409);
        }
        error_log($e->getMessage());
        responder(['cambio' => false, 'error' => 'No se pudo actualizar el modelo.'], 500);
    }

    responder(['cambio' => true, 'id_modelo' => $id]);
}

if ($metodo === 'DELETE') {
    if ($id === null || $id === false) {
        responder(['baja' => false, 'error' => 'Se requiere un ID entero positivo.'], 400);
    }

    require_once __DIR__ . '/../services/modelo_servicio.php';
    try {
        $servicio = new ModeloServicio(new ModeloDAO($pdo));
        if (!$servicio->eliminarModelo($id)) {
            responder(['baja' => false, 'error' => 'El modelo no existe.'], 404);
        }
    } catch (PDOException $e) {
        if ((int) ($e->errorInfo[1] ?? 0) === 1451) {
            responder(['baja' => false, 'error' => 'El modelo está relacionado con otros registros.'], 409);
        }
        error_log($e->getMessage());
        responder(['baja' => false, 'error' => 'No se pudo eliminar el modelo.'], 500);
    }

    responder(['baja' => true, 'id_modelo' => $id]);
}

if ($id === false) responder(['mensaje' => 'ID inválido.'], 400);
try {
    $pdo = require __DIR__ . '/../config/database/conexion_bd.php';
    $dao = new ModeloDAO($pdo);
    $criterio = $_GET['criterio'] ?? null;
    $valor = $_GET['valor'] ?? null;
    $anio = $_GET['anio'] ?? null;
    $nombreModelo = $_GET['nombre_modelo'] ?? null;
    $filtros = array_filter([$criterio, $anio, $nombreModelo], static fn ($filtro): bool => $filtro !== null);

    if (count($filtros) > 1 || ($id !== null && $filtros !== [])) {
        responder(['mensaje' => 'Envía un solo criterio de búsqueda.'], 400);
    }

    if ($id !== null) {
        $datos = $dao->consultarModeloID($id);
    } elseif ($criterio !== null) {
        $permitidos = ['todos', 'id', 'nombre_modelo', 'anio', 'fabricante', 'cilindros', 'puertas', 'peso', 'pasajeros', 'color', 'pais'];
        if (!is_string($criterio) || !in_array($criterio, $permitidos, true) || !is_string($valor)) {
            responder(['mensaje' => 'Criterio o valor de búsqueda no válido.'], 400);
        }
        $valor = trim($valor);
        if ($valor === '' || strlen($valor) > 200) {
            responder(['mensaje' => 'El valor de búsqueda está vacío o es demasiado largo.'], 400);
        }
        $datos = $dao->consultarModelosBusqueda($criterio, $valor);
    } elseif ($anio !== null) {
        $anioValidado = filter_var($anio, FILTER_VALIDATE_INT, [
            'options' => ['min_range' => 1, 'max_range' => 32767],
        ]);
        if ($anioValidado === false) {
            responder(['mensaje' => 'El año debe ser un número entero válido.'], 400);
        }
        $datos = $dao->consultarModelosBusqueda('anio', (string) $anioValidado);
    } elseif ($nombreModelo !== null) {
        if (!is_string($nombreModelo) || trim($nombreModelo) === '' || strlen($nombreModelo) > 200) {
            responder(['mensaje' => 'Nombre de modelo no válido.'], 400);
        }
        $datos = $dao->consultarModelosBusqueda('nombre_modelo', trim($nombreModelo));
    } else {
        $datos = $dao->consultarModelos();
    }
    if ($datos === false) responder(['mensaje' => 'El modelo no existe.'], 404);
    responder(['datos' => $datos]);
} catch (InvalidArgumentException $e) {
    responder(['mensaje' => $e->getMessage()], 400);
} catch (PDOException $e) {
    error_log($e->getMessage());
    responder(['mensaje' => 'No se pudieron consultar los modelos.'], 500);
}
