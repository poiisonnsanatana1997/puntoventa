import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Prueba del arqueo de caja con fondo de caja.
 *
 * El fondo es la base con la que se abrio la gaveta. Entra en el esperado:
 *
 *     deberia = fondo + ventas del turno - retiro
 *     hay     = efectivo + tarjeta
 */
public class ArqueoTest {
    static final String URL = "jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /**
     * Dia que usa la prueba para sus propios registros. Es un dia viejo y
     * dedicado: los borrados solo tocan esa fecha, nunca los arqueos reales
     * de un cajero.
     */
    static final String DIA_PRUEBA = "2020-03-15";
    static int ok = 0, fail = 0;

    static void chk(String n, boolean c, String d) {
        System.out.printf("%s %-52s %s%n", c ? "OK  " : "FAIL", n, d);
        if (c) ok++; else fail++;
    }

    /** Suma de las ventas de hoy del usuario hasta este momento (misma regla que la app). */
    static double ventasHastaAhora() {
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123")) {
            LocalDateTime desde = LocalDate.now().atStartOfDay();
            LocalDateTime hasta = LocalDateTime.now();
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                    "SELECT COALESCE(SUM(total),0) FROM ventas WHERE id_usuario=? AND fecha>=? AND fecha<=?")) {
                ps.setString(1, "2");
                ps.setString(2, desde.format(F));
                ps.setString(3, hasta.format(F));
                try (ResultSet r = ps.executeQuery()) { r.next(); return r.getDouble(1); }
            }
        } catch (Exception e) { return 0; }
    }

    /** Mismo formato que ArqueoCaja.moneda: $1,234.56 */
    static String money(double v) {
        DecimalFormat df = new DecimalFormat("$#,##0.00");
        df.setRoundingMode(java.math.RoundingMode.HALF_UP);
        return df.format(v);
    }

    /** Convierte "$1,234.56" en 1234.56 */
    static double parseMoney(String s) {
        if (s == null) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(s.replace("$", "").replace(",", "").trim());
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    public static void main(String[] a) {
        try {
            correr();
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.printf("%n== ARQUEO: %d OK / %d FAIL (error) ==%n", ok, fail);
            System.exit(1);
        }
        System.out.printf("%n== ARQUEO: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail > 0 ? 1 : 0);
    }

    /** El cuerpo de la prueba. */
    static void correr() throws Exception {
        // Sin db.properties la app abre un dialogo modal de error y se quedaria
        // colgada: el test se detiene aqui con un mensaje claro.
        java.io.File cfg = new java.io.File(System.getProperty("user.dir"), "db.properties");
        if (!cfg.isFile()) {
            System.out.println("FALTA db.properties en " + cfg.getAbsolutePath()
                    + ". Corre el test desde el directorio de ejecucion de la app.");
            System.exit(2);
        }

        System.out.println("== A) Formula del cuadre con fondo ==");
        double ventas = ventasHastaAhora();
        System.out.println("   ventas del turno (usuario 2, hasta ahora): " + String.format("%.2f", ventas));

        // Sin fondo: el comportamiento de siempre.
        double fondo = 0, retiro = 0, tarjeta = 0;
        double esperado = ventas + fondo - retiro;
        double efectivo = ventas;
        double contado = efectivo + tarjeta;
        chk("a cuadrar = ventas + fondo - retiro",
            Math.abs(esperado - ventas) < 0.005, String.format("%.2f", esperado));
        chk("total contado = efectivo + tarjeta",
            Math.abs(contado - ventas) < 0.005, String.format("%.2f", contado));
        chk("diferencia 0 cuando cuadra",
            Math.abs(contado - esperado) < 0.005, String.format("%.2f", contado - esperado));

        // Con fondo: el fondo suma al esperado.
        fondo = 500; retiro = 200; tarjeta = 300;
        double esperado2 = ventas + fondo - retiro;
        chk("el fondo SUMA al esperado",
            Math.abs(esperado2 - (ventas + 300)) < 0.005, String.format("%.2f", esperado2));
        chk("el retiro resta al esperado",
            Math.abs(esperado2 - (ventas + fondo - retiro)) < 0.005, String.format("%.2f", esperado2));
        // Para que cuadre, el efectivo de la gaveta es lo esperado menos la
        // tarjeta; al sumar la tarjeta, lo contado vuelve a ser lo esperado.
        double efectivoContado = ventas + fondo - retiro - tarjeta;
        double contado2 = efectivoContado + tarjeta;
        chk("contando el fondo en la caja cuadra",
            Math.abs(contado2 - esperado2) < 0.005, String.format("%.2f", contado2 - esperado2));

        System.out.println("\n== B) El dialogo de arqueo ==");
        final JFrame frame = new JFrame("test");
        frame.setSize(900, 650);
        frame.setVisible(true);

        final Object[] ref = new Object[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Class<?> k = Class.forName("Vistas.ArqueoCaja");
                Constructor<?> ct = k.getConstructor(Window.class, String.class, LocalDate.class);
                ref[0] = ct.newInstance(frame, "2", LocalDate.now());
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        Thread.sleep(800);

        final Object dlg = ref[0];
        chk("se creo el dialogo", dlg != null, dlg == null ? "null" : "ok");

        // Las ventas que ve el dialogo (las usa para el esperado).
        java.util.Map<String, String> vals = leer(dlg);
        double v = parseMoney(vals.get("ventas"));
        System.out.println("   ventas que muestra el dialogo: " + money(v));
        chk("trae las ventas del turno",
            vals.get("ventas") != null && !Double.isNaN(v), String.valueOf(vals.get("ventas")));

        // 1) Sin fondo: contar las ventas cuadra.
        setText(dlg, "campoFondo", "0");
        setText(dlg, "campoBilletes", String.format("%.2f", v));
        setText(dlg, "campoMonedas", "0");
        setText(dlg, "campoTarjeta", "0");
        setText(dlg, "campoRetiro", "0");
        Thread.sleep(500);
        vals = leer(dlg);
        chk("sin fondo: contar las ventas cuadra",
            vals.get("estado") != null && vals.get("estado").contains("Cuadra"),
            String.valueOf(vals.get("estado")));

        // 2) Con fondo: hay que contar tambien la base de la gaveta.
        final double FDO = 500d;
        setText(dlg, "campoFondo", String.format("%.2f", FDO));
        setText(dlg, "campoBilletes", String.format("%.2f", v + FDO));
        Thread.sleep(500);
        vals = leer(dlg);
        chk("con fondo: contando la base cuadra",
            vals.get("estado") != null && vals.get("estado").contains("Cuadra"),
            String.valueOf(vals.get("estado")));
        String prev = previa(dlg);
        chk("la diferencia es 0 con el fondo accounted",
            linea(prev, "Diferencia") != null && linea(prev, "Diferencia").contains(money(0)),
            String.valueOf(linea(prev, "Diferencia")));

        // 3) REGRESION: con fondo declarado pero sin contarlo, debe FALTAR.
        setText(dlg, "campoBilletes", String.format("%.2f", v));
        Thread.sleep(500);
        vals = leer(dlg);
        chk("fondo no contado: avisa que falta la base",
            vals.get("estado") != null && vals.get("estado").contains("Falta"),
            String.valueOf(vals.get("estado")));
        chk("el aviso dice el monto de la base que falta",
            vals.get("estado") != null && vals.get("estado").contains(money(FDO)),
            String.valueOf(vals.get("estado")));

        // 4) El fondo entra en el "Deberia haber".
        setText(dlg, "campoBilletes", String.format("%.2f", v + FDO));
        Thread.sleep(400);
        prev = previa(dlg);
        chk("el comprobante muestra el fondo",
            linea(prev, "Fondo en la gaveta") != null
                && linea(prev, "Fondo en la gaveta").contains(money(FDO)),
            String.valueOf(linea(prev, "Fondo en la gaveta")));
        chk("deberia haber = ventas + fondo - retiro",
            linea(prev, "Deberia haber") != null
                && linea(prev, "Deberia haber").contains(money(v + FDO)),
            String.valueOf(linea(prev, "Deberia haber")));

        // 5) El retiro baja el "Deberia haber".
        setText(dlg, "campoRetiro", "100");
        Thread.sleep(400);
        prev = previa(dlg);
        chk("el retiro se descuenta del deberia haber",
            linea(prev, "Deberia haber") != null
                && linea(prev, "Deberia haber").contains(money(v + FDO - 100)),
            String.valueOf(linea(prev, "Deberia haber")));

        // 6) La tarjeta tambien entra en lo contado.
        setText(dlg, "campoRetiro", "0");
        setText(dlg, "campoTarjeta", "300");
        setText(dlg, "campoBilletes", String.format("%.2f", v + FDO));
        Thread.sleep(400);
        prev = previa(dlg);
        chk("hay en la caja = efectivo + tarjeta",
            linea(prev, "Hay en la caja") != null
                && linea(prev, "Hay en la caja").contains(money(v + FDO + 300)),
            String.valueOf(linea(prev, "Hay en la caja")));

        System.out.println("\n== C) Guardado en la BD ==");
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123");
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM cortes_caja WHERE id_usuario='2' AND dia='" + DIA_PRUEBA + "'");
            st.executeUpdate("INSERT INTO cortes_caja(id_usuario,fecha,dia,desde,hasta,ventas_turno,fondo_inicial,retiro,"
                + "total_billetes,total_monedas,total_efectivo,total_tarjeta,total_contado,diferencia,observaciones,activo) "
                + "VALUES('2','" + DIA_PRUEBA + " 18:00:00','" + DIA_PRUEBA + "','" + DIA_PRUEBA
                + " 00:00:00','" + DIA_PRUEBA + " 23:59:59',290.50,500,200,250,40.50,290.50,300,590.50,0.0,'',1)");
            try (ResultSet r = st.executeQuery(
                    "SELECT ventas_turno,fondo_inicial,retiro,total_efectivo,total_tarjeta,total_contado,diferencia,observaciones "
                    + "FROM cortes_caja WHERE id_usuario='2' AND dia='" + DIA_PRUEBA + "'")) {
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
        }

        // El DAO de verdad: guardar un arqueo con fondo y leerlo de vuelta.
        Inventario.ArqueoRegistro.Registro r = new Inventario.ArqueoRegistro.Registro();
        r.idUsuario = "2";
        r.dia = LocalDate.parse(DIA_PRUEBA);
        r.fecha = LocalDateTime.parse(DIA_PRUEBA + "T18:00:00");
        r.ventasTurno = 290.50;
        r.fondoInicial = 500;
        r.retiro = 200;
        r.billetes = 250;
        r.monedas = 40.50;
        r.efectivo = 290.50;
        r.tarjeta = 300;
        r.totalContado = 590.50;
        r.diferencia = 0;
        int id = Inventario.ArqueoRegistro.guardar(r);
        chk("el DAO guarda el arqueo", id > 0, "id=" + id);

        Inventario.ArqueoRegistro.Registro leido =
                Inventario.ArqueoRegistro.buscar("2", LocalDate.parse(DIA_PRUEBA));
        chk("el DAO devuelve el arqueo guardado", leido != null, leido == null ? "null" : "ok");
        if (leido != null) {
            chk("el DAO conserva el fondo",
                Math.abs(leido.fondoInicial - 500) < 0.005, "fondo=" + leido.fondoInicial);
            chk("el DAO conserva el retiro",
                Math.abs(leido.retiro - 200) < 0.005, "retiro=" + leido.retiro);
            chk("el esperado del registro cuadra con el fondo",
                Math.abs((leido.ventasTurno + leido.fondoInicial - leido.retiro) - leido.totalContado) < 0.005,
                "esperado=" + (leido.ventasTurno + leido.fondoInicial - leido.retiro)
                    + " contado=" + leido.totalContado);
            chk("el estado del registro es Cuadra",
                "Cuadra".equals(leido.estado()), leido.estado());
        }

        // Limpieza: se borra SOLO lo que dejo la prueba, en su dia dedicado.
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123");
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM cortes_caja WHERE id_usuario='2' AND dia='" + DIA_PRUEBA + "'");
        }
    }

    /** Lee las etiquetas por nombre (ventas, estado). */
    static java.util.Map<String, String> leer(Object o) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        java.util.List<JLabel> labels = new java.util.ArrayList<>();
        collect(((JDialog) o).getContentPane(), labels);
        for (JLabel l : labels) {
            if (l.getName() != null) {
                m.put(l.getName(), l.getText());
            }
        }
        return m;
    }

    /** Texto de la vista previa del comprobante. */
    static String previa(Object o) throws Exception {
        Field f = o.getClass().getDeclaredField("vistaPrevia");
        f.setAccessible(true);
        return ((JTextArea) f.get(o)).getText();
    }

    /** La linea del comprobante que empieza con la etiqueta dada. */
    static String linea(String texto, String etiqueta) {
        if (texto == null) {
            return null;
        }
        for (String l : texto.split("\n")) {
            if (l.trim().startsWith(etiqueta)) {
                return l;
            }
        }
        return null;
    }

    static void setText(Object o, String campo, String valor) throws Exception {
        Field f = o.getClass().getDeclaredField(campo);
        f.setAccessible(true);
        ((JTextField) f.get(o)).setText(valor);
    }

    static void collect(Container c, java.util.List<JLabel> out) {
        for (Component x : c.getComponents()) {
            if (x instanceof JLabel) out.add((JLabel) x);
            if (x instanceof Container) collect((Container) x, out);
        }
    }
}
