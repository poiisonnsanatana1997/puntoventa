-- ============================================================================
--  PuntoVenta - Migracion de la base de la tienda
--
--  QUE HACE:
--    1) usuario: renombra "contrasena" a "contraseña" (la app usa la ñ)
--    2) usuario: agrega "sec" (clave maestra) si falta
--    3) ventas:  agrega "folio" si falta, con sus indices
--
--  POR QUE:
--    La base de la tienda tiene el esquema viejo: la columna de la contraseña
--    se llama "contrasena" (sin ñ) y ventas no tiene columna "folio". Sin
--    esto el login falla con "Unknown column 'contraseña'" y la venta no se
--    puede guardar (el INSERT lleva folio).
--
--  COMO SE USA:
--      mysql -D puntoventa2 --default-character-set=utf8mb4 -u root -p < migracion_produccion.sql
--
--  IMPORTANTE:
--    - Guardar este archivo en UTF-8: la columna lleva ñ.
--    - Se ejecuta como root: el usuario de la app no tiene permisos DDL.
--    - Es idempotente: se puede correr las veces que sea.
--    - No borra datos ni modifica las ventas existentes.
-- ============================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1) usuario.contraseña
--
--    La app consulta la columna con "ñ". En el esquema viejo se llama
--    "contrasena" (sin ñ): el CHANGE COLUMN la renombra y conserva los datos.
--    Si no existe ninguna de las dos, se agrega vacia.
-- ---------------------------------------------------------------------------
SET @hay_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contraseña');

SET @hay_sin_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contrasena');

SET @sql = IF(@hay_ena = 0 AND @hay_sin_ena = 1,
  'ALTER TABLE `usuario` CHANGE COLUMN `contrasena` `contraseña` varchar(50) NOT NULL',
  IF(@hay_ena = 0,
     'ALTER TABLE `usuario` ADD COLUMN `contraseña` varchar(50) NOT NULL DEFAULT ''''',
     'SELECT 1'));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2) usuario.sec (clave maestra de los administradores)
--
--    La usa el modulo Perfiles: sin ella no se puede agregar, modificar ni
--    eliminar usuarios. La columna vieja es int, asi que 0 = sin clave.
-- ---------------------------------------------------------------------------
SET @hay_sec = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'sec');

SET @sql = IF(@hay_sec = 0,
  'ALTER TABLE `usuario` ADD COLUMN `sec` int NOT NULL DEFAULT 0',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 3) ventas.folio
--
--    Sin esta columna no se puede guardar una venta (el INSERT la lleva).
--    Las ventas viejas quedan con folio vacio: se pueden dejar asi o
--    rellenarlas con la linea de backfill que esta al final del script.
-- ---------------------------------------------------------------------------
SET @hay_folio = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'ventas'
     AND COLUMN_NAME = 'folio');

SET @sql = IF(@hay_folio = 0,
  'ALTER TABLE `ventas` ADD COLUMN `folio` varchar(30) NOT NULL DEFAULT ''''',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3.1) Indice del folio (lo usa la busqueda de tickets para reimprimir)
SET @hay_idx_folio = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'idx_ventas_folio');

SET @sql = IF(@hay_idx_folio = 0,
  'CREATE INDEX `idx_ventas_folio` ON `ventas` (`folio`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3.2) Indice del turno (lo usa el arqueo de caja y los reportes)
SET @hay_idx_turno = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'idx_ventas_usuario_fecha');

SET @sql = IF(@hay_idx_turno = 0,
  'CREATE INDEX `idx_ventas_usuario_fecha` ON `ventas` (`id_usuario`, `fecha`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- Comprobaciones
-- ---------------------------------------------------------------------------
--  DESCRIBE usuario;    -- la columna debe decir "contraseña", con ñ
--  DESCRIBE ventas;     -- debe aparecer la columna "folio"
--  SELECT COUNT(*) FROM ventas WHERE folio = '';
--
-- ---------------------------------------------------------------------------
-- Relleno opcional de las ventas viejas (descomentar SOLO si se quiere):
--
--  UPDATE `ventas`
--     SET `folio` = CONCAT('V-LEG-', LEFT(`fecha`, 10), '-', LPAD(`id_usuario`, 3, '0'))
--   WHERE `folio` = '';
--
-- ============================================================================
