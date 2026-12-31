/*
 * Ticket de comprobante del arqueo de caja.
 *
 * Mismo patron de impresion que Ventas.ticket e imprimirinventario: el ancho
 * sale de ticket.properties (80 o 58 mm) y todo se dibuja centrado o
 * alineado a la derecha.
 *
 * El ticket lleva la leyenda de reimpresion si se indica, para distinguir una
 * segunda impresion de la primera.
 */
package Inventario;

import Config.TicketConfig;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import static java.awt.print.Printable.NO_SUCH_PAGE;
import static java.awt.print.Printable.PAGE_EXISTS;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class imprimirarqueo {

    /** Datos del arqueo que se imprimen. */
    public String usuario = "";
    public LocalDateTime fechaHora;
    /** Etiqueta de la linea de ventas: "Vendiste hoy" o "Vendiste 28/12/2026". */
    public String etiquetaVentas = "Vendiste hoy";
    public double vendiste = 0;
    /** Fondo de caja: la base con la que se abrio la gaveta. */
    public double fondo = 0;
    public double billetes = 0;
    public double monedas = 0;
    public double efectivo = 0;
    public double tarjeta = 0;
    public double retiro = 0;
    public double deberia = 0;
    public double hay = 0;
    public double diferencia = 0;
    /** Leyenda de reimpresion; null = impresion normal. */
    public String leyenda = null;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public PageFormat getPageFormat(PrinterJob pj) {
        PageFormat pf = pj.defaultPage();
        Paper paper = pf.getPaper();

        double middleHeight = 80.0;
        double headerHeight = 20.0;
        double footerHeight = 20.0;
        double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
        double height = convert_CM_To_PPI(headerHeight + middleHeight + footerHeight);
        paper.setSize(width, height);
        paper.setImageableArea(0, 10, width, height - convert_CM_To_PPI(1));

        pf.setOrientation(PageFormat.PORTRAIT);
        pf.setPaper(paper);
        return pf;
    }

    protected static double convert_CM_To_PPI(double cm) {
        return toPPI(cm * 0.393600787);
    }

    protected static double toPPI(double inch) {
        return inch * 72d;
    }

    public class BillPrintable implements Printable {

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
            int result = NO_SUCH_PAGE;
            if (pageIndex != 0) {
                return result;
            }

            Graphics2D g2d = (Graphics2D) graphics;
            double width = pageFormat.getImageableWidth();
            g2d.translate((int) pageFormat.getImageableX(), (int) pageFormat.getImageableY());

            Font printFont = new Font("Monospaced", Font.PLAIN, (int) TicketConfig.getTicketFontSize());
            g2d.setFont(printFont);
            FontMetrics metrics = g2d.getFontMetrics(printFont);

            try {
                int y = 20;
                int yShift = 10;
                int headerRectHeight = 15;

                // ---- Encabezado ----
                g2d.drawString("      ********************      ", 0, y); y += yShift;
                g2d.drawString("********************************", 0, y); y += yShift;
                String nombre = TicketConfig.getNombre();
                g2d.drawString(nombre, getCenteredX(nombre, (int) width, metrics), y); y += yShift;
                g2d.drawString("********************************", 0, y); y += headerRectHeight;
                g2d.drawString("      ********************      ", 0, y); y += yShift;
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                g2d.drawString("COMPROBANTE DE CORTE DE CAJA", 0, y); y += yShift;
                if (!usuario.isEmpty()) {
                    g2d.drawString("Cajero: " + usuario, 0, y); y += yShift;
                }
                if (fechaHora != null) {
                    g2d.drawString(FORMATO_FECHA.format(fechaHora), 0, y); y += yShift;
                }
                if (leyenda != null && !leyenda.isEmpty()) {
                    g2d.drawString(leyenda, 0, y); y += yShift;
                }
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                // ---- El conteo ----
                // La etiqueta la arma el llamador: en un reporte de arqueos
                // puede ser de un dia anterior, no de hoy.
                g2d.drawString(etiquetaVentas, 0, y);
                g2d.drawString(moneda(vendiste), getRightAlignedX(moneda(vendiste), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("Fondo en la gaveta", 0, y);
                g2d.drawString(moneda(fondo), getRightAlignedX(moneda(fondo), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("  Billetes", 0, y);
                g2d.drawString(moneda(billetes), getRightAlignedX(moneda(billetes), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("  Monedas", 0, y);
                g2d.drawString(moneda(monedas), getRightAlignedX(moneda(monedas), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("  Efectivo en la caja", 0, y);
                g2d.drawString(moneda(efectivo), getRightAlignedX(moneda(efectivo), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("Cobrado con tarjeta", 0, y);
                g2d.drawString(moneda(tarjeta), getRightAlignedX(moneda(tarjeta), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("Sacaste de la caja", 0, y);
                g2d.drawString(moneda(retiro), getRightAlignedX(moneda(retiro), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                // ---- El cuadre ----
                g2d.drawString("Deberia haber", 0, y);
                g2d.drawString(moneda(deberia), getRightAlignedX(moneda(deberia), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("Hay en la caja", 0, y);
                g2d.drawString(moneda(hay), getRightAlignedX(moneda(hay), (int) width, metrics), y);
                y += yShift;
                g2d.drawString("Diferencia", 0, y);
                g2d.drawString(moneda(diferencia), getRightAlignedX(moneda(diferencia), (int) width, metrics), y);
                y += yShift;
                if (Math.abs(diferencia) < 0.005) {
                    g2d.drawString("Cuadra", 0, y); y += yShift;
                } else if (diferencia < 0) {
                    g2d.drawString("Falta " + moneda(-diferencia), 0, y); y += yShift;
                } else {
                    g2d.drawString("Sobran " + moneda(diferencia), 0, y); y += yShift;
                }
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                g2d.drawString("********************************", 0, y); y += yShift;
                g2d.drawString("      GRACIAS POR VISITAR       ", 0, y); y += yShift;
                g2d.drawString("********************************", 0, y);
            } catch (Exception r) {
                r.printStackTrace();
            }

            result = PAGE_EXISTS;
            return result;
        }

        private int getRightAlignedX(String text, int rightEdge, FontMetrics metrics) {
            return rightEdge - metrics.stringWidth(text);
        }

        private int getCenteredX(String text, int availableWidth, FontMetrics metrics) {
            return (availableWidth - metrics.stringWidth(text)) / 2;
        }

        private String moneda(double value) {
            return NumberFormat.getCurrencyInstance(Locale.US).format(value);
        }
    }

    /**
     * Abre el dialogo de impresion y manda el ticket.
     *
     * @return true si se mando a imprimir, false si no hay impresora o el
     *         usuario cancelo.
     */
    public boolean imprimir() {
        try {
            PrinterJob pj = PrinterJob.getPrinterJob();
            if (java.awt.print.PrinterJob.lookupPrintServices().length == 0) {
                // En el servidor no hay impresora: se avisa en vez de reventar.
                javax.swing.JOptionPane.showMessageDialog(null,
                        "No hay ninguna impresora configurada en este equipo",
                        "Imprimir comprobante", javax.swing.JOptionPane.WARNING_MESSAGE);
                return false;
            }
            pj.setPrintable(new BillPrintable(), getPageFormat(pj));
            if (pj.printDialog()) {
                pj.print();
                return true;
            }
        } catch (Exception ex) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "No se pudo imprimir:\n" + ex.getMessage(),
                    "Imprimir comprobante", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    /**
     * Imprime el comprobante de un arqueo YA GUARDADO (reimpresion).
     *
     * @param r      registro guardado
     * @param nombre nombre del cajero
     * @param leyenda leyenda de reimpresion (null = impresion normal)
     */
    public static boolean imprimirRegistro(ArqueoRegistro.Registro r, String nombre, String leyenda) {
        imprimirarqueo t = new imprimirarqueo();
        t.usuario = nombre == null ? "" : nombre;
        t.fechaHora = r.fecha;
        t.etiquetaVentas = (r.dia != null && r.dia.equals(LocalDate.now()))
                ? "Vendiste hoy"
                : "Vendiste " + r.dia.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        t.vendiste = r.ventasTurno;
        t.fondo = r.fondoInicial;
        t.billetes = r.billetes;
        t.monedas = r.monedas;
        t.efectivo = r.efectivo;
        t.tarjeta = r.tarjeta;
        t.retiro = r.retiro;
        t.deberia = r.fondoInicial + r.ventasTurno - r.retiro;
        t.hay = r.totalContado;
        t.diferencia = r.diferencia;
        t.leyenda = leyenda;
        return t.imprimir();
    }
}
