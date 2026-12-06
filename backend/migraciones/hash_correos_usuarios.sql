-- Migración puntual: reemplaza los correos actuales por su SHA-1 normalizado.
-- Es idempotente: los valores que ya tengan formato SHA-1 de 40 caracteres se omiten.
UPDATE users
SET Correo = SHA1(LOWER(TRIM(Correo)))
WHERE CHAR_LENGTH(Correo) <> 40
   OR Correo NOT REGEXP '^[0-9A-Fa-f]{40}$';
