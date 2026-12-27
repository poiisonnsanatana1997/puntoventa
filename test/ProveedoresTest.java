import java.sql.*;
import javax.swing.*;
import java.awt.*;
import java.lang.reflect.*;

public class ProveedoresTest {
    static final String URL="jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-48s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    public static void main(String[] a) throws Exception {
        System.out.println("== Tabla proveedores ==");
        try (Connection c = DriverManager.getConnection(URL,"puntoventa_app","puntoventa_dev_123");
             Statement st = c.createStatement()) {

            // 1) Los proveedores migrados existen y estan activos
            try (ResultSet r = st.executeQuery("SELECT COUNT(*) FROM proveedores WHERE activo=1")) {
                r.next(); chk("2 proveedores migrados y activos", r.getInt(1)==2, r.getInt(1)+" proveedores");
            }
            // 2) Todo producto/promo tiene proveedor existente (FK)
            try (ResultSet r = st.executeQuery(
                "SELECT COUNT(*) FROM productos p LEFT JOIN proveedores v ON v.id_proveedor=p.id_proveedor WHERE v.id_proveedor IS NULL")) {
                r.next(); chk("todo producto tiene proveedor valido", r.getInt(1)==0, r.getInt(1)+" huerfanos");
            }
            // 3) FKs aplicadas
            try (ResultSet r = st.executeQuery(
                "SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS WHERE CONSTRAINT_SCHEMA='puntoventa_folio'")) {
                r.next(); chk("2 FKs (productos y promos)", r.getInt(1)==2, r.getInt(1)+" FKs");
            }
            // 4) Borrado logico: se puede dar de baja
            st.executeUpdate("INSERT INTO proveedores(id_proveedor,nombre,activo) VALUES (99999,'Temporal',1)");
            st.executeUpdate("UPDATE proveedores SET activo=0 WHERE id_proveedor=99999");
            try (ResultSet r = st.executeQuery("SELECT activo FROM proveedores WHERE id_proveedor=99999")) {
                r.next(); chk("el borrado es logico (activo=0, la fila sigue)", r.getInt(1)==0, "activo="+r.getInt(1));
            }
            st.executeUpdate("DELETE FROM proveedores WHERE id_proveedor=99999");
        }

        System.out.println("\n== Ventana Proveedores ==");
        final JFrame f = new JFrame("t"); f.setSize(600,400);
        final JDesktopPane dp = new JDesktopPane(); f.setContentPane(dp); f.setVisible(true);

        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> k = Class.forName("Vistas.Proveedores");
                Object prov = k.getDeclaredConstructor().newInstance();
                dp.add((JInternalFrame) prov);
                ((JInternalFrame) prov).setVisible(true);
                ((JInternalFrame) prov).setMaximum(true);
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        Thread.sleep(2000);

        Class<?> k = Class.forName("Vistas.Proveedores");
        JTable tabla = (JTable) find((Container) dp.getAllFrames()[0], JTable.class)[0];
        javax.swing.table.DefaultTableModel m = (javax.swing.table.DefaultTableModel) tabla.getModel();
        chk("la ventana se creo", dp.getAllFrames().length>0, dp.getAllFrames().length+" frame(s)");
        chk("7 columnas", m.getColumnCount()==7, m.getColumnCount()+" cols");
        chk("encabezados correctos", "Id".equals(m.getColumnName(0)) && "Nombre".equals(m.getColumnName(1))
            && "Activo".equals(m.getColumnName(6)), java.util.Arrays.toString(
            new String[]{m.getColumnName(0),m.getColumnName(1),m.getColumnName(6)}));
        chk("lista los proveedores migrados", m.getRowCount()==2, m.getRowCount()+" filas");

        // combo de proveedores
        @SuppressWarnings("unchecked")
        JComboBox<String> combo = (JComboBox<String>) Vistas.Proveedores.comboProveedores();
        chk("el combo lista los proveedores activos", combo.getItemCount()==3, combo.getItemCount()+" items (incluye el vacio)");
        chk("el combo permite elegir", Vistas.Proveedores.idDeCombo(combo) == 0, "vacio -> 0");
        combo.setSelectedIndex(1);
        int idElegido = Vistas.Proveedores.idDeCombo(combo);
        chk("el combo devuelve el id", idElegido == 11111 || idElegido == 22222, "id="+idElegido);
        chk("nombreDeId devuelve el nombre", !Vistas.Proveedores.nombreDeId(idElegido).equals(String.valueOf(idElegido)),
            Vistas.Proveedores.nombreDeId(idElegido));

        System.out.printf("%n== PROVEEDORES: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail>0?1:0);
    }
    static <T> T[] find(Container c, Class<T> t){ java.util.List<T> o=new java.util.ArrayList<>(); for(Component x:c.getComponents()){ if(t.isInstance(x)) o.add(t.cast(x)); if(x instanceof Container) o.addAll(java.util.Arrays.asList(find((Container)x,t)));} return o.toArray((T[])java.lang.reflect.Array.newInstance(t,o.size())); }
}
