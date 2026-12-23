package Config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * Ticket settings read from ticket.properties in the working directory (next to
 * PuntoVenta.jar). The file is re-read on every call so edits apply without
 * restarting. Missing file or keys fall back to the defaults below.
 */
public class TicketConfig {
    private static final String CONFIG_FILE = "ticket.properties";
    private static final double DEFAULT_WIDTH_CM = 8.0;

    private static final String DEFAULT_NOMBRE = "MODELORAMA TRES CANTOS";
    private static final List<String> DEFAULT_DIRECCION = Arrays.asList(
            "Carrt. Acapulco Pinotepa S/N",
            "Plan de los Amates, Aca. Gro.");
    private static final List<String> DEFAULT_LEYENDA = Arrays.asList(
            "Este comprobante es indispensable",
            "para cualquier cambio, devolucion",
            "o aclaracion.",
            "",
            "Al realizar su compra, el cliente",
            "acepta las politicas y terminos",
            "establecidos por la tienda.");

    private static Properties load() {
        Properties prop = new Properties();
        File file = new File(System.getProperty("user.dir"), CONFIG_FILE);
        try (Reader in = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            prop.load(in);
        } catch (IOException e) {
            // Sin archivo: se usan los valores por defecto.
        }
        return prop;
    }

    public static double getTicketWidthCM() {
        try {
            double value = Double.parseDouble(load().getProperty("ticket.width", "80").trim()) / 10.0;
            return (value == 5.8 || value == 8.0) ? value : DEFAULT_WIDTH_CM;
        } catch (NumberFormatException e) {
            return DEFAULT_WIDTH_CM;
        }
    }

    public static double getTicketFontSize() {
        double width = getTicketWidthCM();
        return (width >= 7.0) ? 10.0 : 9.0;
    }

    public static double getLogoHeightMM() {
        double ratio = 400.0 / 112.0;
        double widthPixels = (getTicketWidthCM() * 72) / 2.54;
        double heightPixels = widthPixels / ratio;
        return (heightPixels * 2.54) / 72;
    }

    /** Nombre del negocio (encabezado y pie del ticket). */
    public static String getNombre() {
        return load().getProperty("ticket.nombre", DEFAULT_NOMBRE).trim();
    }

    /** Líneas de dirección: ticket.direccion.1, ticket.direccion.2, ... */
    public static List<String> getDireccion() {
        return getLines(load(), "ticket.direccion.", DEFAULT_DIRECCION);
    }

    /** Leyenda al pie: ticket.leyenda.1, ticket.leyenda.2, ... (vacía = separación). */
    public static List<String> getLeyenda() {
        return getLines(load(), "ticket.leyenda.", DEFAULT_LEYENDA);
    }

    /** Reads numbered keys prefix1, prefix2, ... until the first missing one. */
    private static List<String> getLines(Properties prop, String prefix, List<String> defaults) {
        List<String> lines = new ArrayList<>();
        for (int i = 1; prop.containsKey(prefix + i); i++) {
            lines.add(prop.getProperty(prefix + i).trim());
        }
        return lines.isEmpty() ? defaults : lines;
    }
}
