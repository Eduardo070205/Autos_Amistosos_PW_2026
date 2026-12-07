<?php

require_once __DIR__ . '/../../backend/services/jwt_servicio.php';
require_once __DIR__ . '/url_base.php';

$token = $_COOKIE['autos_access_token'] ?? null;
try {
    $idUsuario = is_string($token) ? obtenerIdDesdeJwt($token) : null;
} catch (RuntimeException $e) {
    error_log($e->getMessage());
    http_response_code(500);
    exit('No se pudo verificar la sesión.');
}

if ($idUsuario === null) {
    header('Location: ' . obtenerBaseAplicacion() . 'login', true, 303);
    exit;
}

session_start();

require_once __DIR__ . '/../../backend/facades/FachadaPanel.php';

try {
    $pdo = require __DIR__ . '/../../backend/config/database/conexion_bd.php';
    $rol = (new FachadaPanel($pdo))->obtenerRolPanel($idUsuario);
} catch (PDOException $e) {
    error_log('Error al verificar acceso al panel: ' . $e->getCode());
    http_response_code(500);
    exit('No se pudo verificar el acceso al panel.');
}

if (!in_array($rol, ['Administrador', 'Empleado'], true)) {
    http_response_code(403);
    exit('No tienes permiso para acceder al panel.');
}
?>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <?php require_once __DIR__ . '/url_base.php'; ?><base href="<?= htmlspecialchars(obtenerBaseFrontend(), ENT_QUOTES, 'UTF-8') ?>">
    <title>Panel principal — ABCC · Autos Amistosos</title>
    <meta name="description" content="Panel principal de ABCC: resumen de inventario, ventas, clientes y pruebas de manejo de Autos Amistosos.">
    <link rel="icon" type="image/png" href="../images/logo.png">
    <link rel="stylesheet" href="../css/bootstrap-base.css">
    <link rel="stylesheet" href="../vendor/fontawesome/css/fontawesome.min.css">
    <link rel="stylesheet" href="../vendor/fontawesome/css/solid.min.css">
    <link rel="stylesheet" href="../css/panel.css">
    <script src="../vendor/bootstrap/bootstrap.bundle.min.js" defer></script>
</head>
<body>

    <div class="app">

        <!-- ===================== BARRA LATERAL ===================== -->
        <?php $moduloActivo = 'panel'; require __DIR__ . '/menu_lateral.php'; ?>

        <!-- ===================== ZONA PRINCIPAL ===================== -->
        <div class="main">

            <!-- Barra superior -->
            <header class="topbar">
                <button class="menu-btn" aria-label="Abrir menú">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18M3 12h18M3 18h18"/></svg>
                </button>

                <div class="page-id">
                    <small>ABCC</small>
                    <b>Panel principal</b>
                </div>


                <?php if ($inicialesSesionHtml !== ''): ?>
                    <span class="avatar" aria-hidden="true"><?= $inicialesSesionHtml ?></span>
                <?php endif; ?>
            </header>

            <!-- Contenido -->
            <main class="content">

                <div class="page-head">
                    <div>
                        <h1><span id="saludo-panel">Hola</span><?= $nombreSesionHtml === '' ? '' : ', ' . $nombreSesionHtml ?></h1>
                        
                    </div>
                    <div style="display:flex; gap:10px; flex-wrap:wrap;">

                        <a class="btn btn-primary" href="formulario_venta.php">
                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"/></svg>
                            Registrar venta
                        </a>
                    </div>
                </div>

                <!-- KPIs -->
                <section class="stats d-grid" aria-label="Indicadores del mes">
                    <article class="stat-card">
                        <span class="ic">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12h3l2-5h8l2 5h3M5 12v5h14v-5M7 17v2M17 17v2"/><circle cx="8" cy="14" r="1.2"/><circle cx="16" cy="14" r="1.2"/></svg>
                        </span>
                        <p class="label">Autos disponibles</p>
                        <p class="value" id="vehiculos-disponibles" aria-live="polite">—</p>
                    </article>

                    <article class="stat-card">
                        <span class="ic">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 3h16v18l-3-2-2 2-2-2-2 2-2-2-3 2z"/><path d="M8 8h8M8 12h8"/></svg>
                        </span>
                        <p class="label">Ventas del mes</p>
                        <p class="value" id="ventas-del-mes" aria-live="polite">—</p>

                    </article>

                    <article class="stat-card">
                        <span class="ic">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21a8 8 0 0 0-16 0"/><circle cx="12" cy="7" r="4"/></svg>
                        </span>
                        <p class="label">Clientes activos</p>
                        <p class="value" id="clientes-activos" aria-live="polite">—</p>
                        <p class="delta">Total de usuarios con rol Cliente</p>
                    </article>

                    <article class="stat-card">
                        <span class="ic">
                            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3"/><path d="M12 3v6M4.8 18 9 13.8M19.2 18 15 13.8"/></svg>
                        </span>
                        <p class="label">Pruebas de manejo</p>
                        <p class="value">27</p>
                        <p class="delta down">▼ 4 <span>vs. semana previa</span></p>
                    </article>
                </section>

                <!-- Gráfico + próximas pruebas -->
                <section class="grid cols-3-2">
                    <div class="card">
                        <div class="card-head">
                            <h2>Ventas por mes (unidades)</h2>
                            <a class="link" href="#">Ver reporte</a>
                        </div>
                        <div class="card-body">
                            <figure>
                                <figcaption class="sr-only" id="ventas-grafica-descripcion">Unidades vendidas por mes durante los últimos seis meses.</figcaption>
                                <div class="chart" id="ventas-grafica" role="img" aria-labelledby="ventas-grafica-descripcion">
                                    <div class="gridline" style="top:26px;"><span id="ventas-eje-max">0</span></div>
                                    <div class="gridline" style="top:123px;"><span id="ventas-eje-medio">0</span></div>
                                    <div class="gridline" style="bottom:0;"><span>0</span></div>
                                </div>
                                <div class="chart-x" id="ventas-grafica-meses" aria-hidden="true"></div>
                            </figure>
                            <p class="chart-foot" id="ventas-grafica-resumen" aria-live="polite">Cargando unidades vendidas…</p>

                            <table class="sr-only table align-middle">
                                <caption>Ventas por mes (unidades)</caption>
                                <thead><tr><th>Mes</th><th>Unidades</th></tr></thead>
                                <tbody id="ventas-grafica-tabla"></tbody>
                            </table>
                        </div>
                    </div>

                    <div class="card">
                        <div class="card-head">
                            <h2>Próximas pruebas de manejo</h2>
                            <a class="link" href="#">Agenda</a>
                        </div>
                        <div class="card-body">
                            <ul class="timeline">
                                <li>
                                    <span class="when"><b>04</b><span>Sep</span></span>
                                    <span class="info">
                                        <b>Toyota Corolla 2026</b>
                                        <span>María González · 10:30 h<?= $nombreSesionHtml === '' ? '' : ' · Asesor: ' . $nombreSesionHtml ?></span>
                                    </span>
                                </li>
                                <li>
                                    <span class="when"><b>04</b><span>Sep</span></span>
                                    <span class="info">
                                        <b>Mazda CX-5</b>
                                        <span>Jorge Ramírez · 13:00 h · Asesor: Diana P.</span>
                                    </span>
                                </li>
                                <li>
                                    <span class="when"><b>05</b><span>Sep</span></span>
                                    <span class="info">
                                        <b>Nissan Versa</b>
                                        <span>Laura Méndez · 09:00 h<?= $nombreSesionHtml === '' ? '' : ' · Asesor: ' . $nombreSesionHtml ?></span>
                                    </span>
                                </li>
                                <li>
                                    <span class="when"><b>05</b><span>Sep</span></span>
                                    <span class="info">
                                        <b>Kia Sportage</b>
                                        <span>Andrés Salas · 16:30 h · Asesor: Diana P.</span>
                                    </span>
                                </li>
                            </ul>
                        </div>
                    </div>
                </section>

                <!-- Ventas recientes + paneles secundarios -->
                <section class="grid cols-3-2">
                    <div class="card">
                        <div class="card-head">
                            <h2>Ventas recientes</h2>
                            <a class="link" href="../../panel/ventas">Ver todas</a>
                        </div>
                        <div class="card-body">
                            <div class="table-wrap">
                                <table class="data table align-middle">
                                    <thead>
                                        <tr>
                                            <th>Folio</th>
                                            <th>Cliente</th>
                                            <th>Vehículo</th>
                                            <th>Fecha</th>
                                            <th>Monto</th>
                                            <th>Estado</th>
                                        </tr>
                                    </thead>
                                    <tbody id="filas-ventas-recientes">
                                        <tr><td colspan="6">Cargando ventas recientes…</td></tr>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>

                    <div style="display:grid; gap:22px; align-content:start;">
                        <div class="card">
                            <div class="card-head">
                                <h2>Inventario por categoría</h2>
                            </div>
                            <div class="card-body">
                                <div class="bars-list">
                                    <div class="metric-row">
                                        <b>Sedán</b><span class="num">52</span>
                                        <div class="track"><div class="fill" style="width:78%;"></div></div>
                                    </div>
                                    <div class="metric-row">
                                        <b>SUV</b><span class="num">41</span>
                                        <div class="track"><div class="fill" style="width:62%;"></div></div>
                                    </div>
                                    <div class="metric-row">
                                        <b>Pickup</b><span class="num">28</span>
                                        <div class="track"><div class="fill" style="width:42%;"></div></div>
                                    </div>
                                    <div class="metric-row">
                                        <b>Hatchback</b><span class="num">19</span>
                                        <div class="track"><div class="fill" style="width:28%;"></div></div>
                                    </div>
                                    <div class="metric-row">
                                        <b>Seminuevos</b><span class="num">8</span>
                                        <div class="track"><div class="fill" style="width:12%;"></div></div>
                                    </div>
                                </div>
                            </div>
                        </div>

                        <div class="card">
                            <div class="card-head">
                                <h2>Actividad reciente</h2>
                            </div>
                            <div class="card-body">
                                <ul class="feed">
                                    <li>
                                        <span class="fic">
                                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 3h16v18l-3-2-2 2-2-2-2 2-2-2-3 2z"/><path d="M8 8h8M8 12h8"/></svg>
                                        </span>
                                        <span class="ftxt"><b>Venta registrada</b> — folio AA-1042 (Toyota Corolla).<time>Hace 20 minutos</time></span>
                                    </li>
                                    <li>
                                        <span class="fic">
                                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21a8 8 0 0 0-16 0"/><circle cx="12" cy="7" r="4"/></svg>
                                        </span>
                                        <span class="ftxt"><b>Nuevo cliente</b> — Laura Méndez completó su registro.<time>Hace 1 hora</time></span>
                                    </li>
                                    <li>
                                        <span class="fic">
                                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3"/></svg>
                                        </span>
                                        <span class="ftxt"><b>Prueba de manejo</b> confirmada — Kia Sportage, 05 Sep.<time>Hace 2 horas</time></span>
                                    </li>
                                    <li>
                                        <span class="fic">
                                            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12h3l2-5h8l2 5h3M5 12v5h14v-5"/></svg>
                                        </span>
                                        <span class="ftxt"><b>Inventario</b> — 3 unidades Mazda CX-5 recibidas.<time>Hace 5 horas</time></span>
                                    </li>
                                </ul>
                            </div>
                        </div>
                    </div>
                </section>

            </main>
        </div>
    </div>

    <script>
        async function cargarIndicadoresPanel() {
            const vehiculos = document.getElementById('vehiculos-disponibles');
            const ventas = document.getElementById('ventas-del-mes');
            const clientes = document.getElementById('clientes-activos');
            const grafica = document.getElementById('ventas-grafica');
            const mesesGrafica = document.getElementById('ventas-grafica-meses');
            const tablaGrafica = document.getElementById('ventas-grafica-tabla');
            const resumenGrafica = document.getElementById('ventas-grafica-resumen');
            const filasVentasRecientes = document.getElementById('filas-ventas-recientes');
            try {
                const respuesta = await fetch('../../backend/controllers/panel_api.php', {
                    credentials: 'same-origin',
                    headers: { 'Accept': 'application/json' },
                });
                const resultado = await respuesta.json();
                if (!respuesta.ok || !resultado.ok) throw new Error('Error al cargar indicadores');
                vehiculos.textContent = resultado.datos.vehiculosDisponibles;
                ventas.textContent = resultado.datos.ventasDelMes;
                clientes.textContent = resultado.datos.clientesActivos;
                dibujarGraficaVentas(resultado.datos.ventasUltimosSeisMeses, grafica, mesesGrafica, tablaGrafica, resumenGrafica);
                dibujarVentasRecientes(resultado.datos.ventasRecientes, filasVentasRecientes);
            } catch (error) {
                vehiculos.textContent = '—';
                ventas.textContent = '—';
                clientes.textContent = '—';
                resumenGrafica.textContent = 'No se pudieron cargar las ventas del periodo.';
                filasVentasRecientes.replaceChildren();
                const filaError = filasVentasRecientes.insertRow();
                const celdaError = filaError.insertCell();
                celdaError.colSpan = 6;
                celdaError.textContent = 'No se pudieron cargar las ventas recientes.';
            }
        }

        function dibujarVentasRecientes(ventas, cuerpoTabla) {
            if (!Array.isArray(ventas)) {
                throw new Error('La respuesta de ventas recientes no es válida');
            }

            cuerpoTabla.replaceChildren();
            if (ventas.length === 0) {
                const filaVacia = cuerpoTabla.insertRow();
                const celdaVacia = filaVacia.insertCell();
                celdaVacia.colSpan = 6;
                celdaVacia.textContent = 'Aún no hay ventas registradas.';
                return;
            }

            const formatoDinero = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' });
            const formatoFecha = new Intl.DateTimeFormat('es-MX', { day: '2-digit', month: 'short', year: 'numeric' });
            ventas.forEach((venta) => {
                const fila = cuerpoTabla.insertRow();
                fila.insertCell().textContent = venta.ID_Venta;

                const celdaCliente = fila.insertCell();
                const cliente = document.createElement('span');
                cliente.className = 'client';
                const avatar = document.createElement('span');
                avatar.className = 'av';
                avatar.textContent = String(venta.Cliente ?? '').trim().split(/\s+/).slice(0, 2)
                    .map((parte) => Array.from(parte)[0] ?? '').join('').toLocaleUpperCase('es-MX');
                cliente.append(avatar, document.createTextNode(venta.Cliente ?? 'Sin nombre'));
                celdaCliente.append(cliente);

                const celdaVehiculo = fila.insertCell();
                celdaVehiculo.append(document.createTextNode(venta.Nombre_Modelo ?? ''));
                const vin = document.createElement('small');
                vin.className = 'd-block';
                vin.textContent = venta.Numero_Serie ?? '';
                celdaVehiculo.append(vin);

                const fechaPartes = String(venta.Fecha_Venta ?? '').slice(0, 10).split('-').map(Number);
                const fecha = fechaPartes.length === 3 && fechaPartes.every(Number.isFinite)
                    ? new Date(fechaPartes[0], fechaPartes[1] - 1, fechaPartes[2], 12)
                    : null;
                fila.insertCell().textContent = fecha ? formatoFecha.format(fecha) : '—';

                const celdaMonto = fila.insertCell();
                celdaMonto.className = 'money';
                celdaMonto.textContent = formatoDinero.format(Number(venta.Precio_Final) || 0);

                const estado = String(venta.Estado_Venta ?? 'Desconocido');
                const etiquetaEstado = document.createElement('span');
                etiquetaEstado.className = `tag ${estado === 'Activa' ? 'ok' : 'late'}`;
                etiquetaEstado.textContent = estado;
                fila.insertCell().append(etiquetaEstado);
            });
        }

        function dibujarGraficaVentas(datos, grafica, contenedorMeses, cuerpoTabla, resumen) {
            if (!Array.isArray(datos) || datos.length === 0) {
                throw new Error('No hay datos de ventas para mostrar');
            }

            grafica.querySelectorAll('.chart-column').forEach((columna) => columna.remove());
            contenedorMeses.replaceChildren();
            cuerpoTabla.replaceChildren();

            const unidadesMaximas = Math.max(...datos.map((dato) => Number(dato.unidades) || 0));
            const escala = Math.max(1, Math.ceil(unidadesMaximas / 5) * 5);
            document.getElementById('ventas-eje-max').textContent = escala;
            document.getElementById('ventas-eje-medio').textContent = Math.round(escala / 2);

            let total = 0;
            let mejorMes = null;
            datos.forEach((dato) => {
                const unidades = Number(dato.unidades) || 0;
                const [anio, numeroMes] = dato.mes.split('-').map(Number);
                const fecha = new Date(anio, numeroMes - 1, 15);
                const nombreMes = new Intl.DateTimeFormat('es-MX', { month: 'short' }).format(fecha);
                const etiquetaMes = nombreMes.charAt(0).toLocaleUpperCase('es-MX') + nombreMes.slice(1);
                const columna = document.createElement('div');
                columna.className = 'chart-column';
                columna.title = `${etiquetaMes} ${anio}: ${unidades} unidades`;

                const valor = document.createElement('span');
                valor.className = 'v';
                valor.textContent = unidades;
                const track = document.createElement('span');
                track.className = 'track';
                const barra = document.createElement('span');
                barra.className = 'bar';
                barra.style.height = `${unidades / escala * 100}%`;
                track.append(barra);
                columna.append(valor, track);
                grafica.append(columna);

                const etiqueta = document.createElement('span');
                etiqueta.textContent = etiquetaMes;
                contenedorMeses.append(etiqueta);

                const fila = cuerpoTabla.insertRow();
                fila.insertCell().textContent = `${etiquetaMes} ${anio}`;
                fila.insertCell().textContent = unidades;

                total += unidades;
                if (unidades > 0 && (mejorMes === null || unidades > mejorMes.unidades)) {
                    mejorMes = { etiqueta: `${etiquetaMes} ${anio}`, unidades };
                }
            });

            const promedio = (total / datos.length).toFixed(1);
            resumen.textContent = mejorMes === null
                ? `Promedio del periodo: ${promedio} unidades por mes. Sin ventas registradas.`
                : `Promedio del periodo: ${promedio} unidades por mes · Mejor mes: ${mejorMes.etiqueta} (${mejorMes.unidades}).`;
            document.getElementById('ventas-grafica-descripcion').textContent =
                `Unidades vendidas por mes durante los últimos seis meses: ${datos.map((dato) => `${dato.mes}: ${dato.unidades}`).join(', ')}.`;
        }

        cargarIndicadoresPanel();

        const saludoPanel = document.getElementById('saludo-panel');

        function actualizarSaludoPanel() {
            const hora = new Date().getHours();
            if (hora >= 5 && hora < 12) {
                saludoPanel.textContent = 'Buenos días';
            } else if (hora >= 12 && hora < 19) {
                saludoPanel.textContent = 'Buenas tardes';
            } else {
                saludoPanel.textContent = 'Buenas noches';
            }
        }

        actualizarSaludoPanel();
        setInterval(actualizarSaludoPanel, 60000);
    </script>
</body>
</html>
