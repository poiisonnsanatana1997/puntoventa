import java.sql.*;
import java.lang.reflect.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class CorteTest {
    static final String URL="jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-46s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    /** Replica la query nueva de corte. */
    static Object[][] consultar(String fecha, String usuario) throws Exception {
        StringBuilder sql = new StringBuilder(
            "SELECT v.fecha, v.id_usuario, v.cantidad, v.total, v.folio, "
            + "COALESCE(p.nombre, pr.nombre, v.codigo) AS nombre_producto, "
            + "COALESCE(p.costo_t, pr.costo_t, 0) AS costo_unitario "
            + "FROM ventas v LEFT JOIN productos p ON v.codigo = p.id_producto "
            + "LEFT JOIN promos pr ON v.codigo = pr.id_producto "
            + "WHERE DATE(v.fecha) = ?");
        java.util.List<String> ps = new java.util.ArrayList<>();
        ps.add(fecha);
        if (usuario != null && !usuario.trim().isEmpty()) { sql.append(" AND v.id_usuario = ?"); ps.add(usuario.trim()); }
        sql.append(" ORDER BY v.fecha DESC, v.folio DESC");
        java.util.List<Object[]> out = new java.util.ArrayList<>();
        try (Connection c = DriverManager.getConnection(URL,"puntoventa_app","puntoventa_dev_123");
             PreparedStatement p = c.prepareStatement(sql.toString())) {
            for (int i=0;i<ps.size();i++) p.setString(i+1,ps.get(i));
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    out.add(new Object[]{r.getString("fecha"), r.getString("id_usuario"),
                        r.getString("nombre_producto"), r.getString("cantidad"),
                        r.getString("total"), r.getString("folio"),
                        r.getDouble("costo_unitario"), r.getString("folio")});
                }
            }
        }
        return out.toArray(new Object[0][]);
    }

    public static void main(String[] a) throws Exception {
        System.out.println("== Corte: query con filtro de usuario opcional ==");
        Object[][] u1 = consultar("2026-12-23","1");
        Object[][] u2 = consultar("2026-12-23","2");
        Object[][] todos = consultar("2026-12-23",null);
        chk("usuario 1 -> 9 lineas", u1.length==9, u1.length+" lineas");
        chk("usuario 2 -> 3 lineas", u2.length==3, u2.length+" lineas");
        chk("sin filtro -> 12 lineas (ambos)", todos.length==12, todos.length+" lineas");
        chk("sin filtro incluye los dos usuarios", todos.length==u1.length+u2.length, "");

        System.out.println("\n== Corte: orden por fecha descendente ==");
        boolean desc = true;
        for (int i=1;i<todos.length;i++) {
            if (((String)todos[i-1][0]).compareTo((String)todos[i][0]) < 0) desc = false;
        }
        chk("mas reciente primero", desc, "primera="+todos[0][0]+" ultima="+todos[todos.length-1][0]);

        System.out.println("\n== Corte: agrupar por producto ==");
        // agrupar por producto+usuario
        java.util.Map<String,Object[]> g = new java.util.LinkedHashMap<>();
        for (Object[] f : todos) {
            String k = f[1]+"|"+f[2];
            Object[] ex = g.get(k);
            if (ex==null) g.put(k, new Object[]{f[0],f[1],f[2],f[3],f[4],f[5],f[6],f[7]});
            else { ex[3] = String.valueOf(Double.parseDouble((String)ex[3])+Double.parseDouble((String)f[3]));
                   ex[4] = String.valueOf(Double.parseDouble((String)ex[4])+Double.parseDouble((String)f[4]));
                   ex[7] = ex[7]+", "+f[5]; }
        }
        chk("agrupado reduce las filas", g.size() < todos.length, g.size()+" filas de "+todos.length);
        boolean sumaOk = true;
        for (Object[] f : g.values()) {
            double cant = 0, imp = 0;
            for (Object[] o : todos) {
                if (o[1].equals(f[1]) && o[2].equals(f[2])) { cant += Double.parseDouble((String)o[3]); imp += Double.parseDouble((String)o[4]); }
            }
            if (Math.abs(cant-Double.parseDouble((String)f[3]))>0.01) sumaOk=false;
            if (Math.abs(imp-Double.parseDouble((String)f[4]))>0.01) sumaOk=false;
        }
        chk("cantidades e importes sumados bien", sumaOk, "");
        int gruposConVarias = 0, gruposConLista = 0;
        for (Object[] f : g.values()) {
            int n = ((String)f[7]).split(", ").length;
            if (n > 1) { gruposConVarias++; if (((String)f[7]).contains(",")) gruposConLista++; }
        }
        chk("los grupos con varias ventas acumulan la lista de folios",
            gruposConVarias == gruposConLista && gruposConVarias > 0,
            gruposConLista + "/" + gruposConVarias + " grupos con lista");

        System.out.println("\n== Corte: totales ==");
        double total=0, costo=0;
        for (Object[] f : todos) { total += Double.parseDouble((String)f[4]); costo += Double.parseDouble((String)f[3])*(Double)f[6]; }
        // el total esperado se calcula directo de la BD
        double esperado = 0;
        try (Connection c = DriverManager.getConnection(URL,"puntoventa_app","puntoventa_dev_123");
             Statement st = c.createStatement();
             ResultSet r = st.executeQuery("SELECT SUM(total) FROM ventas WHERE DATE(fecha)='2026-12-23'")) {
            if (r.next()) esperado = r.getDouble(1);
        }
        chk("total = suma de importes (contra la BD)", Math.abs(total-esperado)<0.01,
            String.format("app=%.2f bd=%.2f", total, esperado));
        chk("utilidad = total - costo", total-costo > 0, String.format("utilidad=%.2f", total-costo));

        System.out.printf("%n== CORTE: %d OK / %d FAIL ==%n", ok, fail);
        if (fail>0) System.exit(1);
    }
}
