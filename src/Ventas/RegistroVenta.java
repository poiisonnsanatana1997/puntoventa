package Ventas;

import Conexion.conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Guarda una venta completa (todas sus líneas y el descuento de stock) en una sola
 * transacción: o se guarda todo o no se guarda nada.
 */
public class RegistroVenta {

    /** Límite de saltos al seguir la cadena promo -> promo -> producto (evita ciclos). */
    private static final int MAX_CADENA_PROMOS = 20;

    /** Una línea del carrito. */
    public static class Linea {
        final String codigo;
        final int cantidad;
        final String subtotal;

        public Linea(String codigo, int cantidad, String subtotal) {
            this.codigo = codigo;
            this.cantidad = cantidad;
            this.subtotal = subtotal;
        }
    }

    /** Producto de la tabla productos al que se le descuenta el stock, y cuántas piezas. */
    private static class Descuento {
        final String idProducto;
        final int piezas;

        Descuento(String idProducto, int piezas) {
            this.idProducto = idProducto;
            this.piezas = piezas;
        }
    }

    /**
     * Registra la venta. Si cualquier línea falla, hace rollback y lanza la excepción;
     * en ese caso no queda nada guardado.
     */
    public void registrar(String usuario, List<Linea> lineas) throws SQLException {
        String fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                throw new SQLException("No hay conexión con la base de datos.");
            }
            con.setAutoCommit(false);
            try (PreparedStatement insVenta = con.prepareStatement(
                         "INSERT INTO ventas(fecha,id_usuario,total,codigo,cantidad) VALUES(?,?,?,?,?)");
                 PreparedStatement updStock = con.prepareStatement(
                         "UPDATE productos SET stock = stock - ? WHERE id_producto = ?")) {

                for (Linea linea : lineas) {
                    Descuento d = resolverDescuento(con, linea);

                    insVenta.setString(1, fecha);
                    insVenta.setString(2, usuario);
                    insVenta.setString(3, linea.subtotal);
                    insVenta.setString(4, linea.codigo);
                    insVenta.setInt(5, linea.cantidad);
                    insVenta.executeUpdate();

                    updStock.setInt(1, d.piezas);
                    updStock.setString(2, d.idProducto);
                    updStock.executeUpdate();
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Si el código es de productos se descuenta directo; si es una promo, se descuenta
     * cantidad * piezas de cada promo de la cadena del producto final al que apunta.
     * Si no se encuentra el producto, la venta se cancela.
     */
    private Descuento resolverDescuento(Connection con, Linea linea) throws SQLException {
        if (existeProducto(con, linea.codigo)) {
            return new Descuento(linea.codigo, linea.cantidad);
        }

        String destino;
        int piezas;
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT fk_producto, stock FROM promos WHERE id_producto = ?")) {
            ps.setString(1, linea.codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("El producto '" + linea.codigo
                            + "' no existe en productos ni en promos.");
                }
                destino = rs.getString("fk_producto");
                piezas = linea.cantidad * rs.getInt("stock");
            }
        }

        // Promo anidada (ej. caja de 2 paquetes de 6): se multiplica por las piezas de cada nivel.
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT fk_producto, stock FROM promos WHERE id_producto = ?")) {
            for (int saltos = 0; ; saltos++) {
                if (saltos >= MAX_CADENA_PROMOS) {
                    throw new SQLException("La promo '" + linea.codigo
                            + "' forma un ciclo o una cadena demasiado larga de promos.");
                }
                ps.setString(1, destino);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        break;
                    }
                    destino = rs.getString("fk_producto");
                    piezas = Math.multiplyExact(piezas, rs.getInt("stock"));
                }
            }
        }

        if (!existeProducto(con, destino)) {
            throw new SQLException("La promo '" + linea.codigo + "' apunta al producto '"
                    + destino + "', que no existe.");
        }
        return new Descuento(destino, piezas);
    }

    private boolean existeProducto(Connection con, String id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM productos WHERE id_producto = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
