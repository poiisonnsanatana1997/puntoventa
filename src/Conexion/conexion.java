package Conexion;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import javax.swing.JOptionPane;

/**
 * Database connection factory. Credentials are read from db.properties in the
 * working directory (next to PuntoVenta.jar), never from source code.
 */
public class conexion {
    private static final String CONFIG_FILE = "db.properties";
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/puntoventa2?useSSL=false";

    // Cached only after a successful load, so a missing file can be fixed without restarting.
    private static Properties config;

    public Connection con;

    public Connection conexion() {
        Properties cfg = loadConfig();
        if (cfg == null) {
            return null;
        }
        try {
            Class.forName("com.mysql.jdbc.Driver");
            con = DriverManager.getConnection(
                    cfg.getProperty("db.url", DEFAULT_URL),
                    cfg.getProperty("db.user"),
                    cfg.getProperty("db.password"));
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "No se pudo conectar a la base de datos:\n" + e.getMessage(),
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
            con = null;
        }
        return con;
    }

    private static synchronized Properties loadConfig() {
        if (config != null) {
            return config;
        }
        File file = new File(System.getProperty("user.dir"), CONFIG_FILE);
        Properties prop = new Properties();
        try (FileInputStream fis = new FileInputStream(file)) {
            prop.load(fis);
        } catch (IOException e) {
            showConfigError("No se encontró o no se pudo leer " + file.getAbsolutePath()
                    + "\nCree el archivo a partir de db.properties.example.");
            return null;
        }
        if (isBlank(prop.getProperty("db.user")) || prop.getProperty("db.password") == null) {
            showConfigError("Faltan db.user o db.password en " + file.getAbsolutePath());
            return null;
        }
        config = prop;
        return config;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static void showConfigError(String message) {
        JOptionPane.showMessageDialog(null, message,
                "Configuración de base de datos", JOptionPane.ERROR_MESSAGE);
    }
}
