/*
 * Acceso a datos de los arqueos de caja (tabla cortes_caja).
 *
 * Reglas de negocio que se respetan aqui:
 *
 *   - UN solo arqueo por dia y por usuario. Lo garantiza el indice unico
 *     (id_usuario, dia) de la base; el INSERT usa ON DUPLICATE KEY UPDATE
 *     para que un segundo guardadoActualice el registro en vez de duplicarlo.
 *   - Cada usuario solo ve y modifica el SUYO: todas las consultas van
 *     filtradas por id_usuario.
 */
package Inventario;

import Conexion.conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lectura y escritura de los arqueos de caja.
 */
public class ArqueoRegistro {

    /** Formato de fecha de las columnas datetime de la tabla. */
    public static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Un arqueo guardado. */
    public static class Registro {
        public int id;
        public String idUsuario = "";
        /** Nombre del cajero; solo lo llena listarTodos(). */
        public String nombreUsuario = "";
        public LocalDateTime fecha;
        public LocalDate dia;
        public double ventasTurno;
        public double fondoInicial;
        public double retiro;
        public double billetes;
        public double monedas;
        public double efectivo;
        public double tarjeta;
        public double totalContado;
        public double diferencia;

        /** Texto del estado del cuadre. */
        public String estado() {
            if (Math.abs(diferencia) < 0.005) {
                return "Cuadra";
            }
            return diferencia < 0 ? "Falta" : "Sobran";
        }
    }

    private ArqueoRegistro() {
    }

    /**
     * Arqueo del usuario para el dia indicado.
     *
     * @return el registro o null si todavia no hay arqueo de ese dia.
     */
    public static Registro buscar(String idUsuario, LocalDate dia) throws Exception {
        List<Registro> lista = listar(idUsuario, dia);
        return lista.isEmpty() ? null : lista.get(0);
    }

    /**
     * Arqueos del usuario. Si dia es null se devuelven todos los suyos.
     */
    public static List<Registro> listar(String idUsuario, LocalDate dia) throws Exception {
        List<Registro> lista = new ArrayList<>();
        if (idUsuario == null || idUsuario.trim().isEmpty()) {
            return lista;
        }
        StringBuilder sql = new StringBuilder(
                "SELECT id_corte, id_usuario, fecha, dia, ventas_turno, fondo_inicial, retiro, "
              + "total_billetes, total_monedas, total_efectivo, total_tarjeta, total_contado, "
              + "diferencia FROM cortes_caja WHERE id_usuario = ? AND activo = 1");
        if (dia != null) {
            sql.append(" AND dia = ?");
        }
        sql.append(" ORDER BY dia DESC, fecha DESC");

        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return lista;
            }
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                ps.setString(1, idUsuario.trim());
                if (dia != null) {
                    ps.setString(2, dia.toString());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lista.add(leer(rs));
                    }
                }
            }
        }
        return lista;
    }

    /**
     * Arqueos de uno o de TODOS los usuarios, en un rango de dias.
     *
     * A diferencia de listar(), que siempre es del usuario de la sesion,
     * este metodo existe para el reporte del administrador. Con idUsuario
     * vacio o null devuelve los arqueos de todos los usuarios.
     *
     * @param idUsuario id del usuario; null o vacio = todos
     * @param desde     primer dia (inclusive); null = sin limite
     * @param hasta     ultimo dia (inclusive); null = sin limite
     */
    public static List<Registro> listarTodos(String idUsuario, LocalDate desde, LocalDate hasta)
            throws Exception {
        List<Registro> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT c.id_corte, c.id_usuario, c.fecha, c.dia, c.ventas_turno, c.fondo_inicial, "
              + "c.retiro, c.total_billetes, c.total_monedas, c.total_efectivo, c.total_tarjeta, "
              + "c.total_contado, c.diferencia, COALESCE(u.Nombre, c.id_usuario) AS nombre "
              + "FROM cortes_caja c "
              + "LEFT JOIN usuario u ON u.id_usuario = c.id_usuario "
              + "WHERE c.activo = 1");
        boolean porUsuario = idUsuario != null && !idUsuario.trim().isEmpty();
        if (porUsuario) {
            sql.append(" AND c.id_usuario = ?");
        }
        if (desde != null) {
            sql.append(" AND c.dia >= ?");
        }
        if (hasta != null) {
            sql.append(" AND c.dia <= ?");
        }
        sql.append(" ORDER BY c.dia DESC, c.fecha DESC");

        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return lista;
            }
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                int i = 1;
                if (porUsuario) {
                    ps.setString(i++, idUsuario.trim());
                }
                if (desde != null) {
                    ps.setString(i++, desde.toString());
                }
                if (hasta != null) {
                    ps.setString(i++, hasta.toString());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Registro r = leer(rs);
                        r.nombreUsuario = rs.getString("nombre");
                        lista.add(r);
                    }
                }
            }
        }
        return lista;
    }

    /**
     * Usuarios para el filtro del reporte: id y nombre.
     */
    public static List<String[]> listaUsuarios() throws Exception {
        List<String[]> lista = new ArrayList<>();
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return lista;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_usuario, Nombre FROM usuario ORDER BY Nombre");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new String[]{rs.getString("id_usuario"), rs.getString("Nombre")});
                }
            }
        }
        return lista;
    }

    /**
     * Rol de un usuario ("adm", "cajero", ...). Vacio si no existe.
     */
    public static String rolDe(String idUsuario) throws Exception {
        if (idUsuario == null || idUsuario.trim().isEmpty()) {
            return "";
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return "";
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT rol FROM usuario WHERE id_usuario = ?")) {
                ps.setString(1, idUsuario.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String rol = rs.getString(1);
                        return rol == null ? "" : rol.trim();
                    }
                }
            }
        }
        return "";
    }

    /**
     * Guarda el arqueo. Si ya existe uno de ese dia y usuario lo ACTUALIZA
     * (el indice unico de la base lo garantiza); si no, lo inserta.
     *
     * @return el id_corte del registro guardado.
     */
    public static int guardar(Registro r) throws Exception {
        String sql = "INSERT INTO cortes_caja (id_usuario, fecha, dia, desde, hasta, ventas_turno, "
                + "fondo_inicial, retiro, total_billetes, total_monedas, total_efectivo, "
                + "total_tarjeta, total_contado, diferencia, observaciones, activo) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '', 1) "
                + "ON DUPLICATE KEY UPDATE fecha = VALUES(fecha), desde = VALUES(desde), "
                + "hasta = VALUES(hasta), ventas_turno = VALUES(ventas_turno), "
                + "fondo_inicial = VALUES(fondo_inicial), retiro = VALUES(retiro), "
                + "total_billetes = VALUES(total_billetes), total_monedas = VALUES(total_monedas), "
                + "total_efectivo = VALUES(total_efectivo), total_tarjeta = VALUES(total_tarjeta), "
                + "total_contado = VALUES(total_contado), diferencia = VALUES(diferencia), "
                + "activo = 1";

        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                throw new SQLException("No hay conexion con la base de datos.");
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, r.idUsuario);
                ps.setString(2, r.fecha.format(FORMATO_FECHA));
                ps.setString(3, r.dia.toString());
                ps.setString(4, r.dia.atStartOfDay().format(FORMATO_FECHA));
                ps.setString(5, r.fecha.format(FORMATO_FECHA));
                ps.setDouble(6, r.ventasTurno);
                ps.setDouble(7, r.fondoInicial);
                ps.setDouble(8, r.retiro);
                ps.setDouble(9, r.billetes);
                ps.setDouble(10, r.monedas);
                ps.setDouble(11, r.efectivo);
                ps.setDouble(12, r.tarjeta);
                ps.setDouble(13, r.totalContado);
                ps.setDouble(14, r.diferencia);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_corte FROM cortes_caja WHERE id_usuario = ? AND dia = ?")) {
                ps.setString(1, r.idUsuario);
                ps.setString(2, r.dia.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        r.id = rs.getInt(1);
                        return r.id;
                    }
                }
            }
        }
        throw new SQLException("No se pudo leer el id del arqueo guardado.");
    }

    /**
     * Total vendido por el usuario en el dia indicado, hasta el momento
     * indicado. Las fechas de la tabla ventas son varchar con formato
     * 'yyyy-MM-dd HH:mm:ss', asi que comparar strings equivale a comparar
     * por fecha.
     */
    public static double ventasDelDia(String idUsuario, LocalDate dia, LocalDateTime hasta)
            throws Exception {
        if (idUsuario == null || idUsuario.trim().isEmpty()) {
            return 0d;
        }
        String sql = "SELECT COALESCE(SUM(total), 0) FROM ventas "
                + "WHERE id_usuario = ? AND fecha >= ? AND fecha <= ?";
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return 0d;
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, idUsuario.trim());
                ps.setString(2, dia.atStartOfDay().format(FORMATO_FECHA));
                ps.setString(3, hasta.format(FORMATO_FECHA));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getDouble(1);
                    }
                }
            }
        }
        return 0d;
    }

    private static Registro leer(ResultSet rs) throws Exception {
        Registro r = new Registro();
        r.id = rs.getInt("id_corte");
        r.idUsuario = rs.getString("id_usuario");
        // El driver puede devolver la fecha con decimales ("...:55.0"), asi que
        // se leen como fecha/hora de SQL y no como texto.
        java.sql.Timestamp ts = rs.getTimestamp("fecha");
        r.fecha = ts == null ? null : ts.toLocalDateTime();
        java.sql.Date dia = rs.getDate("dia");
        r.dia = dia == null ? null : dia.toLocalDate();
        r.ventasTurno = rs.getDouble("ventas_turno");
        r.fondoInicial = rs.getDouble("fondo_inicial");
        r.retiro = rs.getDouble("retiro");
        r.billetes = rs.getDouble("total_billetes");
        r.monedas = rs.getDouble("total_monedas");
        r.efectivo = rs.getDouble("total_efectivo");
        r.tarjeta = rs.getDouble("total_tarjeta");
        r.totalContado = rs.getDouble("total_contado");
        r.diferencia = rs.getDouble("diferencia");
        return r;
    }

    /**
     * Indica si la tabla tiene la columna 'dia' y el indice unico por
     * (id_usuario, dia). Si faltan, el guardado no podria garantizar que
     * haya un solo arqueo por dia y usuario.
     */
    public static boolean esquemaCompleto() {
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return false;
            }
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT 1 FROM information_schema.COLUMNS "
                       + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja' "
                       + "AND COLUMN_NAME = 'dia'")) {
                if (!rs.next()) {
                    return false;
                }
            }
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT 1 FROM information_schema.STATISTICS "
                       + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cortes_caja' "
                       + "AND COLUMN_NAME = 'dia' AND NON_UNIQUE = 0")) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
