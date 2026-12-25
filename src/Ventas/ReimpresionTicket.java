package Ventas;

import Conexion.conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Reconstruye una venta a partir de su folio para poder reimprimir su ticket.
 *
 * La tabla ventas guarda UNA FILA POR LINEA de la venta, no una fila por venta,
 * asi que un folio puede agrupar varias filas. El ticket de venta se reimprime
 * con Ventas.ticket, de modo que sale identico al original salvo por la leyenda
 * de reimpresion.
 *
 * La busqueda es por folio parcial: LIKE %texto% (el collation
 * utf8mb4_general_ci la hace case-insensitive) y devuelve los folios candidatos
 * para que el usuario elija uno exacto antes de imprimir.
 */
public class ReimpresionTicket {

    /** Formato con el que ventas.fecha guarda la fecha y hora de la venta. */
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Una linea de la venta, tal como la necesita el ticket. */
    public static class Linea {
        public final String codigo;
        public final String nombre;
        public final int cantidad;
        public final double subtotal;

        Linea(String codigo, String nombre, int cantidad, double subtotal) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.cantidad = cantidad;
            this.subtotal = subtotal;
        }
    }

    /** Una venta completa reconstruida desde su folio. */
    public static class Venta {
        public final String folio;
        public final LocalDateTime fechaHora;
        public final String idUsuario;
        public final List<Linea> lineas;
        public final double total;

        Venta(String folio, LocalDateTime fechaHora, String idUsuario, List<Linea> lineas) {
            this.folio = folio;
            this.fechaHora = fechaHora;
            this.idUsuario = idUsuario;
            this.lineas = lineas;
            double suma = 0d;
            for (Linea l : lineas) {
                suma += l.subtotal;
            }
            this.total = suma;
        }

        /** Matriz que espera Ventas.ticket: [0]=nombre [1]=subtotal [2]=cantidad. */
        public String[][] aProticket() {
            String[][] pro = new String[lineas.size()][3];
            for (int i = 0; i < lineas.size(); i++) {
                Linea l = lineas.get(i);
                pro[i][0] = l.nombre;
                pro[i][1] = String.valueOf(l.subtotal);
                pro[i][2] = String.valueOf(l.cantidad);
            }
            return pro;
        }
    }

    /** Un folio candidato en la lista de busqueda. */
    public static class Candidato {
        public final String folio;
        public final String fecha;
        public final int lineas;
        public final double total;

        Candidato(String folio, String fecha, int lineas, double total) {
            this.folio = folio;
            this.fecha = fecha;
            this.lineas = lineas;
            this.total = total;
        }

        @Override
        public String toString() {
            return folio + "   " + fecha + "   " + lineas + " linea(s)   $" + String.format("%.2f", total);
        }
    }

    /**
     * Folios que coinciden parcialmente con el texto buscado.
     *
     * @param texto folio completo o parcial; vacio devuelve los mas recientes.
     * @return lista de candidatos, del mas reciente al mas antiguo.
     */
    public static List<Candidato> buscar(String texto) throws SQLException {
        String sql = "SELECT v.folio, MIN(v.fecha) AS fecha, COUNT(*) AS lineas, SUM(v.total) AS total "
                + "FROM ventas v "
                + (texto != null && !texto.trim().isEmpty() ? "WHERE v.folio LIKE ? " : "")
                + "GROUP BY v.folio ORDER BY MIN(v.fecha) DESC, v.folio DESC";
        List<Candidato> out = new ArrayList<>();
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                throw new SQLException("No se pudo conectar a la base de datos.");
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if (texto != null && !texto.trim().isEmpty()) {
                    ps.setString(1, "%" + texto.trim() + "%");
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        out.add(new Candidato(
                                rs.getString("folio"),
                                rs.getString("fecha"),
                                rs.getInt("lineas"),
                                rs.getDouble("total")));
                    }
                }
            }
        }
        return out;
    }

    /**
     * Reconstruye la venta de un folio exacto.
     *
     * El nombre del producto se resuelve con COALESCE porque el codigo puede
     * estar en productos o en promos.
     *
     * @return la venta, o null si el folio no existe.
     */
    public static Venta cargar(String folio) throws SQLException {
        if (folio == null || folio.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT v.fecha, v.id_usuario, v.codigo, v.cantidad, v.total, v.folio, "
                + "COALESCE(p.nombre, pr.nombre, v.codigo) AS nombre "
                + "FROM ventas v "
                + "LEFT JOIN productos p ON v.codigo = p.id_producto "
                + "LEFT JOIN promos pr ON v.codigo = pr.id_producto "
                + "WHERE v.folio = ?";
        List<Linea> lineas = new ArrayList<>();
        String fecha = null;
        String idUsuario = null;
        String folioReal = null;
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                throw new SQLException("No se pudo conectar a la base de datos.");
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, folio.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (fecha == null) {
                            fecha = rs.getString("fecha");
                            idUsuario = rs.getString("id_usuario");
                            folioReal = rs.getString("folio");
                        }
                        lineas.add(new Linea(
                                rs.getString("codigo"),
                                rs.getString("nombre"),
                                rs.getInt("cantidad"),
                                parseDouble(rs.getString("total"))));
                    }
                }
            }
        }
        if (lineas.isEmpty()) {
            return null;
        }
        return new Venta(folioReal, parseFecha(fecha), idUsuario, lineas);
    }

    /**
     * Imprime el ticket de la venta con la leyenda de reimpresion.
     *
     * @return true si se abrio el dialogo de impresion.
     */
    public static boolean reimprimir(Venta venta, String leyenda) {
        if (venta == null) {
            return false;
        }
        String[][] pro = venta.aProticket();
        ticket t = new ticket();
        t.imprimir(pro, pro.length, (float) venta.total, venta.folio, venta.fechaHora, leyenda);
        return true;
    }

    private static double parseDouble(String valor) {
        if (valor == null) {
            return 0d;
        }
        try {
            return Double.parseDouble(valor.replace("$", "").replace(",", "").trim());
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    private static LocalDateTime parseFecha(String fecha) {
        if (fecha == null || fecha.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(fecha.trim(), FORMATO_FECHA);
        } catch (Exception e) {
            return null;
        }
    }
}
