/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Inventario;

import Config.TicketConfig;

/**
 *
 * @author 4423449426
 */
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.awt.FontMetrics;
import static java.awt.print.Printable.NO_SUCH_PAGE;
import static java.awt.print.Printable.PAGE_EXISTS;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class imprimirinventario {
    String[][] proticket;
    int count = 0;
    int totall = 0;
    
    
      public PageFormat getPageFormat(PrinterJob pj)
{
    
    PageFormat pf = pj.defaultPage();
    Paper paper = pf.getPaper();    

    double middleHeight =80.0;  
    double headerHeight = 20.0;                  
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

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
            
            int result = NO_SUCH_PAGE;    
        if (pageIndex == 0) {                    
        
            Graphics2D g2d = (Graphics2D) graphics;                    

            double width = pageFormat.getImageableWidth();                    
           
            g2d.translate((int) pageFormat.getImageableX(),(int) pageFormat.getImageableY()); 

            ////////// code by alqama//////////////

            FontMetrics metrics=g2d.getFontMetrics(new Font("Arial",Font.BOLD,5));
        //    int idLength=metrics.stringWidth("000000");
            //int idLength=metrics.stringWidth("00");
            int idLength=metrics.stringWidth("000");
            int amtLength=metrics.stringWidth("000000");
            int qtyLength=metrics.stringWidth("00000");
            int priceLength=metrics.stringWidth("000000");
            int prodLength=(int)width - idLength - amtLength - qtyLength - priceLength-17;

            
            int productPosition = 0;
            int discountPosition= prodLength+5;
            int pricePosition = discountPosition +idLength+10;
            int qtyPosition=pricePosition + priceLength + 4;
            int amtPosition=qtyPosition + qtyLength;
            
            
              
        try{
            int y=20;
            int yShift = 10;
            int headerRectHeight=15;
            int headerRectHeighta=40;
            
            String fecha = "";
            String Nombre = "";
            String codido_pron = "";
            String cantidad = "";
            String Subtotal = "";
            String folio = "";
            ///////////////// Product price Get ///////////
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
            String Fecha = dtf.format(LocalDateTime.now());
             g2d.setFont(new Font("Monospaced",Font.PLAIN,7));
            g2d.drawString("      ********************      ",0,y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;
            String nombre = TicketConfig.getNombre();
            g2d.drawString(nombre, ((int)width - g2d.getFontMetrics().stringWidth(nombre)) / 2, y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=headerRectHeight;
            g2d.drawString("      ********************      ",0,y);y+=yShift;
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            g2d.drawString("Fecha de ejecución:",0,y);y+=yShift;
            g2d.drawString(Fecha,0,y);y+=yShift;
            g2d.drawString("--------------------------------",0,y);y+=headerRectHeight;
            for (int i = 0; i < count; i++) {
                    fecha = proticket[i][0];
                    Nombre = proticket[i][1];
                    codido_pron =proticket[i][2];
                    cantidad =proticket[i][3];
                    Subtotal =proticket[i][4];
                    folio = proticket[i][5] == null ? "" : proticket[i][5];
                    
                    g2d.drawString(fecha,0,y);
                    g2d.drawString(Nombre,60,y);y+=yShift;
                    g2d.drawString(codido_pron,0,y);
                    g2d.drawString(cantidad,90,y);
                    g2d.drawString(Subtotal,120,y);y+=yShift;
                    // Folio(s) de la(s) venta(s) de esta fila. Varias ventas consolidadas
                    // pueden traer varios folios separados por coma, asi que se parte en lineas.
                    if (!folio.isEmpty()) {
                        for (String f : folio.split(", ")) {
                            g2d.drawString("Folio: " + f, 0, y);
                            y += yShift;
                        }
                    }
            }
            
            g2d.drawString("--------------------------------",0,y);y+=yShift;
            g2d.drawString("Total: "+totall+"               ",0,y);y+=yShift;
            g2d.drawString("********************************",0,y);y+=yShift;

    }
    catch(Exception r){
    r.printStackTrace();
    }

              result = PAGE_EXISTS;    
          }    
          return result; 
        }
        
        
    
}

    

public void imprimir(String[][] pro, int filas, int total){
    totall = total;
    proticket = pro;
    count = filas;
    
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
