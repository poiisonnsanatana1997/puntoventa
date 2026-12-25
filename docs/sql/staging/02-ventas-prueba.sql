-- ============================================================================
--  PuntoVenta - Ventas de prueba para STAGING
--
--  21 ventas repartidas en 3 dias (21, 22 y 23 dic 2026), 2 usuarios, con
--  productos y promos. Incluye un folio con 2 lineas para ejercitar la
--  reimpresion de folios con varias lineas.
--
--  Requisitos: ejecutar antes 01-esquema-y-datos.sql
--
--  Uso:
--      mysql --default-character-set=utf8mb4 -u root -p < 02-ventas-prueba.sql
-- ============================================================================

SET NAMES utf8mb4;
USE `puntoventa_folio`;

-- Limpia ventas previas para que el script sea re-ejecutable
DELETE FROM `ventas`;

INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 09:15:00','1','31.00','P001',2,'V-20261223-091500');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 09:16:30','1','46.50','P001',3,'V-20261223-091630');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 09:40:00','1','14.00','P002',1,'V-20261223-094000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 11:20:15','1','15.50','P001',1,'V-20261223-112015');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 13:05:40','1','180.00','111111111111',1,'V-20261223-130540');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 16:30:00','1','50.00','P003',2,'V-20261223-163000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 10:00:00','2','28.00','P002',2,'V-20261223-100000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 10:02:10','2','14.00','P002',1,'V-20261223-100210');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 15:45:00','2','90.00','111111111113',1,'V-20261223-154500');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-22 08:30:00','1','62.00','P001',4,'V-20261222-083000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-22 08:31:20','1','31.00','P001',2,'V-20261222-083120');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-22 12:00:00','1','25.00','P003',1,'V-20261222-120000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-22 18:20:45','1','350.00','111111111115',1,'V-20261222-182045');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-22 09:10:00','2','42.00','P002',3,'V-20261222-091000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-21 10:00:00','1','93.00','P001',6,'V-20261221-100000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-21 14:30:00','1','330.00','222222222222',1,'V-20261221-143000');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 22:55:07','1','15.5','P001',1,'V-20261223-225507');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 22:56:17','1','28.0','P002',2,'V-20261223-225617');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-23 22:57:08','1','15.5','P001',1,'V-20261223-225708');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-25 19:47:55','1','31.0','P001',2,'V-20261225-194755');
INSERT INTO `ventas` (`fecha`, `id_usuario`, `total`, `codigo`, `cantidad`, `folio`) VALUES ('2026-12-25 19:47:55','1','28.0','P002',2,'V-20261225-194755');

-- ---------------------------------------------------------------------------
-- Que cubre este juego de datos
--
--   * Folio con 2 lineas: V-20261225-194755 (ejercita la reimpresion)
--   * Ventas del mismo producto/usuario/dia a distintas horas: sirven para
--     ver la diferencia entre el modo individual y el agrupado del reporte
--     de inventario.
--   * Promos simples (111111111111, 111111111113, 111111111115) y una promo
--     anidada (222222222222).
--
-- Consultas utiles para probar:
--   SELECT folio, COUNT(*) lineas, SUM(total) FROM ventas GROUP BY folio;
--   SELECT DATE(fecha) dia, COUNT(*) FROM ventas GROUP BY DATE(fecha);
--
--   Reporte de inventario, rango 2026-12-21..2026-12-23:
--     modo individual (sin marcar "R") -> 21 filas
--     modo agrupado  (marcando "R")    ->  12 filas
-- ---------------------------------------------------------------------------
