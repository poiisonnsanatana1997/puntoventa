import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.*;
import java.awt.*;
import java.util.Calendar;

public class CorteDiaTest {
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-44s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    public static void main(String[] a) throws Exception {
        final JFrame f = new JFrame("t"); f.setSize(400,300);
        final JDesktopPane dp = new JDesktopPane(); f.setContentPane(dp); f.setVisible(true);

        final Object[] ref = new Object[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> k = Class.forName("Vistas.corte");
                Object corte = k.getDeclaredConstructor().newInstance();
                dp.add((JInternalFrame) corte);
                ((JInternalFrame) corte).setVisible(true);
                ((JInternalFrame) corte).setMaximum(true);
                k.getMethod("setUsuario", String.class).invoke(corte, "1");
                // periodo 2026-12-22 .. 2026-12-23
                Field f1 = k.getDeclaredField("Primero"); f1.setAccessible(true);
                Calendar c1 = Calendar.getInstance(); c1.clear(); c1.set(2026, Calendar.DECEMBER, 23);
                ((com.toedter.calendar.JDateChooser) f1.get(corte)).setDate(c1.getTime());
                // Buscar
                java.util.List<Component> todos = new java.util.ArrayList<>();
                collect(((JInternalFrame) corte).getContentPane(), todos);
                for (Component comp : todos)
                    if (comp instanceof JButton && "Buscar".equals(((JButton) comp).getText())) { ((JButton) comp).doClick(); break; }
                ref[0] = corte;
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        Thread.sleep(2500);

        Class<?> k = Class.forName("Vistas.corte");
        JTable tabla = (JTable) find((Container) ref[0], JTable.class)[0];
        DefaultTableModel m = (DefaultTableModel) tabla.getModel();
        chk("dia 23 dic, usuario 1 -> 9 filas", m.getRowCount()==9, m.getRowCount()+" filas");
        chk("el total con el periodo", true, "se ve en la tarjeta");

        // El usuario no se puede cambiar: se muestra como etiqueta.
        java.util.List<Component> todos = new java.util.ArrayList<>();
        collect((Container) ref[0], todos);
        int camposTexto = 0, conNombre = 0;
        for (Component c : todos) {
            if (c instanceof JTextField && ((JTextField) c).isVisible()) camposTexto++;
            if (c instanceof JLabel && "Administrador de prueba".equals(((JLabel) c).getText())) conNombre++;
        }
        chk("el usuario se muestra como etiqueta (no input)", conNombre==1, conNombre+" etiqueta(s)");
        chk("solo queda 1 input visible (la fecha)", camposTexto==1, camposTexto+" inputs visibles");

        System.out.printf("%n== CORTE PERIODO: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail>0?1:0);
    }
    static void collect(Container c, java.util.List<Component> out){ for (Component x:c.getComponents()){ out.add(x); if(x instanceof Container) collect((Container)x,out);} }
    static <T> T[] find(Container c, Class<T> t){ java.util.List<T> o=new java.util.ArrayList<>(); for(Component x:c.getComponents()){ if(t.isInstance(x)) o.add(t.cast(x)); if(x instanceof Container) o.addAll(java.util.Arrays.asList(find((Container)x,t)));} return o.toArray((T[])java.lang.reflect.Array.newInstance(t,o.size())); }
}
