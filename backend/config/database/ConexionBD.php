<?php
declare(strict_types=1);

/** Mantiene una unica conexion PDO durante la peticion PHP actual. */
final class ConexionBD
{
    private static ?self $instancia = null;
    private PDO $pdo;

    private function __construct()
    {
        
        //$host = getenv('DB_HOST') ?: 'localhost';
        //$puerto = getenv('DB_PORT') ?: '3306';
        //$baseDatos = getenv('DB_NAME') ?: 'autos_amistosos';
        //$usuario = getenv('DB_USER') ?: 'eduardo';
        //$contrasena = getenv('DB_PASSWORD') ?: 'Eduardo10';

        $host = getenv('DB_HOST') ?: 'b2aetjdgz6zez1ngnh7n-mysql.services.clever-cloud.com';
        $puerto = getenv('DB_PORT') ?: '3306';
        $baseDatos = getenv('DB_NAME') ?: 'b2aetjdgz6zez1ngnh7n';
        $usuario = getenv('DB_USER') ?: 'uw1w3gtc6rm4wh78';
        $contrasena = getenv('DB_PASSWORD') ?: 'ttyxRyvHHvcrUpGDP009';

        $this->pdo = new PDO(
            "mysql:host={$host};port={$puerto};dbname={$baseDatos};charset=utf8mb4",
            $usuario,
            $contrasena,
            [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
            ]
        );
    }

    public static function obtenerInstancia(): self
    {
        return self::$instancia ??= new self();
    }

    public function obtenerPDO(): PDO
    {
        return $this->pdo;
    }

    private function __clone() {}

    public function __wakeup(): void
    {
        throw new LogicException('La conexion no se puede reconstruir desde datos serializados.');
    }
}
