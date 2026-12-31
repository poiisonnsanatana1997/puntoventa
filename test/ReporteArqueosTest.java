import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Prueba del reporte de arqueos de todos los usuarios.
 *
 * Siembra arqueos de prueba en dias pasados y comprueba:
 *   - listarTodos() con y sin filtro de usuario y de fechas.
 *   - Que listar() (el del cajero) SIGUE filtrando por su usuario.
 *   - El resumen de totales del modulo.
 */
public class ReporteArqueosTest {
    static final String URL = "jdbc:mysql://127.0.0.1:3306/puntoventa_folio?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City";
    static int ok = 0, fail = 0;

    static void chk(String n, boolean c, String d) {
        System.out.printf("%s %-54s %s%n", c ? "OK  " : "FAIL", n, d);
        if (c) ok++; else fail++;
    }

    /** Dia de prueba: hace 6 meses, para no chocar con datos reales. */
    static final String D1 = "2026-01-10";
    static final String D2 = "2026-01-20";

    public static void main(String[] a) {
        try {
            correr();
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.printf("%n== REPORTE: %d OK / %d FAIL (error) ==%n", ok, fail);
            System.exit(1);
        }
        System.out.printf("%n== REPORTE: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail > 0 ? 1 : 0);
    }

    static void correr() throws Exception {
        java.io.File cfg = new java.io.File(System.getProperty("user.dir"), "db.properties");
        if (!cfg.isFile()) {
            System.out.println("FALTA db.properties en " + cfg.getAbsolutePath());
            System.exit(2);
        }

        sembrar();
        try {
            System.out.println("== A) DAO: listarTodos ==");
            List<Inventario.ArqueoRegistro.Registro> todos =
                    Inventario.ArqueoRegistro.listarTodos("", null, null);
            chk("sin filtro devuelve arqueos", todos.size() >= 3, "n=" + todos.size());
            chk("trae el nombre del cajero",
                !nombreDe(todos, "2", LocalDate.parse(D1)).isEmpty(),
                nombreDe(todos, "2", LocalDate.parse(D1)));

            List<Inventario.ArqueoRegistro.Registro> delDos =
                    Inventario.ArqueoRegistro.listarTodos("2", null, null);
            chk("filtro por usuario: solo los de ese usuario",
                todosDe(delDos, "2").size() == delDos.size(),
                "n=" + delDos.size() + " ajenos=" + (delDos.size() - todosDe(delDos, "2").size()));

            List<Inventario.ArqueoRegistro.Registro> enero =
                    Inventario.ArqueoRegistro.listarTodos("", LocalDate.parse("2026-01-01"),
                            LocalDate.parse("2026-01-15"));
            chk("filtro por rango de fechas",
                enero.size() == 2 && todosDe(enero, "1").size() == 1 && todosDe(enero, "2").size() == 1,
                "n=" + enero.size());

            List<Inventario.ArqueoRegistro.Registro> eneroDeDos =
                    Inventario.ArqueoRegistro.listarTodos("2", LocalDate.parse("2026-01-01"),
                            LocalDate.parse("2026-01-15"));
            chk("rango + usuario se combinan",
                eneroDeDos.size() == 1 && "2".equals(eneroDeDos.get(0).idUsuario),
                "n=" + eneroDeDos.size());

            List<Inventario.ArqueoRegistro.Registro> fuera =
                    Inventario.ArqueoRegistro.listarTodos("", LocalDate.parse("2026-02-01"), null);
            chk("rango que no incluye los datos",
                fuera.stream().noneMatch(r -> D1.equals(r.dia.toString())
                        || D2.equals(r.dia.toString())),
                "n=" + fuera.size());

            System.out.println("\n== B) El cajero sigue viendo solo lo suyo ==");
            List<Inventario.ArqueoRegistro.Registro> delCajero =
                    Inventario.ArqueoRegistro.listar("2", LocalDate.parse(D1));
            chk("listar() filtra por usuario",
                delCajero.size() == 1 && "2".equals(delCajero.get(0).idUsuario),
                "n=" + delCajero.size());
            chk("listar() del cajero NO ve al admin",
                Inventario.ArqueoRegistro.listar("1", LocalDate.parse(D1)).size() == 1
                    && "1".equals(Inventario.ArqueoRegistro.listar("1", LocalDate.parse(D1)).get(0).idUsuario),
                "ok");

            System.out.println("\n== C) Usuarios y roles ==");
            List<String[]> usuarios = Inventario.ArqueoRegistro.listaUsuarios();
            chk("lista los usuarios", usuarios.size() >= 2, "n=" + usuarios.size());
            chk("el admin tiene rol adm", "adm".equals(Inventario.ArqueoRegistro.rolDe("1")),
                Inventario.ArqueoRegistro.rolDe("1"));
            chk("el cajero NO es adm", !"adm".equals(Inventario.ArqueoRegistro.rolDe("2")),
                Inventario.ArqueoRegistro.rolDe("2"));

            System.out.println("\n== D) El modulo arma la tabla y el resumen ==");
            final Object[] ref = new Object[1];
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                ref[0] = new Vistas.ReportesArqueos();
            });
            Object modulo = ref[0];
            chk("se creo el modulo", modulo != null, "ok");

            DefaultTableModel modelo = (DefaultTableModel) campo(modulo, "modelo");
            // El modulo arranca con el filtro de mes en curso: no debe traer los
            // tres arqueos que la prueba sembro en enero.
            int conMes = modelo.getRowCount();

            // Con el atajo "Todo" (sin fechas) deben verse todos los arqueos.
            final Object mod = modulo;
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                try {
                    ((com.toedter.calendar.JDateChooser) campo(mod, "campoDesde")).setDate(null);
                    ((com.toedter.calendar.JDateChooser) campo(mod, "campoHasta")).setDate(null);
                    java.lang.reflect.Method m = mod.getClass().getDeclaredMethod("buscar");
                    m.setAccessible(true);
                    m.invoke(mod);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            chk("sin filtro de fechas ve los tres de enero mas los del mes",
                modelo.getRowCount() == conMes + 3,
                "mes=" + conMes + " todo=" + modelo.getRowCount());
            chk("las columnas son las del reporte",
                "Fecha/hora".equals(modelo.getColumnName(0))
                    && "Usuario".equals(modelo.getColumnName(1))
                    && "Fondo".equals(modelo.getColumnName(2))
                    && "Billetes".equals(modelo.getColumnName(3))
                    && "Monedas".equals(modelo.getColumnName(4))
                    && "Tarjeta".equals(modelo.getColumnName(5))
                    && "Retiro".equals(modelo.getColumnName(6))
                    && "Venta".equals(modelo.getColumnName(7))
                    && "Diferencia".equals(modelo.getColumnName(8))
                    && "Estado".equals(modelo.getColumnName(9)),
                modelo.getColumnName(0) + "|" + modelo.getColumnName(1) + "|"
                    + modelo.getColumnName(2) + "|" + modelo.getColumnName(9));

            JLabel[] resumen = (JLabel[]) campo(modulo, "valorResumen");
            JLabel[] titulos = (JLabel[]) campo(modulo, "etiquetaResumen");
            chk("el resumen cuenta los arqueos",
                resumen[0].getText().equals(String.valueOf(modelo.getRowCount()))
                    && "Arqueos".equals(titulos[0].getText())
                    && "Cuadraron".equals(titulos[1].getText())
                    && "No cuadran".equals(titulos[2].getText()),
                titulos[0].getText() + "=" + resumen[0].getText()
                    + " " + titulos[1].getText() + "=" + resumen[1].getText()
                    + " " + titulos[2].getText() + "=" + resumen[2].getText());

            JLabel[] totales = (JLabel[]) campo(modulo, "valorTotales");
            JLabel[] titulosTotales = (JLabel[]) campo(modulo, "etiquetaTotales");
            chk("el resumen trae los totales",
                "Vendido".equals(titulosTotales[0].getText())
                    && "Fondo".equals(titulosTotales[1].getText())
                    && "Efectivo".equals(titulosTotales[2].getText())
                    && "Tarjeta".equals(titulosTotales[3].getText())
                    && "Retiros".equals(titulosTotales[4].getText())
                    && "Diferencia".equals(titulosTotales[5].getText())
                    && totales[0].getText().startsWith("$"),
                titulosTotales[0].getText() + "=" + totales[0].getText()
                    + " " + titulosTotales[4].getText() + "=" + totales[4].getText()
                    + " " + titulosTotales[5].getText() + "=" + totales[5].getText());
        } finally {
            limpiar();
        }
    }

    /** Siembra tres arqueos de prueba en dias pasados. */
    static void sembrar() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123");
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM cortes_caja WHERE dia IN ('" + D1 + "','" + D2 + "')");
            // usuario 1, dif 0
            st.executeUpdate(insert("1", D1, 1000, 500, 0, 0, 0, 0));
            // usuario 2, dif -15 (falta)
            st.executeUpdate(insert("2", D1, 100, 20, 14.50, 20, 10, -15));
            // usuario 2, dif 7 (sobran)
            st.executeUpdate(insert("2", D2, 200, 50, 0, 0, 0, 7));
        }
    }

    static String insert(String usuario, String dia, double ventas, double fondo, double monedas,
            double tarjeta, double retiro, double diferencia) {
        double billetes = ventas - monedas;
        double efectivo = billetes + monedas;
        double contado = efectivo + tarjeta + diferencia;
        return "INSERT INTO cortes_caja(id_usuario,fecha,dia,desde,hasta,ventas_turno,fondo_inicial,"
                + "retiro,total_billetes,total_monedas,total_efectivo,total_tarjeta,total_contado,"
                + "diferencia,observaciones,activo) VALUES('" + usuario + "','" + dia + " 18:00:00','"
                + dia + "','" + dia + " 00:00:00','" + dia + " 23:59:59'," + ventas + "," + fondo + ","
                + retiro + "," + billetes + "," + monedas + "," + efectivo + "," + tarjeta + ","
                + contado + "," + diferencia + ",'',1)";
    }

    /** Borra los datos de prueba. */
    static void limpiar() throws Exception {
        try (Connection c = DriverManager.getConnection(URL, "puntoventa_app", "puntoventa_dev_123");
             Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM cortes_caja WHERE dia IN ('" + D1 + "','" + D2 + "')");
        }
    }

    /** Los registros que pertenecen a un usuario. */
    static List<Inventario.ArqueoRegistro.Registro> todosDe(
            List<Inventario.ArqueoRegistro.Registro> lista, String usuario) {
        List<Inventario.ArqueoRegistro.Registro> r = new ArrayList<>();
        for (Inventario.ArqueoRegistro.Registro x : lista) {
            if (usuario.equals(x.idUsuario)) {
                r.add(x);
            }
        }
        return r;
    }

    /** El nombre del cajero de un registro sembrado. */
    static String nombreDe(List<Inventario.ArqueoRegistro.Registro> lista, String usuario, LocalDate dia) {
        for (Inventario.ArqueoRegistro.Registro x : lista) {
            if (usuario.equals(x.idUsuario) && dia.equals(x.dia)) {
                return x.nombreUsuario;
            }
        }
        return "";
    }

    /** Lee un campo privado por reflexion. */
    static Object campo(Object o, String nombre) throws Exception {
        Field f = o.getClass().getDeclaredField(nombre);
        f.setAccessible(true);
        return f.get(o);
    }
}
