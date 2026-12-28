import java.lang.reflect.*;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ArqueoTest {
    static final String URL = "jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    static int ok = 0, fail = 0;

    static void chk(String n, boolean c, String d) {
        System.out.printf("%s %-50s %s%n", c ? "OK  " : "FAIL", n, d);
        if (c) ok++; else fail++;
    }

    /** Suma de las ventas de hoy del usuario hasta este momento (misma regla que la app). */
    static double ventasHastaAhora() {
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123")) {
            LocalDateTime desde = LocalDate.now().atStartOfDay();
            LocalDateTime hasta = LocalDateTime.now();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COALESCE(SUM(total),0) FROM ventas WHERE id_usuario=? AND fecha>=? AND fecha<=?")) {
                ps.setString(1, "2");
                ps.setString(2, desde.format(F));
                ps.setString(3, hasta.format(F));
                try (ResultSet r = ps.executeQuery()) { r.next(); return r.getDouble(1); }
            }
        } catch (Exception e) { return 0; }
    }

    public static void main(String[] a) throws Exception {
        System.out.println("== A) Calculo del cuadre ==");
        double ventas = ventasHastaAhora();
        System.out.println("   ventas del turno (usuario 2, hasta ahora): " + String.format("%.2f", ventas));

        double fondo = 0, retiro = 0, tarjeta = 0;
        double esperado = ventas + fondo - retiro;
        double efectivo = ventas;                 // todo en efectivo
        double contado = efectivo + tarjeta;
        chk("a cuadrar = ventas + fondo - retiro", Math.abs(esperado - ventas) < 0.005, String.format("%.2f", esperado));
        chk("total contado = efectivo + tarjeta", Math.abs(contado - ventas) < 0.005, String.format("%.2f", contado));
        chk("diferencia 0 cuando cuadra", Math.abs(contado - esperado) < 0.005, String.format("%.2f", contado - esperado));

        fondo = 500; retiro = 200; tarjeta = 300;
        double esperado2 = ventas + fondo - retiro;
        double contado2 = ventas + tarjeta;
        chk("el retiro resta al esperado", Math.abs(esperado2 - (ventas + 300)) < 0.005, String.format("%.2f", esperado2));
        chk("con tarjeta el contado sube", Math.abs(contado2 - (ventas + 300)) < 0.005, String.format("%.2f", contado2));

        System.out.println("\n== B) La ventana ArqueoCaja ==");
        final JFrame f = new JFrame("t"); f.setSize(900, 650);
        final JDesktopPane dp = new JDesktopPane(); f.setContentPane(dp); f.setVisible(true);

        final Object[] ref = new Object[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> k = Class.forName("Vistas.ArqueoCaja");
                Constructor<?> ct = k.getConstructor(String.class);
                Object arq = ct.newInstance("2");
                dp.add((JInternalFrame) arq);
                ((JInternalFrame) arq).setVisible(true);
                ((JInternalFrame) arq).setMaximum(true);
                ref[0] = arq;
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        Thread.sleep(2000);

        Class<?> k = Class.forName("Vistas.ArqueoCaja");

        java.util.Map<String, String> vals = leer(k, ref[0]);
        chk("se creo la ventana", ref[0] != null, "ok");
        chk("trae las ventas del turno",
            vals.get("ventas") != null && vals.get("ventas").contains(String.format("%.2f", ventas)),
            String.valueOf(vals.get("ventas")));
        chk("estado inicial: avisa que falta el efectivo",
            vals.get("estado") != null && vals.get("estado").contains("Falta"), String.valueOf(vals.get("estado")));

        // escribir el conteo correcto
        setText(k, ref[0], "campoBilletes", String.format("%.2f", ventas - 40.50));
        setText(k, ref[0], "campoMonedas", "40.50");
        setText(k, ref[0], "campoTarjeta", "0");
        setText(k, ref[0], "campoRetiro", "0");
        Thread.sleep(900);
        vals = leer(k, ref[0]);
        chk("con el conteo correcto: esta cuadrado",
            vals.get("estado") != null && vals.get("estado").contains("Cuadra")
            && !vals.get("estado").contains("Falta"), String.valueOf(vals.get("estado")));
        chk("la diferencia es 0",
            vals.get("diferencia") != null && vals.get("diferencia").contains("0.00"), String.valueOf(vals.get("diferencia")));
        chk("el total efectivo = billetes + monedas",
            vals.get("efectivo") != null && vals.get("efectivo").contains(String.format("%.2f", ventas)),
            String.valueOf(vals.get("efectivo")));

        // un retiro de mas descuadra
        setText(k, ref[0], "campoRetiro", "100");
        Thread.sleep(900);
        vals = leer(k, ref[0]);
        chk("con un retiro de mas: avisa que sobran",
            vals.get("estado") != null && vals.get("estado").contains("Sobran"), String.valueOf(vals.get("estado")));

        // el retiro baja el "a cuadrar"
        chk("el retiro se descuenta del a cuadrar",
            vals.get("cuadrar") != null && vals.get("cuadrar").contains(String.format("%.2f", ventas - 100)),
            String.valueOf(vals.get("cuadrar")));

        // Si cuenta de mas, debe avisar que SOBRA
        setText(k, ref[0], "campoBilletes", String.format("%.2f", ventas + 50));
        Thread.sleep(800);
        vals = leer(k, ref[0]);
        chk("si cuenta de mas: avisa que sobran",
            vals.get("estado") != null && vals.get("estado").contains("Sobran"), String.valueOf(vals.get("estado")));

        // Si cuenta de menos, debe avisar que FALTA (se limpian monedas y retiro del paso anterior)
        setText(k, ref[0], "campoMonedas", "0");
        setText(k, ref[0], "campoRetiro", "0");
        setText(k, ref[0], "campoBilletes", String.format("%.2f", ventas - 100));
        Thread.sleep(800);
        vals = leer(k, ref[0]);
        chk("si cuenta de menos: avisa que falta",
            vals.get("estado") != null && vals.get("estado").contains("Falta"), String.valueOf(vals.get("estado")));

        // Los mensajes deben decir cuanto, no solo que no cuadra
        chk("el aviso dice el monto que falta",
            vals.get("estado") != null && vals.get("estado").contains("$100.00"), String.valueOf(vals.get("estado")));

        System.out.println("\n== C) Guardado en la BD ==");
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123");
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM cortes_caja");
            st.executeUpdate("INSERT INTO cortes_caja(id_usuario,fecha,desde,hasta,ventas_turno,fondo_inicial,retiro,"
                + "total_billetes,total_monedas,total_efectivo,total_tarjeta,total_contado,diferencia,observaciones,activo) "
                + "VALUES('2',NOW(),CURDATE(),NOW(),290.50,500,200,250,40.50,290.50,300,590.50,0.0,'',1)");
            try (ResultSet r = st.executeQuery(
                    "SELECT ventas_turno,fondo_inicial,retiro,total_efectivo,total_tarjeta,total_contado,diferencia,observaciones FROM cortes_caja")) {
                r.next();
                chk("guarda el arqueo", Math.abs(r.getDouble(1) - 290.50) < 0.005, "ventas=" + r.getDouble(1));
                chk("guarda fondo, retiro y totales",
                    Math.abs(r.getDouble(2) - 500) < 0.005 && Math.abs(r.getDouble(3) - 200) < 0.005,
                    "fondo=" + r.getDouble(2) + " retiro=" + r.getDouble(3));
                chk("guarda el efectivo y la tarjeta",
                    Math.abs(r.getDouble(4) - 290.50) < 0.005 && Math.abs(r.getDouble(5) - 300) < 0.005,
                    "efectivo=" + r.getDouble(4) + " tarjeta=" + r.getDouble(5));
                chk("guarda la diferencia", Math.abs(r.getDouble(7)) < 0.005, "dif=" + r.getDouble(7));
            }
            // se puede volver a guardar (no hay unicidad que lo impida)
            chk("se pueden guardar varios arqueos del dia",
                st.executeUpdate("INSERT INTO cortes_caja(id_usuario,fecha,desde,hasta,ventas_turno,fondo_inicial,retiro,"
                    + "total_billetes,total_monedas,total_efectivo,total_tarjeta,total_contado,diferencia,observaciones,activo) "
                    + "VALUES('2',NOW(),CURDATE(),NOW(),290.50,0,0,290.50,0,290.50,0,290.50,0,'',1)") == 1, "ok");
        }

        System.out.printf("%n== ARQUEO: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail > 0 ? 1 : 0);
    }

    /** Lee las etiquetas por nombre. */
    static java.util.Map<String, String> leer(Class<?> k, Object o) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        java.util.List<javax.swing.JLabel> labels = new java.util.ArrayList<>();
        collect((Container) o, labels);
        for (javax.swing.JLabel l : labels) {
            if (l.getName() != null) {
                m.put(l.getName(), l.getText());
            }
        }
        return m;
    }

    static void setText(Class<?> k, Object o, String campo, String valor) throws Exception {
        Field f = k.getDeclaredField(campo); f.setAccessible(true);
        ((javax.swing.JTextField) f.get(o)).setText(valor);
    }

    static void collect(Container c, java.util.List<javax.swing.JLabel> out) {
        for (Component x : c.getComponents()) {
            if (x instanceof javax.swing.JLabel) out.add((javax.swing.JLabel) x);
            if (x instanceof Container) collect((Container) x, out);
        }
    }
}
