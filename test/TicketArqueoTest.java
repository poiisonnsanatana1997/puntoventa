import java.awt.*; import java.awt.image.BufferedImage; import java.awt.print.*;
import java.lang.reflect.*; import javax.imageio.ImageIO; import java.io.File;
import java.time.LocalDateTime;

public class TicketArqueoTest {
    static int ok=0, fail=0;
    static void chk(String n, boolean c, String d){ System.out.printf("%s %-46s %s%n", c?"OK  ":"FAIL", n, d); if(c)ok++; else fail++; }

    public static void main(String[] a) throws Exception {
        Class<?> k = Class.forName("Inventario.imprimirarqueo");
        Object t = k.getDeclaredConstructor().newInstance();
        set(k,t,"usuario","Cajero de prueba");
        set(k,t,"fechaHora", LocalDateTime.of(2026,12,28,21,15,0));
        set(k,t,"vendiste", 290.50);
        set(k,t,"billetes", 200.00);
        set(k,t,"monedas", 50.00);
        set(k,t,"efectivo", 250.00);
        set(k,t,"tarjeta", 40.50);
        set(k,t,"retiro", 25.00);
        set(k,t,"deberia", 265.50);
        set(k,t,"hay", 290.50);
        set(k,t,"diferencia", 25.00);

        // renderizar a imagen
        Method gpf = k.getDeclaredMethod("getPageFormat", PrinterJob.class); gpf.setAccessible(true);
        PageFormat pf = (PageFormat) gpf.invoke(t, PrinterJob.getPrinterJob());
        Class<?> billCls=null;
        for (Class<?> c : k.getDeclaredClasses()) if (c.getSimpleName().equals("BillPrintable")) billCls=c;
        Constructor<?> ct = billCls.getDeclaredConstructor(k); ct.setAccessible(true);
        Object bill = ct.newInstance(t);

        int W=(int)pf.getPaper().getWidth(), H=(int)pf.getPaper().getHeight();
        BufferedImage img=new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();
        g.setColor(Color.WHITE); g.fillRect(0,0,W,H); g.setColor(Color.BLACK);
        int r = ((Printable) bill).print(g, pf, 0);
        g.dispose();
        ImageIO.write(img, "png", new File("/tmp/ticket-arqueo.png"));

        chk("el ticket se renderiza", r == 0, "print()=" + r);
        chk("papel de 80 mm", W == 226 || W == 227, W + " pt de ancho");
        // el contenido dibujado ocupa una fraccion del alto (no esta vacio)
        int dark=0;
        for (int y=0;y<600;y++) for (int x=0;x<W;x++) if ((img.getRGB(x,y)&0xFFFFFF)!=0xFFFFFF) dark++;
        chk("tiene contenido dibujado", dark > 2000, dark + " px con texto");
        System.out.println("   render: /tmp/ticket-arqueo.png (" + W + "x" + H + ")");

        System.out.printf("%n== TICKET ARQUEO: %d OK / %d FAIL ==%n", ok, fail);
        System.exit(fail>0?1:0);
    }
    static void set(Class<?> k, Object o, String f, Object v) throws Exception {
        Field fl=k.getDeclaredField(f); fl.setAccessible(true); fl.set(o,v);
    }
}
