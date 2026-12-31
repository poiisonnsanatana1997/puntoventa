-- ============================================================================
--  PuntoVenta - Usuario de MySQL para la app
--
--  QUE HACE:
--    Crea el usuario con el que la app se conecta a la base y le da solo los
--    4 permisos que necesita (leer, guardar, modificar y borrar). Nada de
--    permisos para crear tablas: eso lo hace esquema_completo.sql, que se
--    corre como root.
--
--  COMO SE USA:
--      mysql -u root -p < crear_usuario_app.sql
--
--  ANTES DE CORRER: poner abajo el nombre de la base y la clave.
--
--  IMPORTANTE: si el usuario ya existe NO se le cambia la clave, para no
--  dejar la app sin conexion sin querer. Para rotarla a mano:
--      ALTER USER 'puntoventa_app'@'localhost' IDENTIFIED BY '<CLAVE>';
-- ============================================================================

-- >>> NOMBRE DE LA BASE DE LA TIENDA <<<
SET @base = 'puntoventa2';

-- >>> CLAVE PARA EL USUARIO DE LA APP <<<
SET @clave = 'PON_AQUI_UNA_CLAVE_FUERTE';

SET @usr = 'puntoventa_app';

-- El usuario se crea para 'localhost' (la app en el mismo PC) y para '%'
-- (por si la app se abre desde otra maquina de la red). Si prefieres que
-- solo entre desde el PC de la tienda, borra el bloque del '%'.
SET @existe_local = (
  SELECT COUNT(*) FROM mysql.user WHERE user = @usr AND host = 'localhost');
SET @existe_porc = (
  SELECT COUNT(*) FROM mysql.user WHERE user = @usr AND host = '%');

-- Si no hay clave puesta, no se crea nada (para no dejar una clave de
-- fabrica funcionando).
SET @clave_ok = IF(@clave = 'PON_AQUI_UNA_CLAVE_FUERTE', 0, 1);

SET @sql = IF(@existe_local = 0 AND @clave_ok = 1,
  CONCAT('CREATE USER ''', @usr, '''@''localhost'' IDENTIFIED BY ''', @clave, ''''),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(@existe_porc = 0 AND @clave_ok = 1,
  CONCAT('CREATE USER ''', @usr, '''@''%'' IDENTIFIED BY ''', @clave, ''''),
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Permisos sobre la base de la tienda
SET @sql = CONCAT('GRANT SELECT, INSERT, UPDATE, DELETE ON ',
  @base, '.* TO ''', @usr, '''@''localhost''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = CONCAT('GRANT SELECT, INSERT, UPDATE, DELETE ON ',
  @base, '.* TO ''', @usr, '''@''%''');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

FLUSH PRIVILEGES;

-- Como quedo:
SELECT IF(@existe_local = 1,
          'El usuario ya existia: NO se toco su clave',
          IF(@clave_ok = 1,
             'Usuario creado con la clave de arriba',
             'NO se creo nada: falta poner la clave')) AS estado,
       @base AS base_de_datos;

-- Comprobaciones:
--   SELECT user, host FROM mysql.user WHERE user = 'puntoventa_app';
--   SHOW GRANTS FOR 'puntoventa_app'@'localhost';
-- ============================================================================
