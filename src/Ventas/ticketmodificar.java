/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package Ventas;

import Config.TicketConfig;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import static java.awt.print.Printable.NO_SUCH_PAGE;
import static java.awt.print.Printable.PAGE_EXISTS;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 *
 * @author 4423449426
 */
public class ticketmodificar {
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

        private int getRightAlignedX(String text, int rightEdge, FontMetrics metrics) {
            int textWidth = metrics.stringWidth(text);
            return rightEdge - textWidth;
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
            
            int result = NO_SUCH_PAGE;    
        if (pageIndex == 0) {                    
        
            Graphics2D g2d = (Graphics2D) graphics;                    

            double width = pageFormat.getImageableWidth();                    
           
            g2d.translate((int) pageFormat.getImageableX(),(int) pageFormat.getImageableY()); 

            ////////// code by alqama//////////////

            Font printFont = new Font("Monospaced", Font.PLAIN, (int) TicketConfig.getTicketFontSize());
            FontMetrics metrics = g2d.getFontMetrics(printFont);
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
            
            String Nombre = "";
            String Stock = "";
            String info_stock = "";
            String costo = "";
            String precio ="";
            ///////////////// Product price Get ///////////
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
            String Fecha = dtf.format(LocalDateTime.now());
            
            g2d.setFont(printFont);
            g2d.drawString("--------------------------------", 0, y); y += yShift;
            g2d.drawString("Fecha de ejecución:", 0, y); y += yShift;
            g2d.drawString(Fecha, 0, y); y += yShift;
            g2d.drawString("--------------------------------", 0, y); y += headerRectHeight;
            for (int i = 0; i < count; i++) {
                    Nombre = proticket[i][0];
                    Stock = proticket[i][1];
                    info_stock = proticket[i][2];
                    costo = proticket[i][3];
                    precio = proticket[i][4];

                    g2d.drawString(Nombre, productPosition, y);
                    g2d.drawString(costo, getRightAlignedX(costo, pricePosition + priceLength, metrics), y);
                    g2d.drawString(precio, getRightAlignedX(precio, qtyPosition + qtyLength, metrics), y); y += yShift;
                    g2d.drawString(Stock, productPosition, y);
                    g2d.drawString(info_stock, getRightAlignedX(info_stock, amtPosition + amtLength, metrics), y); y += yShift;
            }
            
            g2d.drawString("--------------------------------",0,y);y+=yShift;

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
