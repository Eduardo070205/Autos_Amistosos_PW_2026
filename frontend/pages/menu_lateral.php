<?php
$moduloActivo = $moduloActivo ?? null;
$inventarioActivo = in_array($moduloActivo, ['vehiculos', 'inventario'], true);
require_once __DIR__ . '/../../backend/repositories/vehiculo_dao.php';
require_once __DIR__ . '/../../backend/repositories/usuario_dao.php';
require_once __DIR__ . '/../../backend/services/jwt_servicio.php';

$idSesionMenu = null;
$nombreSesionMenu = '';
$puedeAdministrarUsuarios = false;
$vehiculosDisponibles = null;
$tokenMenu = $_COOKIE['autos_access_token'] ?? null;

try {
    $conexionMenu = $pdo ?? require __DIR__ . '/../../backend/config/database/conexion_bd.php';
    if (is_string($tokenMenu) && $tokenMenu !== '') {
        $idSesionMenu = obtenerIdDesdeJwt($tokenMenu);
        if ($idSesionMenu !== null) {
            $usuariosMenu = new UsuarioDAO($conexionMenu);
            $usuarioMenu = $usuariosMenu->consultarUsuarioID($idSesionMenu);
            $nombreSesionMenu = trim($usuarioMenu['Nombre_User'] ?? '');
            $puedeAdministrarUsuarios = $usuariosMenu->esAdministrador($idSesionMenu);
        }
    }

    $vehiculosDisponibles = (new VehiculoDAO($conexionMenu))->contarVehiculosDisponibles();
} catch (RuntimeException $e) {
    error_log('Error al cargar el menú lateral: ' . $e->getMessage());
}

$nombreSesionHtml = htmlspecialchars($nombreSesionMenu, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
$inicialesSesionHtml = '';
if ($nombreSesionMenu !== '') {
    $partesNombre = preg_split('/\s+/u', $nombreSesionMenu);
    $iniciales = mb_substr($partesNombre[0], 0, 1, 'UTF-8');
    if (count($partesNombre) > 1) {
        $iniciales .= mb_substr($partesNombre[count($partesNombre) - 1], 0, 1, 'UTF-8');
    }
    $inicialesSesionHtml = htmlspecialchars(mb_strtoupper($iniciales, 'UTF-8'), ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
?>
        <aside class="sidebar" id="sidebar">
            <a class="brand-top" href="../../index.html" aria-label="Autos Amistosos - Inicio">
                <img src="../images/logo.png" alt="Logotipo de Autos Amistosos">
                <span>ABCC<small>Autos Amistosos</small></span>
            </a>

            <nav class="nav-group nav flex-column" aria-label="General">
                <p class="nav-title">General</p>

                <a class="nav-link<?= $moduloActivo === 'panel' ? ' active' : '' ?>" href="../../panel"<?= $moduloActivo === 'panel' ? ' aria-current="page"' : '' ?>>
                    <i class="fa-solid fa-table-columns fa-fw" aria-hidden="true"></i>
                    Panel principal
                </a>
                <a class="nav-link<?= $moduloActivo === 'modelos' ? ' active' : '' ?>" href="../../panel/modelos"<?= $moduloActivo === 'modelos' ? ' aria-current="location"' : '' ?>>
                    <i class="fa-solid fa-layer-group fa-fw" aria-hidden="true"></i>
                    Modelos

                </a>
                <a class="nav-link<?= $inventarioActivo ? ' active' : '' ?>" href="../../panel/vehiculos"<?= $inventarioActivo ? ' aria-current="location"' : '' ?>>
                    <i class="fa-solid fa-car-side fa-fw" aria-hidden="true"></i>
                    Vehículos
                    <?php if ($vehiculosDisponibles !== null): ?>
                        <span class="badge" title="Vehículos disponibles"><?= $vehiculosDisponibles ?></span>
                    <?php endif; ?>
                </a>
                <a class="nav-link<?= $moduloActivo === 'ventas' ? ' active' : '' ?>" href="../../panel/ventas"<?= $moduloActivo === 'ventas' ? ' aria-current="location"' : '' ?>>
                    <i class="fa-solid fa-receipt fa-fw" aria-hidden="true"></i>
                    Ventas
                </a>
                <a class="nav-link" href="#">
                    <i class="fa-solid fa-users fa-fw" aria-hidden="true"></i>
                    Clientes
                </a>

                <a class="nav-link" href="#">
                    <i class="fa-solid fa-credit-card fa-fw" aria-hidden="true"></i>
                    Financiamiento
                </a>
            </nav>

            <nav class="nav-group nav flex-column" aria-label="Operación">
                <p class="nav-title">Operación</p>
                <a class="nav-link" href="#">
                    <i class="fa-solid fa-road fa-fw" aria-hidden="true"></i>
                    Pruebas de manejo
                    <span class="badge">27</span>
                </a>
                <a class="nav-link" href="#">
                    <i class="fa-solid fa-calendar-days fa-fw" aria-hidden="true"></i>
                    Citas
                </a>
                <a class="nav-link" href="#">
                    <i class="fa-solid fa-chart-column fa-fw" aria-hidden="true"></i>
                    Reportes
                </a>
                <a class="nav-link" href="#">
                    <i class="fa-solid fa-gear fa-fw" aria-hidden="true"></i>
                    Configuración
                </a>
                <?php if ($puedeAdministrarUsuarios): ?>
                    <a class="nav-link<?= $moduloActivo === 'usuarios' ? ' active' : '' ?>" href="registro_usuario.php"<?= $moduloActivo === 'usuarios' ? ' aria-current="location"' : '' ?>>
                        <i class="fa-solid fa-user-plus fa-fw" aria-hidden="true"></i>
                        Registrar usuario
                    </a>
                <?php endif; ?>
                <?php if (is_string($idSesionMenu)): ?>
                    <form method="post" action="../../backend/scripts/usuarios/usuarios_logout_procesar.php">
                        <button type="submit" class="nav-link w-100 text-start border-0">
                            <i class="fa-solid fa-right-from-bracket fa-fw" aria-hidden="true"></i>
                            Cerrar sesión
                        </button>
                    </form>
                <?php endif; ?>
            </nav>

            <?php if ($nombreSesionHtml !== ''): ?>
                <div class="side-user">
                    <span class="avatar" aria-hidden="true"><?= $inicialesSesionHtml ?></span>
                    <span class="who"><b><?= $nombreSesionHtml ?></b></span>
                </div>
            <?php endif; ?>
        </aside>
