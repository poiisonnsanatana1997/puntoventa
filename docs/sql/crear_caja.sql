-- ============================================================================
--  PuntoVenta - Arqueo de caja (corte de caja chica)
--
--  Registro del conteo de efectivo por tipo (billetes y monedas), el total
--  con tarjeta de credito, el retiro de efectivo y el resultado de cuadrar
--  contra las ventas del turno.
--
--  El turno es el dia natural en que se hace el arqueo, del usuario que
--  tiene la sesion iniciada: desde las 00:00:00 de ese dia hasta el momento
--  del conteo.
--
--  El conteo es por TOTALES (no por denominacion): total de billetes y
--  total de monedas. El efectivo contado es la suma de los dos.
--
--  NO se agrega medio de pago a la tabla ventas: el cuadre se hace contra
--  el total vendido del turno.
--
--  REGLA DE NEGOCIO: un solo arqueo por dia y por usuario. Lo garantiza el
--  indice unico (id_usuario, dia): si se guarda dos veces el mismo dia, el
--  segundo guardado ACTUALIZA el registro en vez de crear otro.
--
--  IMPORTANTE: guardar en UTF-8 y ejecutar como root, eligiendo la base:
--      mysql -D puntoventa_folio --default-character-set=utf8mb4 -u root -p < crear_caja.sql
--
--  (en la tienda la base se llama 'puntoventa2')
--
--  Este script es idempotente: se puede correr las veces que sea.
-- ============================================================================

SET NAMES utf8mb4;

--  La base se elige al ejecutar, para que el mismo script sirva para la
--  base de desarrollo (puntoventa_folio) y para la de la tienda (puntoventa):
--
--      mysql -D puntoventa2 --default-character-set=utf8mb4 -u root -p < crear_caja.sql
--
--  Si se ejecuta sin elegir base, MySQL avisa "No database selected" y no se
--  toca ninguna: es preferible a tocar la base equivocada.
--
--  El usuario de la app no tiene permisos DDL: hay que correrlo como root.

-- ---------------------------------------------------------------------------
-- 1) Tabla de arqueos
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cortes_caja` (
  `id_corte`       int           NOT NULL AUTO_INCREMENT,
  `id_usuario`     int           NOT NULL,
  `fecha`          datetime      NOT NULL,
  `dia`            date          NOT NULL,
  `desde`          datetime      NOT NULL,
  `hasta`          datetime      NOT NULL,
  `ventas_turno`   decimal(12,2) NOT NULL,
  `fondo_inicial`  decimal(12,2) NOT NULL DEFAULT 0,
  `retiro`         decimal(12,2) NOT NULL DEFAULT 0,
  `total_billetes` decimal(12,2) NOT NULL DEFAULT 0,
  `total_monedas`  decimal(12,2) NOT NULL DEFAULT 0,
  `total_efectivo` decimal(12,2) NOT NULL DEFAULT 0,
  `total_tarjeta`  decimal(12,2) NOT NULL DEFAULT 0,
  `total_contado`  decimal(12,2) NOT NULL,
  `diferencia`     decimal(12,2) NOT NULL,
  `observaciones`  varchar(255)  NOT NULL DEFAULT '',
  `activo`         tinyint(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_corte`),
  UNIQUE KEY `uk_cortes_caja_usuario_dia` (`id_usuario`, `dia`),
  KEY `idx_cortes_caja_usuario_fecha` (`id_usuario`, `fecha`),
  KEY `idx_cortes_caja_activo` (`activo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------------------------------------------------------------------------
-- 2) Migracion para bases donde la tabla ya existia sin la columna 'dia'
--    y sin el indice unico por (id_usuario, dia).
-- ---------------------------------------------------------------------------

-- 2.1) Agregar la columna 'dia' si no existe
SET @hay_dia = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'cortes_caja'
     AND COLUMN_NAME = 'dia');

SET @sql = IF(@hay_dia = 0,
  'ALTER TABLE `cortes_caja` ADD COLUMN `dia` date NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2.2) Backfill: el dia de cada arqueo sale de su fecha
UPDATE `cortes_caja` SET `dia` = DATE(`fecha`) WHERE `dia` IS NULL;

-- 2.3) Ya no puede quedar vacia
SET @sql = IF(@hay_dia = 0,
  'ALTER TABLE `cortes_caja` MODIFY COLUMN `dia` date NOT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2.4) Eliminar arqueos duplicados del mismo dia y usuario (deja el mas
--      reciente). Necesario antes de crear el indice unico.
DELETE `c`
  FROM `cortes_caja` `c`
  JOIN (
    SELECT `id_usuario`, `dia`, MAX(`id_corte`) AS `ultimo`
      FROM `cortes_caja`
     GROUP BY `id_usuario`, `dia`
  ) `u`
    ON `c`.`id_usuario` = `u`.`id_usuario`
   AND `c`.`dia` = `u`.`dia`
 WHERE `c`.`id_corte` <> `u`.`ultimo`;

-- 2.5) Indice unico: un solo arqueo por dia y por usuario
SET @hay_idx = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'uk_cortes_caja_usuario_dia');

SET @sql = IF(@hay_idx = 0,
  'ALTER TABLE `cortes_caja` ADD UNIQUE KEY `uk_cortes_caja_usuario_dia` (`id_usuario`, `dia`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 3) Indices de apoyo para el turno
--
--    ventas.fecha es varchar con formato 'yyyy-MM-dd HH:mm:ss', asi que la
--    comparacion de strings en ese formato equivale a comparar por fecha.
-- ---------------------------------------------------------------------------
SET @hay_idx_ventas = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'idx_ventas_usuario_fecha');

SET @sql = IF(@hay_idx_ventas = 0,
  'CREATE INDEX `idx_ventas_usuario_fecha` ON `ventas` (`id_usuario`, `fecha`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 4) Indice para el reporte de arqueos
--
--    El reporte de ADMINISTRACION filtra por rango de dias y, a veces, por
--    usuario: este indice evita el full scan de la tabla.
-- ---------------------------------------------------------------------------
SET @hay_idx_repo = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'idx_cortes_caja_dia_usuario');

SET @sql = IF(@hay_idx_repo = 0,
  'CREATE INDEX `idx_cortes_caja_dia_usuario` ON `cortes_caja` (`dia`, `id_usuario`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- Comprobaciones
--   SELECT * FROM cortes_caja ORDER BY dia DESC, fecha DESC;
--   SELECT id_usuario, SUM(total) FROM ventas
--     WHERE fecha >= CURDATE() GROUP BY id_usuario;
-- ---------------------------------------------------------------------------
