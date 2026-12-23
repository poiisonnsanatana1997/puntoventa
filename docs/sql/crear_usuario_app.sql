-- Dedicated least-privilege MySQL user for PuntoVenta.
-- Run as root on the MySQL server. Replace the placeholders with strong passwords.
-- If cash registers connect from other machines, change 'localhost' to their host/IP (or a subnet like '192.168.1.%').

CREATE USER 'puntoventa_app'@'localhost' IDENTIFIED BY '<contraseña fuerte>';
GRANT SELECT, INSERT, UPDATE, DELETE ON puntoventa.* TO 'puntoventa_app'@'localhost';
FLUSH PRIVILEGES;

-- Rotate root: its old password (123456789) is exposed in previously distributed JARs.
ALTER USER 'root'@'localhost' IDENTIFIED BY '<nueva contraseña root>';
