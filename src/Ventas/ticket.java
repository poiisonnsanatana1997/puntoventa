/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Ventas;

import Config.TicketConfig;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.awt.FontMetrics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.text.NumberFormat;
import java.util.Locale;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


/**
 *
 * @author 4423449426
 */

public class ticket{

    String[][] proticket;
    int count = 0;
    float totall = 0;
    String folio;
    LocalDateTime fechaHora;
    /** Leyenda de reimpresion; null = ticket normal de venta (sin cambios). */
    String leyendaReimpresion;

    private static final BufferedImage logoImage;
    private static final boolean logoLoaded;
    private static final double LOGO_RATIO = 400.0 / 112.0;

    static {
        BufferedImage tmp = null;
        try {
            String userDir = System.getProperty("user.dir");
            String logoPath = userDir + File.separator + "imagenes" + File.separator + "modelo.png";
            tmp = ImageIO.read(new File(logoPath));
        } catch (IOException e) { }
        logoImage = tmp;
        logoLoaded = (logoImage != null);
    }


      public PageFormat getPageFormat(PrinterJob pj)
{
    
    PageFormat pf = pj.defaultPage();
    Paper paper = pf.getPaper();    

    double middleHeight =80.0;
    double headerHeight = 20.0 + TicketConfig.getLogoHeightMM();                  
    double footerHeight = 20.0;                  
    double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
    double height = convert_CM_To_PPI(headerHeight+middleHeight+footerHeight); 
    paper.setSize(width, height);
    paper.setImageableArea(                    
        0,
        10,
        width,            
        height - convert_CM_To_PPI(1)
    );   //define boarder size    after that print area width is about 180 points
            
    pf.setOrientation(PageFormat.PORTRAIT);           //select orientation portrait or landscape but for this time portrait
    pf.setPaper(paper);    

    return pf;
}
    
    protected static double convert_CM_To_PPI(double cm) {            
	        return toPPI(cm * 0.393600787);            
}
 
protected static double toPPI(double inch) {            
	        return inch * 72d;            
}


public class BillPrintable implements Printable{

        private String[] wrapText(String text, int maxWidth, FontMetrics metrics) {
            if (metrics.stringWidth(text) <= maxWidth) {
                return new String[]{text};
            }

            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            String[] words = text.split(" ");
            StringBuilder currentLine = new StringBuilder();

            for (String word : words) {
                String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;

                if (metrics.stringWidth(testLine) <= maxWidth) {
                    if (currentLine.length() > 0) {
                        currentLine.append(" ");
                    }
                    currentLine.append(word);
                } else {
                    if (currentLine.length() > 0) {
                        lines.add(currentLine.toString());
                        currentLine = new StringBuilder(word);
                    } else {
                        // Palabra muy larga - dividir por caracteres
                        String remainder = word;
                        while (remainder.length() > 0) {
                            int fitChars = 0;
                            for (int i = 1; i <= remainder.length(); i++) {
                                if (metrics.stringWidth(remainder.substring(0, i)) <= maxWidth) {
                                    fitChars = i;
                                } else {
                                    break;
                                }
                            }
                            if (fitChars == 0) fitChars = 1;
                            lines.add(remainder.substring(0, fitChars));
                            remainder = remainder.substring(fitChars);
                        }
                    }
                }
            }

            if (currentLine.length() > 0) {
                lines.add(currentLine.toString());
            }

            return lines.toArray(new String[0]);
        }

        private int getRightAlignedX(String text, int rightEdge, FontMetrics metrics) {
            int textWidth = metrics.stringWidth(text);
            return rightEdge - textWidth;
        }

        private int getCenteredX(String text, int availableWidth, FontMetrics metrics) {
            int textWidth = metrics.stringWidth(text);
            return (availableWidth - textWidth) / 2;
        }

        private String formatCurrency(String value) {
            try {
                double amount = Double.parseDouble(value);
                NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.US);
                return nf.format(amount);
            } catch (NumberFormatException e) {
                return value;
            }
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
            
            int result = NO_SUCH_PAGE;    
        if (pageIndex == 0) {                    
        
            Graphics2D g2d = (Graphics2D) graphics;                    

            double width = pageFormat.getImageableWidth();                    
           
            g2d.translate((int) pageFormat.getImageableX(),(int) pageFormat.getImageableY());

            ////////// code by alqama//////////////

            // Establecer la fuente primero
            Font printFont = new Font("Monospaced", Font.PLAIN, (int) TicketConfig.getTicketFontSize());
            g2d.setFont(printFont);

            // Obtener métricas con la fuente correcta
            FontMetrics metrics = g2d.getFontMetrics(printFont);

            // Calcular anchos máximos esperados
            int qtyLength = metrics.stringWidth("99999");      // 5 dígitos para cantidad
            int amtLength = metrics.stringWidth("999999.99");  // Subtotal con decimales

            // Separación entre columnas
            int columnGap = 5;

            // Calcular posiciones desde la derecha hacia la izquierda
            int amtPosition = (int)width - amtLength;
            int qtyPosition = amtPosition - columnGap - qtyLength;
            int productPosition = 0;
            int prodLength = qtyPosition - productPosition - columnGap;
            
            
              
        try{
            /*Draw Header*/
            int y;
            if (logoLoaded) {
                int imgWidth = (int)pageFormat.getImageableWidth();
                int imgHeight = (int)(imgWidth / LOGO_RATIO);
                g2d.drawImage(logoImage, 0, 10, imgWidth, imgHeight, null);
                y = 10 + imgHeight + 5;
            } else {
                y = 20;
            }
            int yShift = 10;
            int headerRectHeight=15;
            int headerRectHeighta=40;
            
            ///////////////// Product names Get ///////////
                String  pn1a="coca";
                String pn2a="corona";
                String pn3a="victoria";
                String pn4a="doritos";
            ///////////////// Product names Get ///////////
                
            
            ///////////////// Product price Get ///////////
                int pp1a=12;
                int pp2a=12;
                int pp3a=12;
                int pp4a=12;
                int sum=12;
            ///////////////// Product price Get ///////////

            g2d.drawString("      ********************      ",0,y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;
            String nombre = TicketConfig.getNombre();
            g2d.drawString(nombre, getCenteredX(nombre, (int)width, metrics), y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=headerRectHeight;
            g2d.drawString("      ********************      ",0,y);y+=yShift;
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            for (String linea : TicketConfig.getDireccion()) {
                g2d.drawString(linea, 0, y); y += yShift;
            }
            g2d.drawString("--------------------------------",0,y);y+=headerRectHeight;
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            g2d.drawString("Producto", productPosition, y);
            g2d.drawString("Cant.", getRightAlignedX("Cant.", qtyPosition + qtyLength, metrics), y);
            g2d.drawString("SubT.", getRightAlignedX("SubT.", amtPosition + amtLength, metrics), y);
            y+=yShift;
            g2d.drawString("--------------------------------",0,y);y+=headerRectHeight;
            
            String producto = "";
            String sub = "";
            String cantidad = "";

            for (int i = 0; i < count; i++) {
                producto = proticket[i][0];
                sub = proticket[i][1];
                cantidad = proticket[i][2];

                System.out.println("producto: " + producto + " " + "subtotal: " + sub);

                // Dividir el nombre del producto en múltiples líneas si es necesario
                String[] productLines = wrapText(producto, prodLength, metrics);

                // Primera línea: nombre + cantidad + subtotal
                g2d.drawString(productLines[0], productPosition, y);
                g2d.drawString(cantidad, getRightAlignedX(cantidad, qtyPosition + qtyLength, metrics), y);
                String subFormatted = formatCurrency(sub);
                g2d.drawString(subFormatted, getRightAlignedX(subFormatted, amtPosition + metrics.stringWidth(subFormatted), metrics), y);
                y += yShift;

                // Líneas adicionales del nombre del producto (solo texto)
                for (int j = 1; j < productLines.length; j++) {
                    g2d.drawString(productLines[j], productPosition, y);
                    y += yShift;
                }
            }
            
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            String totalFormatted = formatCurrency(String.valueOf(totall));
            g2d.drawString("Total: "+totalFormatted, getRightAlignedX("Total: "+totalFormatted, (int)width, metrics), y);y+=yShift;
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            if (folio != null && !folio.isEmpty()) {
                g2d.drawString("Folio: " + folio, 0, y); y += yShift;
                // Unica diferencia con el ticket de venta: la leyenda de reimpresion.
                if (leyendaReimpresion != null && !leyendaReimpresion.isEmpty()) {
                    g2d.drawString(leyendaReimpresion, 0, y); y += yShift;
                }
            }
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
            LocalDateTime fechaTicket = (fechaHora != null) ? fechaHora : LocalDateTime.now();
            String Fecha = dtf.format(fechaTicket);
            g2d.drawString(""+Fecha         ,0,y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;
            g2d.drawString("      GRACIAS POR VISITAR       ",0,y);y+=yShift;
            g2d.drawString(nombre, getCenteredX(nombre, (int)width, metrics), y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;
            y += 5;
            Font smallFont = new Font("Monospaced", Font.PLAIN, (int) (TicketConfig.getTicketFontSize() - 2));
            g2d.setFont(smallFont);
            FontMetrics smallMetrics = g2d.getFontMetrics(smallFont);
            for (String leyenda : TicketConfig.getLeyenda()) {
                if (leyenda.isEmpty()) {
                    y += 3; // línea vacía = pequeña separación
                } else {
                    g2d.drawString(leyenda, getCenteredX(leyenda, (int)width, smallMetrics), y); y += yShift;
                }
            }
            g2d.setFont(printFont);
            y += 5;
            g2d.drawString("********************************",0,y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;
                              
             
           
            
//            g2d.setFont(new Font("Monospaced",Font.BOLD,10));
//            g2d.drawString("Customer Shopping Invoice", 30,y);y+=yShift; 
          

    }
    catch(Exception r){
    r.printStackTrace();
    }

              result = PAGE_EXISTS;    
          }    
          return result; 
        }
        
        
    
}

    

public void imprimir(String[][] pro, int filas, float total, String folio, LocalDateTime fechaHora){
    imprimir(pro, filas, total, folio, fechaHora, null);
}

    /**
     * Igual que imprimir() de 5 parametros, pero con una leyenda opcional de reimpresion
     * que se dibuja bajo el folio. Con null el ticket sale identico al de una venta.
     */
public void imprimir(String[][] pro, int filas, float total, String folio, LocalDateTime fechaHora,
                     String leyendaReimpresion){
    this.leyendaReimpresion = leyendaReimpresion;
    totall = total;
    proticket = pro;
    count = filas;
    this.folio = folio;
    this.fechaHora = fechaHora;
    
    PrinterJob pj = PrinterJob.getPrinterJob();        
        pj.setPrintable(new BillPrintable(),getPageFormat(pj));
        
        if (pj.printDialog()) {
            try {
                pj.print();
            } catch (PrinterException ex) {
            }
        }else{
            System.out.println("Ventas.ticket.imprimir()");
        }
}
}


