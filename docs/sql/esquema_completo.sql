-- ============================================================================
--  PuntoVenta - Esquema completo de la base de datos
--
--  UN SOLO SCRIPT que deja la base exactamente como la necesita la version
--  nueva de la app:
--
--    usuario      id, nombre, contrasena (con ñ), rol y clave maestra
--    productos    id, nombre, stock, costo, proveedor, costo total, info
--    promos       id, nombre, stock, costo, proveedor, producto base, costo
--    ventas       fecha, usuario, total, codigo, cantidad y FOLIO
--    proveedores  id, nombre, contacto, telefono, email, direccion, activo
--    cortes_caja  los arqueos de caja (billetes, monedas, tarjeta, retiro...)
--
--  Sirve igual para:
--    a) una base VACIA: crea todo desde cero
--    b) una base con el esquema anterior: la actualiza sin perder datos
--
--  COMO SE USA:
--      mysql -D puntoventa2 --default-character-set=utf8mb4 -u root -p < esquema_completo.sql
--
--  IMPORTANTE:
--    - Guardar este archivo en UTF-8: la columna de la contrasena lleva ñ.
--    - Se ejecuta como root: el usuario de la app no tiene permisos DDL.
--    - Es idempotente: se puede correr las veces que sea.
--    - NO borra datos ni tablas, salvo los arqueos duplicados de un mismo
--      dia y usuario (que estorban el indice unico).
-- ============================================================================

SET NAMES utf8mb4;
SET SESSION group_concat_max_len = 8192;

-- Libera cualquier bloqueo de tablas que haya quedado de un import anterior
-- que fallo a medias. Sin esto, MySQL responde con el error 1100:
--   "Table 'x' was not locked with LOCK TABLES"
UNLOCK TABLES;

-- Modo de actualizacion segura apagado SOLO durante este script.
-- MySQL Workbench lo enciende por defecto, y con el error 1175 detiene el
-- script en los UPDATE que no llevan WHERE (el de usuario es el primero).
-- Esto es una variable de la sesion: no cambia nada del servidor.
SET SQL_SAFE_UPDATES = 0;

-- MySQL 8 permite poner una columna en un lugar concreto (AFTER). En MySQL 5.7
-- no existe esa opcion, asi que ahi las columnas nuevas se agregan al final
-- (el orden de las columnas no le importa a la app).
SET @es_mysql8 = (SELECT IF(VERSION() LIKE '8.%' OR VERSION() LIKE '9.%', 1, 0));

-- ---------------------------------------------------------------------------
-- 1) USUARIO
--
--    La app lee la columna con "ñ". Si la base la tiene como "contrasena"
--    (sin ñ), se renombra: el CHANGE COLUMN conserva los datos.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `usuario` (
  `id_usuario` int         NOT NULL,
  `Nombre`     varchar(50) NOT NULL,
  `contraseña` varchar(50) NOT NULL,
  `rol`        varchar(20) NOT NULL,
  `sec`        int         NOT NULL,
  PRIMARY KEY (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 1.1) Renombrar la columna vieja (conserva los datos)
SET @hay_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contraseña');
SET @hay_sin_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contrasena');

SET @sql = IF(@hay_ena = 0 AND @hay_sin_ena = 1,
  'ALTER TABLE `usuario` CHANGE COLUMN `contrasena` `contraseña` varchar(50) NOT NULL',
  'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 1.2) Agregar las columnas que falten (en un solo ALTER)
SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'id_usuario' AS col, 'int NOT NULL DEFAULT 0' AS tipo
      UNION ALL SELECT 2, 'Nombre',       CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 3, 'contraseña',   CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39), IF(@es_mysql8 = 1, ' AFTER `Nombre`', ''))
      UNION ALL SELECT 4, 'rol',          CONCAT('varchar(20) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 5, 'sec',          'int NOT NULL DEFAULT 0'
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'usuario'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `usuario` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 1.3) Rellenar los huecos que quedaron NULL
UPDATE `usuario` SET
  `Nombre`     = COALESCE(`Nombre`, ''),
  `contraseña` = COALESCE(`contraseña`, ''),
  `rol`        = COALESCE(`rol`, ''),
  `sec`        = COALESCE(`sec`, 0);

-- 1.4) Dejar las columnas exactamente como en la base de desarrollo
ALTER TABLE `usuario`
  MODIFY COLUMN `id_usuario` int NOT NULL,
  MODIFY COLUMN `Nombre`     varchar(50) NOT NULL,
  MODIFY COLUMN `contraseña` varchar(50) NOT NULL,
  MODIFY COLUMN `rol`        varchar(20) NOT NULL,
  MODIFY COLUMN `sec`        int NOT NULL;

-- 1.5) La clave primaria, si la tabla no la tenia
SET @pk_col = (
  SELECT COLUMN_NAME FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND INDEX_NAME = 'PRIMARY' ORDER BY SEQ_IN_INDEX LIMIT 1);
SET @sql = IF(@pk_col IS NOT NULL AND @pk_col <> 'id_usuario',
  'ALTER TABLE `usuario` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk = 0,
  'ALTER TABLE `usuario` ADD PRIMARY KEY (`id_usuario`)',
  'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2) PRODUCTOS
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `productos` (
  `id_producto`  varchar(50) NOT NULL,
  `nombre`       varchar(50) NOT NULL,
  `stock`        int NOT NULL,
  `costo`        float NOT NULL,
  `id_proveedor` int NOT NULL,
  `costo_t`      double NOT NULL,
  `inf_stock`    varchar(80) NOT NULL,
  PRIMARY KEY (`id_producto`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 2.1) Agregar las columnas que falten
SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'id_producto'  AS col, CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)) AS tipo
      UNION ALL SELECT 2, 'nombre',       CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 3, 'stock',        'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 4, 'costo',        'float NOT NULL DEFAULT 0'
      UNION ALL SELECT 5, 'id_proveedor', 'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 6, 'costo_t',      'double NOT NULL DEFAULT 0'
      UNION ALL SELECT 7, 'inf_stock',    CONCAT('varchar(80) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'productos'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `productos` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2.2) Rellenar los huecos que quedaron NULL
UPDATE `productos` SET
  `id_producto`  = COALESCE(`id_producto`, ''),
  `nombre`       = COALESCE(`nombre`, ''),
  `stock`        = COALESCE(`stock`, 0),
  `costo`        = COALESCE(`costo`, 0),
  `id_proveedor` = COALESCE(`id_proveedor`, 0),
  `costo_t`      = COALESCE(`costo_t`, 0),
  `inf_stock`    = COALESCE(`inf_stock`, '');

-- 2.3) Dejar las columnas exactamente como en la base de desarrollo
ALTER TABLE `productos`
  MODIFY COLUMN `id_producto`  varchar(50) NOT NULL,
  MODIFY COLUMN `nombre`       varchar(50) NOT NULL,
  MODIFY COLUMN `stock`        int NOT NULL,
  MODIFY COLUMN `costo`        float NOT NULL,
  MODIFY COLUMN `id_proveedor` int NOT NULL,
  MODIFY COLUMN `costo_t`      double NOT NULL,
  MODIFY COLUMN `inf_stock`    varchar(80) NOT NULL;

-- 2.4) La clave primaria
SET @pk_col = (
  SELECT COLUMN_NAME FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
     AND INDEX_NAME = 'PRIMARY' ORDER BY SEQ_IN_INDEX LIMIT 1);
SET @sql = IF(@pk_col IS NOT NULL AND @pk_col <> 'id_producto',
  'ALTER TABLE `productos` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk = 0,
  'ALTER TABLE `productos` ADD PRIMARY KEY (`id_producto`)',
  'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 3) PROMOS
--
--    Esta tabla no tiene clave primaria (igual que en la base de desarrollo):
--    el id_producto de un promo no es único porque puede haber varios promos
--    del mismo producto base.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `promos` (
  `id_producto`  varchar(50) NOT NULL,
  `nombre`       varchar(50) NOT NULL,
  `stock`        int NOT NULL,
  `costo`        int NOT NULL,
  `id_proveedor` int NOT NULL,
  `fk_producto`  varchar(50) NOT NULL,
  `costo_t`      double NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 3.1) Agregar las columnas que falten
SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'id_producto'  AS col, CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)) AS tipo
      UNION ALL SELECT 2, 'nombre',       CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 3, 'stock',        'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 4, 'costo',        'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 5, 'id_proveedor', 'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 6, 'fk_producto',  CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 7, 'costo_t',      'double NOT NULL DEFAULT 0'
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'promos'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `promos` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3.2) Rellenar los huecos que quedaron NULL
UPDATE `promos` SET
  `id_producto`  = COALESCE(`id_producto`, ''),
  `nombre`       = COALESCE(`nombre`, ''),
  `stock`        = COALESCE(`stock`, 0),
  `costo`        = COALESCE(`costo`, 0),
  `id_proveedor` = COALESCE(`id_proveedor`, 0),
  `fk_producto`  = COALESCE(`fk_producto`, ''),
  `costo_t`      = COALESCE(`costo_t`, 0);

-- 3.3) Dejar las columnas exactamente como en la base de desarrollo
ALTER TABLE `promos`
  MODIFY COLUMN `id_producto`  varchar(50) NOT NULL,
  MODIFY COLUMN `nombre`       varchar(50) NOT NULL,
  MODIFY COLUMN `stock`        int NOT NULL,
  MODIFY COLUMN `costo`        int NOT NULL,
  MODIFY COLUMN `id_proveedor` int NOT NULL,
  MODIFY COLUMN `fk_producto`  varchar(50) NOT NULL,
  MODIFY COLUMN `costo_t`      double NOT NULL;

-- 3.4) Esta tabla no lleva clave primaria (igual que en desarrollo)
SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk > 0,
  'ALTER TABLE `promos` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 4) VENTAS
--
--    "folio" es lo que une una venta con su ticket. Va NOT NULL y sin valor
--    por defecto, igual que en la base de desarrollo: si la base ya tiene
--    ventas, la columna se agrega con un valor por defecto para que MySQL no
--    se atrase, y despues se le quita ese valor por defecto.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ventas` (
  `fecha`      varchar(50) NOT NULL,
  `id_usuario` varchar(50) NOT NULL,
  `total`      varchar(50) NOT NULL,
  `codigo`     varchar(50) NOT NULL,
  `cantidad`   int NOT NULL,
  `folio`      varchar(30) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 4.1) Agregar las columnas que falten
SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'fecha'      AS col, CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)) AS tipo
      UNION ALL SELECT 2, 'id_usuario', CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 3, 'total',      CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 4, 'codigo',     CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 5, 'cantidad',   'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 6, 'folio',      CONCAT('varchar(30) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'ventas'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `ventas` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4.2) Rellenar los huecos que quedaron NULL
UPDATE `ventas` SET
  `fecha`      = COALESCE(`fecha`, ''),
  `id_usuario` = COALESCE(`id_usuario`, ''),
  `total`      = COALESCE(`total`, ''),
  `codigo`     = COALESCE(`codigo`, ''),
  `cantidad`   = COALESCE(`cantidad`, 0),
  `folio`      = COALESCE(`folio`, '');

-- 4.3) Dejar las columnas exactamente como en la base de desarrollo
--      (Aqui se le quita el valor por defecto que se puso al agregar folio)
ALTER TABLE `ventas`
  MODIFY COLUMN `fecha`      varchar(50) NOT NULL,
  MODIFY COLUMN `id_usuario` varchar(50) NOT NULL,
  MODIFY COLUMN `total`      varchar(50) NOT NULL,
  MODIFY COLUMN `codigo`     varchar(50) NOT NULL,
  MODIFY COLUMN `cantidad`   int NOT NULL,
  MODIFY COLUMN `folio`      varchar(30) NOT NULL;

-- 4.4) Esta tabla no lleva clave primaria (igual que en desarrollo)
SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk > 0,
  'ALTER TABLE `ventas` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 5) PROVEEDORES
--
--    Los ids que ya usan productos y promos se respetan para no romperlos;
--    los nombres quedan provisionales y se cambian desde la pantalla de
--    proveedores.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `proveedores` (
  `id_proveedor` int          NOT NULL AUTO_INCREMENT,
  `nombre`       varchar(100) NOT NULL,
  `contacto`     varchar(100) NOT NULL DEFAULT '',
  `telefono`     varchar(50)  NOT NULL DEFAULT '',
  `email`        varchar(100) NOT NULL DEFAULT '',
  `direccion`    varchar(200) NOT NULL DEFAULT '',
  `activo`       tinyint(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_proveedor`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 5.1) Agregar las columnas que falten
SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'id_proveedor' AS col, 'int NOT NULL DEFAULT 0' AS tipo
      UNION ALL SELECT 2, 'nombre',    CONCAT('varchar(100) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 3, 'contacto',  CONCAT('varchar(100) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 4, 'telefono',  CONCAT('varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 5, 'email',     CONCAT('varchar(100) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 6, 'direccion', CONCAT('varchar(200) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 7, 'activo',    'tinyint(1) NOT NULL DEFAULT 1'
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'proveedores'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `proveedores` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5.2) Rellenar los huecos que quedaron NULL
UPDATE `proveedores` SET
  `id_proveedor` = COALESCE(`id_proveedor`, 0),
  `nombre`       = COALESCE(`nombre`, ''),
  `contacto`     = COALESCE(`contacto`, ''),
  `telefono`     = COALESCE(`telefono`, ''),
  `email`        = COALESCE(`email`, ''),
  `direccion`    = COALESCE(`direccion`, ''),
  `activo`       = COALESCE(`activo`, 1);

-- 5.3) Dejar las columnas exactamente como en la base de desarrollo
ALTER TABLE `proveedores`
  MODIFY COLUMN `id_proveedor` int NOT NULL AUTO_INCREMENT,
  MODIFY COLUMN `nombre`       varchar(100) NOT NULL,
  MODIFY COLUMN `contacto`     varchar(100) NOT NULL DEFAULT '',
  MODIFY COLUMN `telefono`     varchar(50)  NOT NULL DEFAULT '',
  MODIFY COLUMN `email`        varchar(100) NOT NULL DEFAULT '',
  MODIFY COLUMN `direccion`    varchar(200) NOT NULL DEFAULT '',
  MODIFY COLUMN `activo`       tinyint(1)   NOT NULL DEFAULT 1;

-- 5.4) La clave primaria
SET @pk_col = (
  SELECT COLUMN_NAME FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'proveedores'
     AND INDEX_NAME = 'PRIMARY' ORDER BY SEQ_IN_INDEX LIMIT 1);
SET @sql = IF(@pk_col IS NOT NULL AND @pk_col <> 'id_proveedor',
  'ALTER TABLE `proveedores` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'proveedores'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk = 0,
  'ALTER TABLE `proveedores` ADD PRIMARY KEY (`id_proveedor`)',
  'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5.5) Los proveedores que ya usan productos y promos pero no existen
--      todavia en la tabla: se crean con nombre provisional.
INSERT INTO `proveedores` (`id_proveedor`, `nombre`)
  SELECT DISTINCT p.`id_proveedor`, CONCAT('Proveedor ', p.`id_proveedor`)
    FROM productos p
   WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.`id_proveedor` = p.`id_proveedor`)
UNION
  SELECT DISTINCT pr.`id_proveedor`, CONCAT('Proveedor ', pr.`id_proveedor`)
    FROM promos pr
   WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.`id_proveedor` = pr.`id_proveedor`);

-- ---------------------------------------------------------------------------
-- 6) CORTES DE CAJA (arqueos)
--
--    "dia" es la fecha del turno: hay un indice unico por (id_usuario, dia)
--    y asi solo se puede guardar un arqueo por dia y por usuario.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cortes_caja` (
  `id_corte`       int           NOT NULL AUTO_INCREMENT,
  `id_usuario`     int           NOT NULL,
  `fecha`          datetime      NOT NULL,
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
  `activo`         tinyint(1)    NOT NULL DEFAULT 1,
  `dia`            date          NOT NULL,
  PRIMARY KEY (`id_corte`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 6.1) Agregar las columnas que falten (en un solo ALTER).
--      Se agrega "id_corte" sin AUTO_INCREMENT: MySQL no permite una columna
--      AUTO_INCREMENT si todavia no es la clave primaria.
SET @hay_id_corte = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND COLUMN_NAME = 'id_corte');

SET @cols = (
  SELECT GROUP_CONCAT(CONCAT('ADD COLUMN `', col, '` ', tipo) ORDER BY pos SEPARATOR ', ')
    FROM (
      SELECT 1 AS pos, 'id_corte'       AS col, 'int NOT NULL DEFAULT 0' AS tipo
      UNION ALL SELECT 2, 'id_usuario',     'int NOT NULL DEFAULT 0'
      UNION ALL SELECT 3, 'fecha',          CONCAT('datetime NOT NULL DEFAULT ', CHAR(39), '1970-01-01 00:00:00', CHAR(39))
      UNION ALL SELECT 4, 'desde',          CONCAT('datetime NOT NULL DEFAULT ', CHAR(39), '1970-01-01 00:00:00', CHAR(39))
      UNION ALL SELECT 5, 'hasta',          CONCAT('datetime NOT NULL DEFAULT ', CHAR(39), '1970-01-01 00:00:00', CHAR(39))
      UNION ALL SELECT 6, 'ventas_turno',   'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 7, 'fondo_inicial',  CONCAT('decimal(12,2) NOT NULL DEFAULT 0', IF(@es_mysql8 = 1, ' AFTER `ventas_turno`', ''))
      UNION ALL SELECT 8, 'retiro',         'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 9, 'total_billetes', 'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 10, 'total_monedas',  'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 11, 'total_efectivo', 'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 12, 'total_tarjeta',  'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 13, 'total_contado',  'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 14, 'diferencia',     'decimal(12,2) NOT NULL DEFAULT 0'
      UNION ALL SELECT 15, 'observaciones',  CONCAT('varchar(255) NOT NULL DEFAULT ', CHAR(39), CHAR(39))
      UNION ALL SELECT 16, 'activo',         'tinyint(1) NOT NULL DEFAULT 1'
      UNION ALL SELECT 17, 'dia',            CONCAT('date NOT NULL DEFAULT ', CHAR(39), '1970-01-01', CHAR(39))
    ) d
   WHERE NOT EXISTS (
     SELECT 1 FROM information_schema.COLUMNS c
      WHERE c.TABLE_SCHEMA = DATABASE() AND c.TABLE_NAME = 'cortes_caja'
        AND c.COLUMN_NAME = d.col));

SET @sql = IF(@cols IS NULL, 'DO 0',
  CONCAT('ALTER TABLE `cortes_caja` ', @cols));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6.2) Si la columna "id_corte" se acaba de agregar y la tabla ya tenia
--      filas, se les da un numero a cada una (si no, la clave primaria
--      fallaria por valores repetidos).
SET @rn := 0;
UPDATE `cortes_caja` SET `id_corte` = (@rn := @rn + 1)
 WHERE @hay_id_corte = 0 AND `id_corte` = 0;

-- 6.3) Rellenar los huecos que quedaron NULL
UPDATE `cortes_caja` SET
  `id_usuario`     = COALESCE(`id_usuario`, 0),
  `fecha`          = COALESCE(`fecha`, '1970-01-01 00:00:00'),
  `desde`          = COALESCE(`desde`, '1970-01-01 00:00:00'),
  `hasta`          = COALESCE(`hasta`, '1970-01-01 00:00:00'),
  `ventas_turno`   = COALESCE(`ventas_turno`, 0),
  `fondo_inicial`  = COALESCE(`fondo_inicial`, 0),
  `retiro`         = COALESCE(`retiro`, 0),
  `total_billetes` = COALESCE(`total_billetes`, 0),
  `total_monedas`  = COALESCE(`total_monedas`, 0),
  `total_efectivo` = COALESCE(`total_efectivo`, 0),
  `total_tarjeta`  = COALESCE(`total_tarjeta`, 0),
  `total_contado`  = COALESCE(`total_contado`, 0),
  `diferencia`     = COALESCE(`diferencia`, 0),
  `observaciones`  = COALESCE(`observaciones`, ''),
  `activo`         = COALESCE(`activo`, 1),
  `dia`            = COALESCE(`dia`, DATE(`fecha`));

-- 6.4) Dejar las columnas exactamente como en la base de desarrollo.
--      El AUTO_INCREMENT de "id_corte" se pone mas adelante, cuando ya es
--      la clave primaria.
ALTER TABLE `cortes_caja`
  MODIFY COLUMN `id_usuario`     int NOT NULL,
  MODIFY COLUMN `fecha`          datetime NOT NULL,
  MODIFY COLUMN `desde`          datetime NOT NULL,
  MODIFY COLUMN `hasta`          datetime NOT NULL,
  MODIFY COLUMN `ventas_turno`   decimal(12,2) NOT NULL,
  MODIFY COLUMN `fondo_inicial`  decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `retiro`         decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `total_billetes` decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `total_monedas`  decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `total_efectivo` decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `total_tarjeta`  decimal(12,2) NOT NULL DEFAULT 0,
  MODIFY COLUMN `total_contado`  decimal(12,2) NOT NULL,
  MODIFY COLUMN `diferencia`     decimal(12,2) NOT NULL,
  MODIFY COLUMN `observaciones`  varchar(255) NOT NULL DEFAULT '',
  MODIFY COLUMN `activo`         tinyint(1) NOT NULL DEFAULT 1,
  MODIFY COLUMN `dia`            date NOT NULL;

-- 6.5) La clave primaria, si la tabla no la tenia
SET @pk_col = (
  SELECT COLUMN_NAME FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'PRIMARY' ORDER BY SEQ_IN_INDEX LIMIT 1);
SET @sql = IF(@pk_col IS NOT NULL AND @pk_col <> 'id_corte',
  'ALTER TABLE `cortes_caja` DROP PRIMARY KEY', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_pk = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'PRIMARY');
SET @sql = IF(@hay_pk = 0,
  'ALTER TABLE `cortes_caja` ADD PRIMARY KEY (`id_corte`)',
  'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6.6) Ahora si, "id_corte" puede ser AUTO_INCREMENT
ALTER TABLE `cortes_caja`
  MODIFY COLUMN `id_corte` int NOT NULL AUTO_INCREMENT;

-- 6.7) Un arqueo por dia y por usuario.
--
--      Se borran los duplicados del mismo dia y usuario (dejando el mas
--      reciente) porque si no el indice unico de abajo no se puede crear.
--
--      El resumen de los ids se copia primero a una tabla temporal: asi el
--      DELETE no lee la misma tabla que esta borrando, que es lo que MySQL
--      no deja hacer.
DROP TEMPORARY TABLE IF EXISTS `pv_cortes_duplicados`;

CREATE TEMPORARY TABLE `pv_cortes_duplicados` AS
  SELECT `id_usuario`, `dia`, MAX(`id_corte`) AS `ultimo`
    FROM `cortes_caja`
   GROUP BY `id_usuario`, `dia`;

DELETE `c`
  FROM `cortes_caja` `c`
  LEFT JOIN `pv_cortes_duplicados` `u`
    ON `c`.`id_usuario` = `u`.`id_usuario`
   AND `c`.`dia` = `u`.`dia`
 WHERE `u`.`ultimo` IS NOT NULL
   AND `c`.`id_corte` <> `u`.`ultimo`;

DROP TEMPORARY TABLE `pv_cortes_duplicados`;

-- ---------------------------------------------------------------------------
-- 7) INDICES
--
--    Se crean los que falten. El indice unico de los arqueos va aqui para
--    que el DELETE de los duplicados de arriba no se atrase.
-- ---------------------------------------------------------------------------
SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
                  AND INDEX_NAME = 'idx_ventas_folio') = 0,
  'CREATE INDEX `idx_ventas_folio` ON `ventas` (`folio`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
                  AND INDEX_NAME = 'idx_ventas_usuario_fecha') = 0,
  'CREATE INDEX `idx_ventas_usuario_fecha` ON `ventas` (`id_usuario`, `fecha`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
                  AND INDEX_NAME = 'idx_productos_id_proveedor') = 0,
  'CREATE INDEX `idx_productos_id_proveedor` ON `productos` (`id_proveedor`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
                  AND INDEX_NAME = 'idx_promos_id_proveedor') = 0,
  'CREATE INDEX `idx_promos_id_proveedor` ON `promos` (`id_proveedor`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'proveedores'
                  AND INDEX_NAME = 'idx_proveedores_nombre') = 0,
  'CREATE INDEX `idx_proveedores_nombre` ON `proveedores` (`nombre`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'proveedores'
                  AND INDEX_NAME = 'idx_proveedores_activo') = 0,
  'CREATE INDEX `idx_proveedores_activo` ON `proveedores` (`activo`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
                  AND INDEX_NAME = 'uk_cortes_caja_usuario_dia') = 0,
  'ALTER TABLE `cortes_caja` ADD UNIQUE KEY `uk_cortes_caja_usuario_dia` (`id_usuario`, `dia`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
                  AND INDEX_NAME = 'idx_cortes_caja_usuario_fecha') = 0,
  'CREATE INDEX `idx_cortes_caja_usuario_fecha` ON `cortes_caja` (`id_usuario`, `fecha`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
                  AND INDEX_NAME = 'idx_cortes_caja_activo') = 0,
  'CREATE INDEX `idx_cortes_caja_activo` ON `cortes_caja` (`activo`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
                  AND INDEX_NAME = 'idx_cortes_caja_dia_usuario') = 0,
  'CREATE INDEX `idx_cortes_caja_dia_usuario` ON `cortes_caja` (`dia`, `id_usuario`)', 'DO 0');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 8) CLAVES FORANEAS
--
--    Se aplican SOLO si todos los id_proveedor de productos y promos ya
--    existen en la tabla proveedores (por eso el paso 5). Si alguna base
--    tiene ids raros, el ALTER no se aplica y la app sigue funcionando
--    igual: impide borrar un proveedor con productos por su cuenta.
-- ---------------------------------------------------------------------------
SET @ya_fk_productos := (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
   WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
     AND CONSTRAINT_NAME = 'fk_productos_proveedor');
SET @fk_productos := (
  SELECT CASE WHEN (
    SELECT COUNT(*) FROM productos p
     WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.id_proveedor = p.id_proveedor)
  ) = 0 AND @ya_fk_productos = 0 THEN 'ALTER TABLE productos ADD CONSTRAINT fk_productos_proveedor
      FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor)
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'DO 0' END);
PREPARE stmt FROM @fk_productos; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ya_fk_promos := (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
   WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
     AND CONSTRAINT_NAME = 'fk_promos_proveedor');
SET @fk_promos := (
  SELECT CASE WHEN (
    SELECT COUNT(*) FROM promos pr
     WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.id_proveedor = pr.id_proveedor)
  ) = 0 AND @ya_fk_promos = 0 THEN 'ALTER TABLE promos ADD CONSTRAINT fk_promos_proveedor
      FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor)
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'DO 0' END);
PREPARE stmt FROM @fk_promos; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 9) CODIFICACION
--
--    Todo en utf8mb4 (con "ñ"), igual que la base de desarrollo.
-- ---------------------------------------------------------------------------
ALTER TABLE `usuario`     CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE `productos`   CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE `promos`      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE `ventas`      CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE `proveedores` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE `cortes_caja` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- ---------------------------------------------------------------------------
-- 10) USUARIO DE MYSQL PARA LA APP  (opcional)
--
--    Va aparte, en el archivo sql/crear_usuario_app.sql: ahi se pone el
--    nombre de la base y la clave, y si el usuario ya existe no se le toca
--    la clave.
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- COMPROBACIONES
-- ---------------------------------------------------------------------------
--  DESCRIBE usuario;   -- la columna debe decir "contraseña", con ñ
--  DESCRIBE ventas;    -- "folio" varchar(30) NOT NULL
--  SHOW TABLES;        -- usuario, productos, promos, ventas, proveedores, cortes_caja
--  SELECT * FROM proveedores;
-- ============================================================================
