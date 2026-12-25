-- ============================================================================
--  PuntoVenta - Base de datos para STAGING
--
--  Crea la base puntoventa_folio con las 4 tablas y los datos de prueba
--  (usuarios, productos y promos). Las ventas van en 02-ventas-prueba.sql.
--
--  Es re-ejecutable: hace DROP de las tablas si ya existen.
--
--  IMPORTANTE: guardalo en UTF-8 y ejecutalo con --default-character-set=utf8mb4.
--  La columna usuario.contraseña lleva ñ; si la codificacion se pierde, el
--  login falla con "Unknown column 'contraseña'".
--
--  Uso:
--      mysql --default-character-set=utf8mb4 -u root -p < 01-esquema-y-datos.sql
-- ============================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `puntoventa_folio`
  CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `puntoventa_folio`;

-- ---------------------------------------------------------------------------
-- 1) Esquema
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `ventas`;
DROP TABLE IF EXISTS `promos`;
DROP TABLE IF EXISTS `productos`;
DROP TABLE IF EXISTS `usuario`;

CREATE TABLE `productos` (
  `id_producto`  varchar(50) NOT NULL,
  `nombre`       varchar(50) NOT NULL,
  `stock`        int         NOT NULL,
  `costo`        float       NOT NULL,
  `id_proveedor` int         NOT NULL,
  `costo_t`      double      NOT NULL,
  `inf_stock`    varchar(80) NOT NULL,
  PRIMARY KEY (`id_producto`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Sin llave primaria, igual que en produccion. costo es int (sin centavos).
CREATE TABLE `promos` (
  `id_producto`  varchar(50) NOT NULL,
  `nombre`       varchar(50) NOT NULL,
  `stock`        int         NOT NULL,
  `costo`        int         NOT NULL,
  `id_proveedor` int         NOT NULL,
  `fk_producto`  varchar(50) NOT NULL,
  `costo_t`      double      NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- La columna se llama contraseña (con ñ) porque asi la consulta el codigo
-- (src/Login/Validar.java y src/Vistas/Perfil.java).
CREATE TABLE `usuario` (
  `id_usuario` int         NOT NULL,
  `Nombre`     varchar(50) NOT NULL,
  `contraseña` varchar(50) NOT NULL,
  `rol`        varchar(20) NOT NULL,
  `sec`        int         NOT NULL,
  PRIMARY KEY (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Sin llave primaria: una fila por linea de venta.
-- folio es NOT NULL y tiene indice porque la reimpresion busca por folio.
CREATE TABLE `ventas` (
  `fecha`      varchar(50) NOT NULL,
  `id_usuario` varchar(50) NOT NULL,
  `total`      varchar(50) NOT NULL,
  `codigo`     varchar(50) NOT NULL,
  `cantidad`   int         NOT NULL,
  `folio`      varchar(30) NOT NULL,
  KEY `idx_ventas_folio` (`folio`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------------------------------------------------------------------------
-- 2) Datos de prueba
--    Login: el campo "Usuario" de la app es el id_usuario, NO el nombre.
--      id 1 / prueba  -> adm    (menu completo)
--      id 2 / prueba  -> cajero (menu limitado)
-- ---------------------------------------------------------------------------
INSERT INTO `usuario` (`id_usuario`, `Nombre`, `contraseña`, `rol`, `sec`) VALUES (1,'Administrador de prueba','prueba','adm',1234);
INSERT INTO `usuario` (`id_usuario`, `Nombre`, `contraseña`, `rol`, `sec`) VALUES (2,'Cajero de prueba','prueba','cajero',0);
INSERT INTO `productos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `costo_t`, `inf_stock`) VALUES ('P001','Cerveza Corona 355 ml',236,15.5,11111,11,'2026-12-23 | 240');
INSERT INTO `productos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `costo_t`, `inf_stock`) VALUES ('P002','Cerveza Victoria 355 ml',236,14,11111,10,'2026-12-23 | 240');
INSERT INTO `productos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `costo_t`, `inf_stock`) VALUES ('P003','Hielo 3 kg',60,25,22222,18,'2026-12-23 | 60');
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111111','Corona 1/2',12,180,11111,'P001',132);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111112','Victoria 1/2',12,160,11111,'P002',120);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111113','Corona 1/4',6,90,11111,'P001',66);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111114','Victoria 1/4',6,80,11111,'P002',60);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111115','Mega Corona',24,350,11111,'P001',264);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111116','Mega Victoria',24,320,11111,'P002',240);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111117','Familiar Corona',12,175,11111,'P001',132);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('111111111118','Familiar Victoria',12,155,11111,'P002',120);
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES ('222222222222','Combo 2 Familiar Corona',2,330,11111,'111111111117',264);

-- ---------------------------------------------------------------------------
-- 3) Permisos (al final a proposito)
--
--    En docs/sql/crear_base_folio.sql del repo el GRANT va ANTES de los INSERT
--    y usa 'puntoventa_app'@'localhost'. Si ese usuario no existe, MySQL 8
--    lanza "ERROR 1410: You are not allowed to create a user with GRANT" y
--    se detiene, dejando la base con las tablas pero SIN datos.
--    Aqui va al final y se crea el usuario si hace falta.
-- ---------------------------------------------------------------------------
CREATE USER IF NOT EXISTS 'puntoventa_app'@'localhost' IDENTIFIED BY 'puntoventa_dev_123';
CREATE USER IF NOT EXISTS 'puntoventa_app'@'%'         IDENTIFIED BY 'puntoventa_dev_123';
GRANT SELECT, INSERT, UPDATE, DELETE ON `puntoventa_folio`.* TO 'puntoventa_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON `puntoventa_folio`.* TO 'puntoventa_app'@'%';
FLUSH PRIVILEGES;

-- ---------------------------------------------------------------------------
-- Comprobaciones
--   SHOW TABLES;
--   DESCRIBE ventas;
--   SELECT id_usuario, Nombre, rol, sec FROM usuario;
-- ---------------------------------------------------------------------------
