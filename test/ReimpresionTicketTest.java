import Ventas.ReimpresionTicket;
import java.util.List;

public class ReimpresionTicketTest {
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-48s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    public static void main(String[] a) throws Exception {
        System.out.println("== Reconstruccion de venta desde el folio ==\n");

        // 1) Busqueda parcial
        List<ReimpresionTicket.Candidato> todos = ReimpresionTicket.buscar("");
        chk("buscar('') devuelve folios", !todos.isEmpty(), todos.size() + " folios");

        List<ReimpresionTicket.Candidato> parc = ReimpresionTicket.buscar("0915");
        chk("buscar('0915') filtra", !parc.isEmpty() && parc.size() <= todos.size(),
            parc.size() + " de " + todos.size());

        List<ReimpresionTicket.Candidato> mins = ReimpresionTicket.buscar("v-20261223");
        chk("busqueda case-insensitive", !mins.isEmpty(), mins.size() + " folios");

        List<ReimpresionTicket.Candidato> nada = ReimpresionTicket.buscar("ZZZNOEXISTE");
        chk("folio inexistente -> lista vacia", nada.isEmpty(), nada.size() + " folios");

        // 2) Cargar un folio real
        String folio = todos.get(0).folio;
        ReimpresionTicket.Venta v = ReimpresionTicket.cargar(folio);
        chk("cargar(folio) devuelve la venta", v != null, folio);
        if (v != null) {
            chk("el folio coincide", folio.equals(v.folio), v.folio);
            chk("tiene al menos 1 linea", !v.lineas.isEmpty(), v.lineas.size() + " lineas");
            chk("total = suma de lineas", Math.abs(v.total - suma(v)) < 0.01,
                String.format("total=%.2f suma=%.2f", v.total, suma(v)));
            chk("fechaHora parseada", v.fechaHora != null, String.valueOf(v.fechaHora));
            chk("todas las lineas con nombre", todasConNombre(v), "sin nulos");

            String[][] pro = v.aProticket();
            chk("aProticket: 3 columnas", pro.length == v.lineas.size() && pro[0].length == 3,
                pro.length + "x" + pro[0].length);
            chk("aProticket[0]=nombre", pro[0][0] != null && !pro[0][0].isEmpty(), pro[0][0]);
            chk("aProticket[1]=subtotal", pro[0][1] != null, pro[0][1]);
            chk("aProticket[2]=cantidad", pro[0][2] != null, pro[0][2]);
        }

        // 3) Folio con VARIAS lineas (el caso real que existe)
        ReimpresionTicket.Venta multi = null;
        for (ReimpresionTicket.Candidato c : todos) if (c.lineas > 1) { multi = ReimpresionTicket.cargar(c.folio); break; }
        if (multi != null) {
            chk("folio con 2+ lineas se reconstruye", multi.lineas.size() > 1,
                multi.folio + " -> " + multi.lineas.size() + " lineas");
        } else {
            System.out.println("SKIP no hay folios con 2+ lineas en la BD actual");
        }

        // 4) Folio inexistente y vacio
        chk("cargar('ZZZ') -> null", ReimpresionTicket.cargar("ZZZNOEXISTE") == null, "null");
        chk("cargar(null) -> null", ReimpresionTicket.cargar(null) == null, "null");
        chk("cargar('   ') -> null", ReimpresionTicket.cargar("   ") == null, "null");
        chk("cargar con espacios alrededor funciona",
            ReimpresionTicket.cargar("  " + folio + "  ") != null, "trim ok");

        System.out.printf("%n== REIMPRESION: %d OK / %d FAIL ==%n", ok, fail);
        if (fail>0) System.exit(1);
    }
    static double suma(ReimpresionTicket.Venta v){ double s=0; for (ReimpresionTicket.Linea l : v.lineas) s+=l.subtotal; return s; }
    static boolean todasConNombre(ReimpresionTicket.Venta v){ for (ReimpresionTicket.Linea l : v.lineas) if (l.nombre==null||l.nombre.isEmpty()) return false; return true; }
}
