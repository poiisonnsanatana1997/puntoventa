import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.*;
import java.util.Calendar;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CorteGuiTest {
    static final String URL="jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-44s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    public static void main(String[] a) throws Exception {
        System.out.println("== Corte: la GUI completa (Buscar) ==");
        final JFrame f = new JFrame("t"); f.setSize(400,300);
        final JDesktopPane dp = new JDesktopPane(); f.setContentPane(dp); f.setVisible(true);

        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> k = Class.forName("Vistas.corte");
                Object corte = k.getDeclaredConstructor().newInstance();
                dp.add((JInternalFrame) corte);
                ((JInternalFrame) corte).setVisible(true);
                k.getMethod("setUsuario", String.class).invoke(corte, "1");
                // poner la fecha en 2026-12-23 (donde estan los datos de prueba)
                Field fPrim = k.getDeclaredField("Primero"); fPrim.setAccessible(true);
                com.toedter.calendar.JDateChooser ch = (com.toedter.calendar.JDateChooser) fPrim.get(corte);
                Calendar cal = Calendar.getInstance();
                cal.clear(); cal.set(2026, Calendar.DECEMBER, 23);
                ch.setDate(cal.getTime());
                // el corte ahora es por periodo: fijar tambien el fin


                // pulsar Buscar
                JButton[] btn = find((Container) corte, JButton.class);
                for (JButton b : btn) if ("Buscar".equals(b.getText())) { b.doClick(); break; }
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        Thread.sleep(2500);

        // inspeccionar
        Class<?> k = Class.forName("Vistas.corte");
        // obtener la instancia via el desktop pane
        JInternalFrame corte = null;
        for (JInternalFrame jf : dp.getAllFrames()) if (jf.getClass().getName().equals("Vistas.corte")) corte = jf;
        chk("el corte se creo", corte != null, corte!=null?"ok":"null");
        if (corte == null) { System.exit(1); }

        JTable tabla = (JTable) find((Container) corte, JTable.class)[0];
        DefaultTableModel m = (DefaultTableModel) tabla.getModel();
        chk("6 columnas", m.getColumnCount()==6, m.getColumnCount()+" cols");
        chk("encabezados correctos",
            "Fecha".equals(m.getColumnName(0)) && "Usuario".equals(m.getColumnName(1))
            && "Producto".equals(m.getColumnName(2)) && "Cantidad".equals(m.getColumnName(3))
            && "Importe".equals(m.getColumnName(4)) && "Folio".equals(m.getColumnName(5)),
            java.util.Arrays.toString(new String[]{m.getColumnName(0),m.getColumnName(1),m.getColumnName(2)}));
        chk("9 filas (usuario 1, 23 dic)", m.getRowCount()==9, m.getRowCount()+" filas");
        chk("importe con formato de moneda", String.valueOf(m.getValueAt(0,4)).startsWith("$"), String.valueOf(m.getValueAt(0,4)));
        chk("la fecha incluye la hora", String.valueOf(m.getValueAt(0,0)).length()>10, String.valueOf(m.getValueAt(0,0)));
        chk("el folio esta en la ultima columna", String.valueOf(m.getValueAt(0,5)).startsWith("V-"), String.valueOf(m.getValueAt(0,5)));

        JLabel[] labels = find((Container) corte, JLabel.class);
        String totalTxt=null, utilTxt=null;
        for (JLabel l : labels) {
            
        }
        // el total y la utilidad son los JLabel de valor
        java.util.List<JLabel> vals = new ArrayList<>();
        for (JLabel l : labels) if (l.getText().matches("\\$[0-9,]+\\.\\d{2}")) vals.add(l);
        chk("Total y Utilidad con formato $", vals.size()==2,
            vals.size()+" valores: " + vals.stream().map(l->l.getText()).collect(java.util.stream.Collectors.toList()));
        boolean conTotal = vals.stream().anyMatch(l -> !l.getText().equals("$0.00"));
        chk("el total se calculo", conTotal, vals.stream().map(l->l.getText()).collect(java.util.stream.Collectors.toList()).toString());

        System.out.printf("%n== CORTE GUI: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail>0?1:0);
    }
    static <T> T[] find(Container c, Class<T> tipo) {
        List<T> out = new ArrayList<>();
        for (Component comp : c.getComponents()) {
            if (tipo.isInstance(comp)) out.add(tipo.cast(comp));
            if (comp instanceof Container) out.addAll(Arrays.asList(find((Container) comp, tipo)));
        }
        return out.toArray((T[]) java.lang.reflect.Array.newInstance(tipo, out.size()));
    }
}
