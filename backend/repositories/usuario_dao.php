<?php
declare(strict_types=1);

require_once __DIR__ . '/../contracts/usuario_lectura.php';
require_once __DIR__ . '/../contracts/usuario_escritura.php';

class UsuarioDAO implements UsuarioLectura, UsuarioEscritura
{
    private PDO $conexion;

    public function __construct(PDO $conexion)
    {
        $this->conexion = $conexion;
    }

    public function agregarUsuario(Usuario $usuario): bool
    {
        $sql = 'INSERT INTO users (ID_User, Nombre_User, Correo, `Password`, ID_Rol)
            VALUES (:id, :nombre, :correo, :password, :rol)';
        $stmt = $this->conexion->prepare($sql);

        return $stmt->execute($this->parametrosUsuario($usuario));
    }

    public function actualizarUsuario(Usuario $usuario): bool
    {
        $parametros = $this->parametrosUsuario($usuario);
        $sql = 'UPDATE users SET Nombre_User = :nombre, Correo = :correo, ID_Rol = :rol';
        if ($parametros['password'] === null) {
            unset($parametros['password']);
        } else {
            $sql .= ', `Password` = :password';
        }
        $sql .= ' WHERE ID_User = :id';
        $stmt = $this->conexion->prepare($sql);

        return $stmt->execute($parametros);
    }

    private function parametrosUsuario(Usuario $usuario): array
    {
        return [
            'id' => $usuario->getIdUsuario(),
            'nombre' => $usuario->getNombreUsuario(),
            'correo' => $usuario->getCorreo(),
            'password' => $usuario->getPassword(),
            'rol' => $usuario->getIdRol(),
        ];
    }

    public function eliminarUsuario(string $idUsuario): bool
    {
        $stmt = $this->conexion->prepare('DELETE FROM users WHERE ID_User = ?');

        $stmt->execute([$idUsuario]);
        return $stmt->rowCount() === 1;
    }

    public function esAdministrador(?string $idUsuario): bool
    {
        if ($idUsuario === null) {
            return false;
        }

        $stmt = $this->conexion->prepare(
            'SELECT 1 FROM users u JOIN roles r ON r.ID_Rol = u.ID_Rol WHERE u.ID_User = ? AND r.Rol = ?'
        );
        $stmt->execute([$idUsuario, 'Administrador']);
        return $stmt->fetchColumn() !== false;
    }

    public function consultarRolUsuario(string $idUsuario): string|false
    {
        $stmt = $this->conexion->prepare(
            'SELECT r.Rol FROM users u JOIN roles r ON r.ID_Rol = u.ID_Rol WHERE u.ID_User = ?'
        );
        $stmt->execute([$idUsuario]);
        return $stmt->fetchColumn();
    }

    public function contarClientes(): int
    {
        $stmt = $this->conexion->prepare(
            'SELECT COUNT(*) FROM users u
             INNER JOIN roles r ON r.ID_Rol = u.ID_Rol
             WHERE r.Rol = ?'
        );
        $stmt->execute(['Cliente']);

        return (int) $stmt->fetchColumn();
    }

    public function consultarIdRol(string $rol): int|false
    {
        $stmt = $this->conexion->prepare('SELECT ID_Rol FROM roles WHERE Rol = ?');
        $stmt->execute([$rol]);
        $id = $stmt->fetchColumn();
        return $id === false ? false : (int) $id;
    }

    public function consultarUsuariosConRol(): array
    {
        return $this->conexion->query(
            'SELECT u.ID_User, u.Nombre_User, r.Rol FROM users u
             LEFT JOIN roles r ON r.ID_Rol = u.ID_Rol ORDER BY u.ID_User'
        )->fetchAll(PDO::FETCH_ASSOC);
    }

    public function consultarUsuarios(): array
    {
        $sql = 'SELECT ID_User, Nombre_User, Correo, ID_Rol FROM users ORDER BY ID_User DESC';

        return $this->conexion->query($sql)->fetchAll(PDO::FETCH_ASSOC);
    }

    public function consultarUsuarioID(string $idUsuario, bool $bloquear = false)
    {
        $sql = 'SELECT ID_User, Nombre_User, Correo, ID_Rol FROM users WHERE ID_User = ?';
        if ($bloquear) {
            $sql .= ' FOR UPDATE';
        }
        $stmt = $this->conexion->prepare($sql);
        $stmt->execute([$idUsuario]);

        return $stmt->fetch(PDO::FETCH_ASSOC);
    }

    /** Incluye el valor de Password para la futura verificación de credenciales. */
    public function consultarUsuarioCorreo(string $correo)
    {
        $correoNormalizado = strtolower(trim($correo));
        $sql = 'SELECT ID_User, Nombre_User, Correo, `Password`, ID_Rol FROM users
            WHERE Correo = ? OR LOWER(TRIM(Correo)) = ?';
        $stmt = $this->conexion->prepare($sql);
        // El segundo criterio permite autenticar cuentas antiguas durante la migración.
        $stmt->execute([sha1($correoNormalizado), $correoNormalizado]);

        return $stmt->fetch(PDO::FETCH_ASSOC);
    }

    public function consultarUsuariosBusqueda(string $criterio, string $valor): array
    {
        $condiciones = [
            'id' => 'ID_User = ?',
            'nombre_usuario' => 'LOCATE(?, Nombre_User) > 0',
            'correo' => 'Correo = ? OR LOWER(TRIM(Correo)) = ?',
            'id_rol' => 'ID_Rol = ?',
        ];

        if (!isset($condiciones[$criterio])) {
            throw new InvalidArgumentException('Criterio de búsqueda no permitido.');
        }

        $condicion = $condiciones[$criterio];
        $sql = "SELECT ID_User, Nombre_User, Correo, ID_Rol
            FROM users WHERE $condicion ORDER BY ID_User DESC";
        $stmt = $this->conexion->prepare($sql);
        $parametros = $criterio === 'correo'
            ? [sha1(strtolower(trim($valor))), strtolower(trim($valor))]
            : [$valor];
        $stmt->execute($parametros);

        return $stmt->fetchAll(PDO::FETCH_ASSOC);
    }
}
