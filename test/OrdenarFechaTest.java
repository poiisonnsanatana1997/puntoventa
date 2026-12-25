import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Pruebas de la agrupacion por fecha del reporte de inventario.
 *
 * Contexto: ventas.fecha paso de 'yyyy-MM-dd' a 'yyyy-MM-dd HH:mm:ss'
 * (rama feature/folio-ventas). Inventario.ordenar() comparaba la cadena
 * completa, asi que cada venta quedaba como grupo aparte y el reporte perdia
 * la consolidacion por dia. Inventario.mismaFecha() compara solo el dia.
 *
 * Uso (OJO: ejecutar desde dist/, donde esta db.properties):
 *   javac -cp "build/classes:dist/PuntoVenta.jar" -d /tmp/t test/OrdenarFechaTest.java
 *   cd dist
 *   java -cp "/tmp/t:.:PuntoVenta.jar" OrdenarFechaTest
 *
 * La parte 2 (ordenar) necesita display; si no hay, se omite sin fallar.
 * Si se corre desde la raiz del proyecto, conexion() no encuentra db.properties,
 * abre un JOptionPane modal y el test se cuelga en el EDT.
 */
public class OrdenarFechaTest {

    static int ok = 0, fail = 0;
    static Class<?> inv;
    static Object instancia;          // una sola instancia reutilizada
    static DefaultTableModel modelo;

    static void check(String nombre, boolean cond, String detalle) {
        System.out.printf("%s %-56s %s%n", cond ? "OK  " : "FAIL", nombre, detalle);
        if (cond) { ok++; } else { fail++; }
    }

    public static void main(String[] args) throws Exception {
        inv = Class.forName("Vistas.Inventario");

        System.out.println("== 1) mismaFecha(): comparacion por dia ==");
        Method mf = inv.getDeclaredMethod("mismaFecha", String.class, String.class);
        mf.setAccessible(true);

        Object[][] casos = {
            {"2026-12-23 14:30:00", "2026-12-23 14:31:10", true,  "mismo dia, horas distintas -> agrupa"},
            {"2026-12-23 00:00:00", "2026-12-23 23:59:59", true,  "mismo dia, extremos -> agrupa"},
            {"2026-12-23",          "2026-12-23",          true,  "formato viejo, igual -> agrupa"},
            {"2026-12-23",          "2026-12-23 14:30:00", true,  "mixto viejo/nuevo, mismo dia -> agrupa"},
            {"2026-12-23 14:30:00", "2026-12-24 14:30:00", false, "dias distintos -> NO agrupa"},
            {"2026-12-23 14:30:00", "2026-11-23 14:30:00", false, "mes distinto -> NO agrupa"},
            {"2026-12-23 14:30:00", "2025-12-23 14:30:00", false, "anio distinto -> NO agrupa"},
            {"2026-12-23 14:30:00", null,                 false, "slot vacio (null) -> NO agrupa"},
            {null,                  "2026-12-23 14:30:00", false, "origen null -> NO agrupa"},
            {null,                  null,                  false, "ambos null -> NO agrupa"},
        };
        for (Object[] c : casos) {
            boolean r = (Boolean) mf.invoke(null, c[0], c[1]);
            check((String) c[3], r == (Boolean) c[2], "-> " + r);
        }

        System.out.println();
        System.out.println("== 2) ordenar(): consolidacion en la tabla ==");
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.out.println("SKIP sin display (solo se verifico mismaFecha)");
        } else {
            // Crear la instancia UNA sola vez, en el EDT
            SwingUtilities.invokeAndWait(() -> {
                try {
                    java.lang.reflect.Constructor<?> c = inv.getDeclaredConstructor();
                    c.setAccessible(true);
                    instancia = c.newInstance();
                    Field fMod = inv.getDeclaredField("modelo");
                    fMod.setAccessible(true);
                    modelo = (DefaultTableModel) fMod.get(instancia);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            String[][] conHora = {
                {"2026-12-23 14:30:00", "1", "P001", "2", "22.00", "31.00", "V-20261223-143000"},
                {"2026-12-23 14:31:10", "1", "P001", "1", "11.00", "15.50", "V-20261223-143110"},
                {"2026-12-23 14:32:20", "1", "P001", "3", "33.00", "46.50", "V-20261223-143220"},
            };
            check("3 ventas mismo dia/producto/usuario -> 1 fila",
                  ordenar(conHora, true) == 1, "filas=" + ordenar(conHora, true));

            String[][] dosDias = {
                {"2026-12-23 14:30:00", "1", "P001", "2", "22.00", "31.00", "V-20261223-143000"},
                {"2026-12-24 09:00:00", "1", "P001", "1", "11.00", "15.50", "V-20261224-090000"},
            };
            int f2 = ordenar(dosDias, true);
            check("2 dias distintos -> 2 filas", f2 == 2, "filas=" + f2);

            String[][] dosProd = {
                {"2026-12-23 14:30:00", "1", "P001", "2", "22.00", "31.00", "V-20261223-143000"},
                {"2026-12-23 14:31:00", "1", "P002", "1", "10.00", "14.00", "V-20261223-143100"},
            };
            int f3 = ordenar(dosProd, true);
            check("mismo dia, producto distinto -> 2 filas", f3 == 2, "filas=" + f3);

            String[][] dosUsr = {
                {"2026-12-23 14:30:00", "1", "P001", "2", "22.00", "31.00", "V-20261223-143000"},
                {"2026-12-23 14:31:00", "2", "P001", "1", "11.00", "15.50", "V-20261223-143100"},
            };
            int f4 = ordenar(dosUsr, true);
            check("mismo dia, usuario distinto -> 2 filas", f4 == 2, "filas=" + f4);

            // --- Modo individual (por defecto, "R" sin marcar): una fila por venta ---
            int f5 = ordenar(conHora, false);
            check("individual: 3 ventas -> 3 filas", f5 == 3, "filas=" + f5);
            check("individual: cada fila con su folio",
                  "V-20261223-143000".equals(String.valueOf(modelo.getValueAt(0, 7)))
               && "V-20261223-143110".equals(String.valueOf(modelo.getValueAt(1, 7)))
               && "V-20261223-143220".equals(String.valueOf(modelo.getValueAt(2, 7))),
                  modelo.getValueAt(0,7) + " | " + modelo.getValueAt(1,7) + " | " + modelo.getValueAt(2,7));
            check("individual: cantidades sin sumar",
                  "2".equals(String.valueOf(modelo.getValueAt(0, 3)))
               && "1".equals(String.valueOf(modelo.getValueAt(1, 3)))
               && "3".equals(String.valueOf(modelo.getValueAt(2, 3))),
                  modelo.getValueAt(0,3) + " | " + modelo.getValueAt(1,3) + " | " + modelo.getValueAt(2,3));
            check("individual: la fecha conserva la hora",
                  String.valueOf(modelo.getValueAt(0, 0)).contains("14:30:00"),
                  String.valueOf(modelo.getValueAt(0,0)));

            // En modo individual NO se debe consolidar nada, ni siquiera mismo producto
            int f6 = ordenar(dosProd, false);
            check("individual: producto distinto -> 2 filas", f6 == 2, "filas=" + f6);
            int f7 = ordenar(dosDias, false);
            check("individual: dias distintos -> 2 filas", f7 == 2, "filas=" + f7);

            // --- Folio: lista completa de las ventas consolidadas ("R" marcado) ---
            ordenar(conHora, true);
            String folio = String.valueOf(modelo.getValueAt(0, 7));
            check("folio: lista completa de las 3 ventas",
                  folio.equals("V-20261223-143000, V-20261223-143110, V-20261223-143220"),
                  folio);
            check("folio: la tabla tiene 8 columnas", modelo.getColumnCount() == 8,
                  "columnas=" + modelo.getColumnCount());
            check("folio: es la ultima columna (no desplaza 0-5 del ticket)",
                  modelo.getColumnCount() == 8 && "Folio".equals(modelo.getColumnName(7)),
                  "col[7]=" + modelo.getColumnName(7));

            // --- Folio: fila de una sola venta ---
            ordenar(new String[][]{
                {"2026-12-23 14:30:00", "1", "P001", "2", "22.00", "31.00", "V-20261223-143000"},
            }, true);
            String folio1 = String.valueOf(modelo.getValueAt(0, 7));
            check("folio: fila de 1 venta -> folio unico",
                  folio1.equals("V-20261223-143000"), folio1);

            // --- Folio: dos filas distintas conservan su propio folio ---
            ordenar(dosProd, true);
            String fa = String.valueOf(modelo.getValueAt(0, 7));
            String fb = String.valueOf(modelo.getValueAt(1, 7));
            check("folio: filas separadas -> folios distintos",
                  !fa.equals(fb) && fa.startsWith("V-") && fb.startsWith("V-"),
                  fa + " | " + fb);
        }

        System.out.println();
        System.out.printf("== RESULTADO: %d OK / %d FAIL ==%n", ok, fail);
        if (fail > 0) {
            System.exit(1);
        }
        System.exit(0);
    }

    /** Invoca ordenar() sobre la instancia unica, en el EDT, y devuelve las filas. */
    static int ordenar(String[][] datos, boolean porFecha) throws Exception {
        final int[] filas = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Field fChk = inv.getDeclaredField("jCheckBox_FECHA");
                fChk.setAccessible(true);
                ((JCheckBox) fChk.get(instancia)).setSelected(porFecha);
                modelo.setRowCount(0);

                Method m = inv.getDeclaredMethod("ordenar", String[][].class, int.class);
                m.setAccessible(true);
                m.invoke(instancia, datos, datos.length);
                filas[0] = modelo.getRowCount();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        return filas[0];
    }
}
