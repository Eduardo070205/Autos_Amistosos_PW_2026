<?php
declare(strict_types=1);

interface AutenticadorApi
{
    public function requerirActor(PDO $pdo, array $roles): string;
}
