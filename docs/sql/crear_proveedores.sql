-- ============================================================================
--  PuntoVenta - Tabla de proveedores
--
--  Los proveedores existen hoy solo como un entero suelto en
--  productos.id_proveedor (sin FK, sin nombre). Esta tabla les da entidad.
--
--  Borrado logico: no se borra una fila, se marca activo = 0. Asi el
--  historial de ventas no se rompe.
--
--  Solo id_proveedor y nombre son obligatorios; el resto son opcionales.
--  id_proveedor es automatico (AUTO_INCREMENT), pero se puede elegir al
--  dar de alta.
--
--  IMPORTANTE: guardar en UTF-8 y ejecutar con
--      mysql --default-character-set=utf8mb4 -u root -p < crear_proveedores.sql
--
--  Este script es idempotente: se puede volver a ejecutar sin romper nada.
-- ============================================================================

SET NAMES utf8mb4;

USE `puntoventa_folio`;

-- ---------------------------------------------------------------------------
-- 1) Tabla
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `proveedores` (
  `id_proveedor` int          NOT NULL AUTO_INCREMENT,
  `nombre`      varchar(100)  NOT NULL,
  `contacto`    varchar(100)  NOT NULL DEFAULT '',
  `telefono`    varchar(50)   NOT NULL DEFAULT '',
  `email`       varchar(100)  NOT NULL DEFAULT '',
  `direccion`   varchar(200)  NOT NULL DEFAULT '',
  `activo`      tinyint(1)    NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_proveedor`),
  KEY `idx_proveedores_nombre` (`nombre`),
  KEY `idx_proveedores_activo` (`activo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------------------------------------------------------------------------
-- 2) Migracion de los proveedores que ya existen en productos/promos
--
--    Los ids se respetan para no romper los productos que ya los apuntan.
--    Los nombres son provisionales: se cambian desde la pantalla de
--    proveedores cuando se conozca el nombre real.
-- ---------------------------------------------------------------------------
INSERT INTO `proveedores` (`id_proveedor`, `nombre`)
  SELECT DISTINCT p.`id_proveedor`,
         CONCAT('Proveedor ', p.`id_proveedor`)
    FROM productos p
   WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.`id_proveedor` = p.`id_proveedor`)
UNION
  SELECT DISTINCT pr.`id_proveedor`,
         CONCAT('Proveedor ', pr.`id_proveedor`)
    FROM promos pr
   WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.`id_proveedor` = pr.`id_proveedor`);

-- Nombres de ejemplo para los dos proveedores de la base de pruebas.
UPDATE `proveedores` SET `nombre` = 'Cervezas y Láctidos del Centro' WHERE `id_proveedor` = 11111;
UPDATE `proveedores` SET `nombre` = 'Hielo y Bebidas del Bajío'   WHERE `id_proveedor` = 22222;

-- ---------------------------------------------------------------------------
-- 3) Indices en productos y promos (para el filtro por proveedor y la FK)
-- ---------------------------------------------------------------------------
CREATE INDEX `idx_productos_id_proveedor` ON `productos` (`id_proveedor`);
CREATE INDEX `idx_promos_id_proveedor`   ON `promos`   (`id_proveedor`);

-- ---------------------------------------------------------------------------
-- 4) Clave foranea
--
--    OJO: se aplica SOLO si todos los id_proveedor que hay en productos y
--    promos existen ya en la tabla proveedores (por eso el paso 2). Si en
--    otra base de datos hay proveedores que no-known, el ALTER falla y hay
--    que revisarlos a mano. La app igual impide borrar un proveedor que
--    tenga productos, asi que la FK es una segunda barrera.
-- ---------------------------------------------------------------------------
SET @fk_productos := (
  SELECT CASE WHEN (
    SELECT COUNT(*) FROM productos p
     WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.id_proveedor = p.id_proveedor)
  ) = 0 THEN 'ALTER TABLE productos ADD CONSTRAINT fk_productos_proveedor
      FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor)
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'SELECT 1' END);
PREPARE stmt FROM @fk_productos; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_promos := (
  SELECT CASE WHEN (
    SELECT COUNT(*) FROM promos pr
     WHERE NOT EXISTS (SELECT 1 FROM proveedores v WHERE v.id_proveedor = pr.id_proveedor)
  ) = 0 THEN 'ALTER TABLE promos ADD CONSTRAINT fk_promos_proveedor
      FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor)
      ON UPDATE CASCADE ON DELETE RESTRICT' ELSE 'SELECT 1' END);
PREPARE stmt FROM @fk_promos; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- Comprobaciones
--   SELECT * FROM proveedores;
--   SELECT p.id_proveedor, v.nombre, COUNT(*) FROM productos p
--     JOIN proveedores v ON v.id_proveedor = p.id_proveedor GROUP BY 1,2;
-- ---------------------------------------------------------------------------
