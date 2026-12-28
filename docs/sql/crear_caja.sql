-- ============================================================================
--  PuntoVenta - Arqueo de caja (corte de caja chica)
--
--  Registro del conteo de efectivo por tipo (billetes y monedas), el total
--  con tarjeta de credito, el fondo inicial, el retiro de efectivo y el
--  resultado de cuadrar contra las ventas del turno.
--
--  El turno es el dia natural en que se hace el arqueo, del usuario que
--  tiene la sesion iniciada: desde las 00:00:00 de hoy hasta el momento
--  del conteo.
--
--  El conteo es por TOTALES (no por denominacion): total de billetes y
--  total de monedas. El efectivo contado es la suma de los dos.
--
--  NO se agrega medio de pago a la tabla ventas: el cuadre se hace contra
--  el total vendido del turno.
--
--  IMPORTANTE: guardar en UTF-8 y ejecutar con
--      mysql --default-character-set=utf8mb4 -u root -p < crear_caja.sql
--
--  Este script es idempotente.
-- ============================================================================

SET NAMES utf8mb4;

USE `puntoventa_folio`;

-- ---------------------------------------------------------------------------
-- 1) Tabla de arqueos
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
  `activo`         tinyint(1)   NOT NULL DEFAULT 1,
  PRIMARY KEY (`id_corte`),
  KEY `idx_cortes_caja_usuario_fecha` (`id_usuario`, `fecha`),
  KEY `idx_cortes_caja_activo` (`activo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------------------------------------------------------------------------
-- 2) Indices de apoyo para el turno
--
--    ventas.fecha es varchar con formato 'yyyy-MM-dd HH:mm:ss', asi que la
--    comparacion de strings en ese formato equivale a comparar por fecha.
-- ---------------------------------------------------------------------------
CREATE INDEX `idx_ventas_usuario_fecha` ON `ventas` (`id_usuario`, `fecha`);

-- ---------------------------------------------------------------------------
-- Comprobaciones
--   SELECT * FROM cortes_caja ORDER BY fecha DESC;
--   SELECT id_usuario, SUM(total) FROM ventas
--     WHERE fecha >= CURDATE() GROUP BY id_usuario;
-- ---------------------------------------------------------------------------
