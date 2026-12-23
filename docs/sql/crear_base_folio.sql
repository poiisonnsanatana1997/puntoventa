-- ============================================================================
--  PuntoVenta - Base de pruebas de la rama feature/folio-ventas
--
--  NO EJECUTAR CONTRA PRODUCCION. Este script crea una base NUEVA e
--  independiente (puntoventa_folio) en el mismo servidor MySQL. No toca la
--  base de produccion (puntoventa): no la modifica, no le agrega columnas y
--  no cambia sus permisos.
--
--  No contiene ningun DROP: si puntoventa_folio ya existe, CREATE DATABASE
--  falla y no se pisa nada por error.
--
--  Ejecutar como root (o con un usuario que pueda crear bases y otorgar
--  permisos), por ejemplo:
--      mysql -u root -p < docs/sql/crear_base_folio.sql
--  El archivo esta guardado en UTF-8 (la columna usuario.contraseña lleva ñ):
--  no cambiar la codificacion al abrirlo ni al importarlo.
--
--  Contenido:
--    1) CREATE DATABASE y las cuatro tablas que usa la aplicacion
--       (productos, promos, usuario, ventas), con la columna nueva
--       ventas.folio.
--    2) Permisos del usuario de la aplicacion, solo sobre esta base.
--    3) Datos de prueba: 2 usuarios, 3 productos, los 8 codigos de CARTONES
--       como promos y 1 promo anidada. La tabla ventas queda vacia a
--       proposito: las ventas se generan desde la caja.
-- ============================================================================

SET NAMES utf8mb4;

CREATE DATABASE `puntoventa_folio` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `puntoventa_folio`;

-- ---------------------------------------------------------------------------
-- 1) Esquema
-- ---------------------------------------------------------------------------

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
-- (src/Login/Validar.java, src/Vistas/Perfil.java).
CREATE TABLE `usuario` (
  `id_usuario` int         NOT NULL,
  `Nombre`     varchar(50) NOT NULL,
  `contraseña` varchar(50) NOT NULL,
  `rol`        varchar(20) NOT NULL,
  `sec`        int         NOT NULL,
  PRIMARY KEY (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Sin llave primaria, igual que en produccion: una fila por linea de venta.
-- folio es NOT NULL porque en esta base todas las filas son de ventas nuevas.
-- fecha guarda fecha y hora (yyyy-MM-dd HH:mm:ss); la columna sigue varchar(50).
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
-- 2) Permisos del usuario de la aplicacion, solo sobre la base nueva
-- ---------------------------------------------------------------------------
-- Ajustar el host al que ya usa la aplicacion en produccion ('localhost',
-- una IP o una subred como '192.168.1.%').
-- Si el usuario no existe, MySQL 8 rechaza este GRANT: crear primero el
-- usuario (ver docs/sql/crear_usuario_app.sql). Si este bloque falla, la base
-- y los datos ya quedaron creados; basta con otorgar el permiso a mano.

GRANT SELECT, INSERT, UPDATE, DELETE ON `puntoventa_folio`.* TO 'puntoventa_app'@'localhost';
FLUSH PRIVILEGES;

-- ---------------------------------------------------------------------------
-- 3) Datos de prueba
-- ---------------------------------------------------------------------------

-- Usuarios: la contrasena de prueba es 'prueba' y el id es lo que se escribe
-- en el login. sec = clave maestra del administrador (Perfiles).
INSERT INTO `usuario` (`id_usuario`, `Nombre`, `contraseña`, `rol`, `sec`) VALUES
  (1, 'Administrador de prueba', 'prueba', 'adm',    1234),
  (2, 'Cajero de prueba',        'prueba', 'cajero', 0);

-- Productos. id_proveedor = 11111 llena la pestana OTROS de la caja
-- (src/Vistas/VENTAS.java). costo_t es el costo de compra; inf_stock es el
-- texto informativo que muestra EMProductos.
INSERT INTO `productos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `costo_t`, `inf_stock`) VALUES
  ('P001', 'Cerveza Corona 355 ml',   240, 15.50, 11111, 11.00, '2026-12-23 | 240'),
  ('P002', 'Cerveza Victoria 355 ml', 240, 14.00, 11111, 10.00, '2026-12-23 | 240'),
  ('P003', 'Hielo 3 kg',               60, 25.00, 22222, 18.00, '2026-12-23 | 60');

-- Promos de los botones CARTONES: los codigos 111111111111 a 111111111118 son
-- fijos en la interfaz. stock = piezas del producto fk_producto por unidad de
-- promo; costo = precio de venta (int); costo_t = costo de esas piezas.
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES
  ('111111111111', 'Corona 1/2',      12, 180, 11111, 'P001', 132.00),
  ('111111111112', 'Victoria 1/2',    12, 160, 11111, 'P002', 120.00),
  ('111111111113', 'Corona 1/4',       6,  90, 11111, 'P001',  66.00),
  ('111111111114', 'Victoria 1/4',     6,  80, 11111, 'P002',  60.00),
  ('111111111115', 'Mega Corona',     24, 350, 11111, 'P001', 264.00),
  ('111111111116', 'Mega Victoria',   24, 320, 11111, 'P002', 240.00),
  ('111111111117', 'Familiar Corona', 12, 175, 11111, 'P001', 132.00),
  ('111111111118', 'Familiar Victoria', 12, 155, 11111, 'P002', 120.00);

-- Promo anidada: su fk_producto es otra promo (Familiar Corona), asi que
-- 1 combo = 2 x 12 = 24 piezas de P001. Ejercita la cadena de resolverDescuento.
INSERT INTO `promos` (`id_producto`, `nombre`, `stock`, `costo`, `id_proveedor`, `fk_producto`, `costo_t`) VALUES
  ('222222222222', 'Combo 2 Familiar Corona', 2, 330, 11111, '111111111117', 264.00);

-- ---------------------------------------------------------------------------
-- Comprobaciones (solo lectura), para ejecutar despues:
--   SHOW TABLES;
--   DESCRIBE ventas;
--   SELECT id_usuario, Nombre, rol, sec FROM usuario;
--   SELECT id_producto, nombre, stock, costo, id_proveedor FROM productos;
--   SELECT id_producto, nombre, stock, costo, fk_producto FROM promos;
-- ---------------------------------------------------------------------------
