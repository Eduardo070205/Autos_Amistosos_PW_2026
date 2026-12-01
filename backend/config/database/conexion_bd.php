<?php
declare(strict_types=1);

require_once __DIR__ . '/ConexionBD.php';

return ConexionBD::obtenerInstancia()->obtenerPDO();
