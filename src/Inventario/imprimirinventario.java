/*
 * Ticket del reporte de inventario.
 *
 * A diferencia del ticket de ventas, este se armo con posiciones fijas (x = 0, 60,
 * 90, 120) que solo cuadraban en papel de 80 mm y no envolviaban el nombre del
 * producto. Ahora las columnas se calculan desde el ancho real configurado en
 * ticket.properties y el texto se envuelve, igual que en Ventas.ticket.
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class imprimirinventario {

    String[][] proticket;
    int count = 0;
    float totall = 0f;
    float utilidad = 0f;
    String periodo = "";
    String filtros = "";

    /** Lineas que ocupa cada fila del reporte: 2 base + envoltura + folios. */
    private static final int LINEAS_POR_FILA = 5;
    /** Alto de linea en puntos. */
    private static final int ALTO_LINEA = 10;
    /** Lineas fijas de encabezado y pie. */
    private static final int LINEAS_CABECERA = 22;
    private static final int LINEAS_PIE = 6;

    public PageFormat getPageFormat(PrinterJob pj) {
        PageFormat pf = pj.defaultPage();
        Paper paper = pf.getPaper();

        double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
        // El alto se ajusta al contenido en vez de ser un rollo fijo de ~122 cm:
        // asi el ticket no sale con media hoja en blanco.
        double altoCm = (LINEAS_CABECERA + LINEAS_PIE + (count * LINEAS_POR_FILA))
                * ALTO_LINEA / 72.0 * 2.54;
        double height = convert_CM_To_PPI(Math.max(altoCm, 12.0));

        paper.setSize(width, height);
        paper.setImageableArea(0, 10, width, height - convert_CM_To_PPI(0.5));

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

        private String[] wrapText(String text, int maxWidth, FontMetrics metrics) {
            if (text == null || text.isEmpty()) {
                return new String[]{""};
            }
            java.util.List<String> lineas = new java.util.ArrayList<>();
            StringBuilder actual = new StringBuilder();
            for (String palabra : text.split("\\s+")) {
                String candidata = actual.length() == 0 ? palabra : actual + " " + palabra;
                if (metrics.stringWidth(candidata) <= maxWidth || actual.length() == 0) {
                    actual = new StringBuilder(candidata);
                } else {
                    lineas.add(actual.toString());
                    actual = new StringBuilder(palabra);
                }
            }
            if (actual.length() > 0) {
                lineas.add(actual.toString());
            }
            return lineas.toArray(new String[0]);
        }

        private int getRightAlignedX(String text, int rightEdge, FontMetrics metrics) {
            return rightEdge - metrics.stringWidth(text);
        }

        private int getCenteredX(String text, int availableWidth, FontMetrics metrics) {
            return (availableWidth - metrics.stringWidth(text)) / 2;
        }

        private String formatCurrency(double value) {
            return NumberFormat.getCurrencyInstance(Locale.US).format(value);
        }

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

            // Columnas calculadas desde la derecha, igual que en Ventas.ticket.
            int amtLength = metrics.stringWidth("$99999.99");
            int qtyLength = metrics.stringWidth("9999");
            int gap = 5;
            int amtPosition = (int) width - amtLength;
            int qtyPosition = amtPosition - gap - qtyLength;
            int usrLength = metrics.stringWidth("999");
            int usrPosition = qtyPosition - gap - usrLength;
            int fechaLength = metrics.stringWidth("2026-12-23");
            int fechaPosition = 0;
            int prodLength = usrPosition - gap - fechaLength;

            int y = 20;
            int yShift = ALTO_LINEA;
            int headerRectHeight = 15;

            try {
                // ---------- Encabezado ----------
                g2d.drawString("      ********************      ", 0, y); y += yShift;
                g2d.drawString("********************************", 0, y); y += yShift;
                String nombre = TicketConfig.getNombre();
                g2d.drawString(nombre, getCenteredX(nombre, (int) width, metrics), y); y += yShift;
                g2d.drawString("********************************", 0, y); y += headerRectHeight;
                g2d.drawString("      ********************      ", 0, y); y += yShift;
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                g2d.drawString("REPORTE DE INVENTARIO", 0, y); y += yShift;
                if (!periodo.isEmpty()) {
                    g2d.drawString(periodo, 0, y); y += yShift;
                }
                if (!filtros.isEmpty()) {
                    for (String linea : wrapText(filtros, (int) width, metrics)) {
                        g2d.drawString(linea, 0, y); y += yShift;
                    }
                }
                g2d.drawString("--------------------------------", 0, y); y += yShift;

                // ---------- Titulos de columna ----------
                g2d.drawString("Fecha", fechaPosition, y);
                g2d.drawString("Usr", getRightAlignedX("Usr", usrPosition + usrLength, metrics), y);
                g2d.drawString("Cant", getRightAlignedX("Cant", qtyPosition + qtyLength, metrics), y);
                g2d.drawString("Importe", getRightAlignedX("Importe", amtPosition + amtLength, metrics), y);
                y += yShift;
                g2d.drawString("--------------------------------", 0, y); y += headerRectHeight;

                // ---------- Filas ----------
                for (int i = 0; i < count; i++) {
                    String fecha = proticket[i][0] == null ? "" : proticket[i][0];
                    String usuario = proticket[i][1] == null ? "" : proticket[i][1];
                    String producto = proticket[i][2] == null ? "" : proticket[i][2];
                    String cantidad = proticket[i][3] == null ? "" : proticket[i][3];
                    String subtotal = proticket[i][4] == null ? "0" : proticket[i][4];
                    String folio = proticket[i][5] == null ? "" : proticket[i][5];

                    g2d.drawString(fecha, fechaPosition, y);
                    g2d.drawString(usuario, getRightAlignedX(usuario, usrPosition + usrLength, metrics), y);
                    g2d.drawString(cantidad, getRightAlignedX(cantidad, qtyPosition + qtyLength, metrics), y);
                    String importe = formatCurrency(parseDouble(subtotal));
                    g2d.drawString(importe, getRightAlignedX(importe, amtPosition + amtLength, metrics), y);
                    y += yShift;

                    // Nombre del producto, envuelto si no cabe.
                    for (String linea : wrapText(producto, (int) width, metrics)) {
                        g2d.drawString(linea, 0, y); y += yShift;
                    }

                    // Folios: uno por linea si hay varios, resumidos si son muchos.
                    if (!folio.isEmpty()) {
                        String[] folios = folio.split(", ");
                        if (folios.length == 1) {
                            g2d.drawString("Folio: " + folios[0], 0, y); y += yShift;
                        } else if (folios.length == 2) {
                            g2d.drawString("Folios: " + folios[0], 0, y); y += yShift;
                            g2d.drawString("        " + folios[1], 0, y); y += yShift;
                        } else {
                            g2d.drawString("Folios: " + folios.length, 0, y); y += yShift;
                            g2d.drawString("  " + folios[0], 0, y); y += yShift;
                            g2d.drawString("  ... " + folios[folios.length - 1], 0, y); y += yShift;
                        }
                    }
                    g2d.drawString("--------------------------------", 0, y); y += yShift;
                }

                // ---------- Totales ----------
                g2d.drawString("--------------------------------", 0, y); y += yShift;
                String totalTxt = "Total: " + formatCurrency(totall);
                g2d.drawString(totalTxt, getRightAlignedX(totalTxt, (int) width, metrics), y); y += yShift;
                String utilTxt = "Utilidad: " + formatCurrency(utilidad);
                g2d.drawString(utilTxt, getRightAlignedX(utilTxt, (int) width, metrics), y); y += yShift;
                g2d.drawString("********************************", 0, y); y += yShift;

                DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
                g2d.drawString("Impreso: " + dtf.format(LocalDateTime.now()), 0, y); y += yShift;
                g2d.drawString("********************************", 0, y);

            } catch (Exception r) {
                r.printStackTrace();
            }

            result = PAGE_EXISTS;
            return result;
        }

        private double parseDouble(String valor) {
            try {
                return Double.parseDouble(valor.replace("$", "").replace(",", "").trim());
            } catch (NumberFormatException e) {
                return 0d;
            }
        }
    }

    public void imprimir(String[][] pro, int filas, float total, float utilidad,
                         String periodo, String filtros) {
        totall = total;
        this.utilidad = utilidad;
        this.periodo = periodo == null ? "" : periodo;
        this.filtros = filtros == null ? "" : filtros;
        proticket = pro;
        count = filas;

        PrinterJob pj = PrinterJob.getPrinterJob();
        pj.setPrintable(new BillPrintable(), getPageFormat(pj));

        if (pj.printDialog()) {
            try {
                pj.print();
            } catch (PrinterException ex) {
                ex.printStackTrace();
            }
        }
    }
}
