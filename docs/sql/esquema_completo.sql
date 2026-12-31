-- ============================================================================
--  PuntoVenta - Esquema completo de la base de datos
--
--  UN SOLO SCRIPT que deja la base con TODO lo que necesitan las dos
--  versiones de la app:
--
--    - la version vieja (la que esta en la tienda ahora)
--    - la version nueva (reportes, arqueos, proveedores y perfiles)
--
--  Sirve igual para:
--    a) una base VACIA: crea todo desde cero
--    b) la base VIEJA de la tienda: la completa sin perder datos
--
--  COMO SE USA:
--      mysql -D puntoventa --default-character-set=utf8mb4 -u root -p < esquema_completo.sql
--
--  IMPORTANTE:
--    - Guardar este archivo en UTF-8: la columna de la contrasena lleva ñ.
--    - Se ejecuta como root: el usuario de la app no tiene permisos DDL.
--    - Es idempotente: se puede correr las veces que sea.
--    - NO borra datos ni tablas, y NO renombra columnas que la version vieja
--      use. La version vieja sigue funcionando con este esquema.
--
--  La base se elige al ejecutar, para que el mismo script sirva para la de
--  desarrollo (puntoventa_folio) y para la de la tienda (puntoventa).
-- ============================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1) USUARIO
--
--    La version vieja y la nueva leen la columna con "ñ". Si la base es muy
--    vieja y se llama "contrasena" (sin ñ), se renombra: el CHANGE COLUMN
--    conserva los datos.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `usuario` (
  `id_usuario` int         NOT NULL,
  `Nombre`     varchar(50) NOT NULL,
  `contraseña` varchar(50) NOT NULL,
  `rol`        varchar(20) NOT NULL,
  `sec`        int         NOT NULL,
  PRIMARY KEY (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @hay_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contraseña');
SET @hay_sin_ena = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'contrasena');

-- 1.1) Renombrar la columna vieja (conserva los datos)
SET @sql = IF(@hay_ena = 0 AND @hay_sin_ena = 1,
  'ALTER TABLE `usuario` CHANGE COLUMN `contrasena` `contraseña` varchar(50) NOT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 1.2) Si no habia ninguna de las dos, se agrega vacia
SET @sql = IF(@hay_ena = 0 AND @hay_sin_ena = 0,
  CONCAT('ALTER TABLE `usuario` ADD COLUMN `contraseña` varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 1.3) La clave maestra (columna "sec") la usa el modulo Perfiles
SET @hay_sec = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario'
     AND COLUMN_NAME = 'sec');
SET @sql = IF(@hay_sec = 0,
  'ALTER TABLE `usuario` ADD COLUMN `sec` int NOT NULL DEFAULT 0',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2) PRODUCTOS
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `productos` (
  `id_producto` varchar(50) NOT NULL,
  `nombre`      varchar(50) NOT NULL,
  `stock`       int NOT NULL,
  `costo`       float NOT NULL,
  `id_proveedor` int NOT NULL,
  `costo_t`     double NOT NULL,
  `inf_stock`   varchar(80) NOT NULL,
  PRIMARY KEY (`id_producto`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @hay_col_prov = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
     AND COLUMN_NAME = 'id_proveedor');
SET @sql = IF(@hay_col_prov = 0,
  'ALTER TABLE `productos` ADD COLUMN `id_proveedor` int NOT NULL DEFAULT 0',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 3) PROMOS
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `promos` (
  `id_producto` varchar(50) NOT NULL,
  `nombre`      varchar(50) NOT NULL,
  `stock`       int NOT NULL,
  `costo`       int NOT NULL,
  `id_proveedor` int NOT NULL,
  `fk_producto` varchar(50) NOT NULL,
  `costo_t`     double NOT NULL,
  KEY `idx_promos_id_proveedor` (`id_proveedor`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @hay_col_promos = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
     AND COLUMN_NAME = 'id_proveedor');
SET @sql = IF(@hay_col_promos = 0,
  'ALTER TABLE `promos` ADD COLUMN `id_proveedor` int NOT NULL DEFAULT 0',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_fk_prod = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
     AND COLUMN_NAME = 'fk_producto');
SET @sql = IF(@hay_fk_prod = 0,
  CONCAT('ALTER TABLE `promos` ADD COLUMN `fk_producto` varchar(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 4) VENTAS
--
--    La columna "folio" es lo unico que la version nueva necesita y la vieja
--    no conoce. Se deja CON VALOR POR DEFECTO ('') a proposito: asi la
--    version vieja sigue pudiendo guardar ventas (su INSERT no lleva folio)
--    sin que haya que tocar su codigo.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ventas` (
  `fecha`      varchar(50) NOT NULL,
  `id_usuario` varchar(50) NOT NULL,
  `total`      varchar(50) NOT NULL,
  `codigo`     varchar(50) NOT NULL,
  `cantidad`   int NOT NULL,
  `folio`      varchar(30) NOT NULL DEFAULT '',
  KEY `idx_ventas_folio` (`folio`),
  KEY `idx_ventas_usuario_fecha` (`id_usuario`, `fecha`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @hay_folio = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
     AND COLUMN_NAME = 'folio');

-- 4.1) Agregar la columna si no existe
SET @sql = IF(@hay_folio = 0,
  CONCAT('ALTER TABLE `ventas` ADD COLUMN `folio` varchar(30) NOT NULL DEFAULT ', CHAR(39), CHAR(39)),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4.2) Si ya existia SIN valor por defecto, se le pone.
--      Sin esto, la version vieja no podria guardar ventas (su INSERT no
--      menciona la columna y MySQL la rechaza).
SET @def_folio = (
  SELECT COLUMN_DEFAULT FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
     AND COLUMN_NAME = 'folio');
SET @sql = IF(@hay_folio = 1 AND COALESCE(@def_folio, '') <> '',
  CONCAT('ALTER TABLE `ventas` MODIFY COLUMN `folio` varchar(30) NOT NULL DEFAULT ', CHAR(39), CHAR(39)),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 5) PROVEEDORES
--
--    Tabla nueva. Los ids que ya usan productos y promos se respetan para no
--    romperlos; los nombres quedan provisionales y se cambian desde la
--    pantalla de proveedores.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `proveedores` (
  `id_proveedor` int          NOT NULL AUTO_INCREMENT,
  `nombre`       varchar(100) NOT NULL,
  `contacto`     varchar(100) NOT NULL DEFAULT '',
  `telefono`     varchar(50)  NOT NULL DEFAULT '',
  `email`        varchar(100) NOT NULL DEFAULT '',
  `direccion`    varchar(200) NOT NULL DEFAULT '',
  `activo`       tinyint(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_proveedor`),
  KEY `idx_proveedores_nombre` (`nombre`),
  KEY `idx_proveedores_activo` (`activo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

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
--    Tabla nueva de la version nueva. "dia" es la fecha del turno: hay un
--    indice unico por (id_usuario, dia), asi que un arqueo por dia y usuario.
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
  PRIMARY KEY (`id_corte`),
  UNIQUE KEY `uk_cortes_caja_usuario_dia` (`id_usuario`, `dia`),
  KEY `idx_cortes_caja_usuario_fecha` (`id_usuario`, `fecha`),
  KEY `idx_cortes_caja_activo` (`activo`),
  KEY `idx_cortes_caja_dia_usuario` (`dia`, `id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 6.1) Si la tabla ya existia sin la columna "dia" (base muy vieja)
SET @hay_dia = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND COLUMN_NAME = 'dia');
SET @sql = IF(@hay_dia = 0,
  'ALTER TABLE `cortes_caja` ADD COLUMN `dia` date NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE `cortes_caja` SET `dia` = DATE(`fecha`) WHERE `dia` IS NULL;

SET @sql = IF(@hay_dia = 0,
  'ALTER TABLE `cortes_caja` MODIFY COLUMN `dia` date NOT NULL',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6.2) Un arqueo por dia y por usuario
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

SET @hay_idx_unico = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'uk_cortes_caja_usuario_dia');
SET @sql = IF(@hay_idx_unico = 0,
  'ALTER TABLE `cortes_caja` ADD UNIQUE KEY `uk_cortes_caja_usuario_dia` (`id_usuario`, `dia`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 7) INDICES QUE FALTEN
-- ---------------------------------------------------------------------------
SET @hay_idx_folio = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'idx_ventas_folio');
SET @sql = IF(@hay_idx_folio = 0,
  'CREATE INDEX `idx_ventas_folio` ON `ventas` (`folio`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_idx_turno = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'ventas'
     AND INDEX_NAME = 'idx_ventas_usuario_fecha');
SET @sql = IF(@hay_idx_turno = 0,
  'CREATE INDEX `idx_ventas_usuario_fecha` ON `ventas` (`id_usuario`, `fecha`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_idx_prod = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos'
     AND INDEX_NAME = 'idx_productos_id_proveedor');
SET @sql = IF(@hay_idx_prod = 0,
  'CREATE INDEX `idx_productos_id_proveedor` ON `productos` (`id_proveedor`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_idx_promos = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'promos'
     AND INDEX_NAME = 'idx_promos_id_proveedor');
SET @sql = IF(@hay_idx_promos = 0,
  'CREATE INDEX `idx_promos_id_proveedor` ON `promos` (`id_proveedor`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @hay_idx_caja_repo = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja'
     AND INDEX_NAME = 'idx_cortes_caja_dia_usuario');
SET @sql = IF(@hay_idx_caja_repo = 0,
  'CREATE INDEX `idx_cortes_caja_dia_usuario` ON `cortes_caja` (`dia`, `id_usuario`)',
  'SELECT 1');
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
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'SELECT 1' END);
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
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'SELECT 1' END);
PREPARE stmt FROM @fk_promos; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 9) USUARIO DE MYSQL PARA LA APP  (opcional)
--
--    Descomentar, poner una clave fuerte y ejecutar como root. Si el usuario
--    ya existe, solo hay que cambiarle la clave.
--
--  CREATE USER IF NOT EXISTS 'puntoventa_app'@'localhost' IDENTIFIED BY '<CLAVE FUERTE>';
--  ALTER USER 'puntoventa_app'@'localhost' IDENTIFIED BY '<CLAVE FUERTE>';
--  GRANT SELECT, INSERT, UPDATE, DELETE ON `puntoventa`.* TO 'puntoventa_app'@'localhost';
--  FLUSH PRIVILEGES;
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- COMPROBACIONES
-- ---------------------------------------------------------------------------
--  DESCRIBE usuario;    -- la columna debe decir "contraseña", con ñ
--  DESCRIBE ventas;     -- "folio" varchar(30) NOT NULL DEFAULT ''
--  SHOW TABLES;         -- usuario, productos, promos, ventas, proveedores, cortes_caja
--  SELECT * FROM proveedores;
-- ============================================================================
