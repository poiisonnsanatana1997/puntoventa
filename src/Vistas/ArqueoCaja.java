/*
 * Arqueo de caja (corte de caja chica).
 *
 * El turno es el dia natural en que se hace el arqueo, del usuario que tiene
 * la sesion iniciada: desde las 00:00:00 de hoy hasta el momento del conteo.
 *
 * La pantalla es deliberadamente simple. Cuatro campos y un resultado:
 *
 *     Billetes  ┐
 *     Monedas   ┘--> Efectivo en la caja  ┐
 *     Tarjeta  --------------------------┴--> Hay en la caja
 *
 *     Vendiste hoy (del turno)  -  Retiro  =  Deberia haber en la caja
 *
 *     Diferencia = Hay - Deberia
 *
 * El conteo de efectivo es por TOTALES (no por denominacion): total de
 * billetes y total de monedas.
 *
 * No se agrega medio de pago a la tabla ventas: el cuadre es contra el total
 * vendido del turno.
 */
package Vistas;

import Conexion.conexion;
// En el paquete Vistas ya hay una CLASE llamada Inventario (el JInternalFrame),
// asi que hay que importar el ticket a mano para no resolver al paquete.
import Inventario.imprimirarqueo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class ArqueoCaja extends javax.swing.JInternalFrame {

    /** Formato de ventas.fecha (varchar). */
    private static final DateTimeFormatter FORMATO_VENTAS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Usuario con la sesion iniciada (el del corte). */
    private String idUsuario;

    // ---- los 4 campos ----
    private javax.swing.JTextField campoBilletes = new javax.swing.JTextField();
    private javax.swing.JTextField campoMonedas = new javax.swing.JTextField();
    private javax.swing.JTextField campoTarjeta = new javax.swing.JTextField();
    private javax.swing.JTextField campoRetiro = new javax.swing.JTextField();

    // ---- resultados ----
    private javax.swing.JLabel etiquetaVendiste = new javax.swing.JLabel("$0.00");
    private javax.swing.JLabel etiquetaEfectivo = new javax.swing.JLabel("$0.00");
    private javax.swing.JLabel etiquetaDeberia = new javax.swing.JLabel("$0.00");
    private javax.swing.JLabel etiquetaHay = new javax.swing.JLabel("$0.00");
    private javax.swing.JLabel etiquetaDiferencia = new javax.swing.JLabel("$0.00");
    private javax.swing.JLabel etiquetaEstado = new javax.swing.JLabel("");

    private double ventasTurno;

    public ArqueoCaja(String idUsuario) {
        this.idUsuario = idUsuario == null ? "" : idUsuario.trim();
        armarPanel();
        cargarVentasDelTurno();
        recalcular();
    }

    // =====================================================================
    // Armado
    // =====================================================================

    private void armarPanel() {
        // GridBagLayout para que el formulario quede centrado con su tamano
        // propio: con BorderLayout.CENTER se estiraba a todo el ancho del
        // escritorio y los importes se iam al borde derecho, fuera de vista.
        javax.swing.JPanel raiz = new javax.swing.JPanel(new java.awt.GridBagLayout());
        javax.swing.JPanel centro = new javax.swing.JPanel();
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        // Solo se limita el ANCHO. Si se fija el preferred size con alto 0 el
        // panel queda con 0 de alto y no se pinta nada.
        centro.setMaximumSize(new Dimension(440, Integer.MAX_VALUE));

        javax.swing.JLabel titulo = new javax.swing.JLabel("Arqueo de caja");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 18));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        centro.add(titulo);
        centro.add(Box.createVerticalStrut(16));

        // ---- Lo que vendiste ----
        centro.add(fila("Vendiste hoy", etiquetaVendiste));
        centro.add(Box.createVerticalStrut(18));

        // ---- Lo que hay en la caja ----
        centro.add(rotulo("EFECTIVO EN LA CAJA"));
        centro.add(fila("Billetes", campoBilletes));
        centro.add(fila("Monedas", campoMonedas));
        separador(centro);
        centro.add(fila("Efectivo", etiquetaEfectivo));
        centro.add(Box.createVerticalStrut(14));

        // ---- Tarjeta y retiro ----
        centro.add(rotulo("TARJETA"));
        centro.add(fila("Cobrado con tarjeta", campoTarjeta));
        centro.add(Box.createVerticalStrut(14));

        centro.add(fila("Sacaste de la caja", campoRetiro));
        centro.add(Box.createVerticalStrut(18));

        // ---- El resultado ----
        separador(centro);
        centro.add(Box.createVerticalStrut(8));
        centro.add(fila("Debería haber en la caja", etiquetaDeberia));
        centro.add(fila("Hay en la caja", etiquetaHay));
        centro.add(Box.createVerticalStrut(6));
        centro.add(fila("Diferencia", etiquetaDiferencia));
        etiquetaEstado.setFont(new Font("SansSerif", Font.BOLD, 14));
        etiquetaEstado.setAlignmentX(Component.LEFT_ALIGNMENT);
        centro.add(etiquetaEstado);
        centro.add(Box.createVerticalGlue());

        // ---- Botones ----
        javax.swing.JPanel botones = new javax.swing.JPanel();
        botones.setLayout(new BoxLayout(botones, BoxLayout.X_AXIS));
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        javax.swing.JButton guardar = new javax.swing.JButton("Guardar arqueo");
        guardar.setFont(new Font("SansSerif", Font.BOLD, 14));
        guardar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        javax.swing.JButton imprimir = new javax.swing.JButton("Imprimir");
        imprimir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        javax.swing.JButton cerrar = new javax.swing.JButton("Cerrar");
        cerrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        botones.add(guardar);
        botones.add(Box.createHorizontalStrut(6));
        botones.add(imprimir);
        botones.add(Box.createHorizontalStrut(6));
        botones.add(cerrar);
        centro.add(botones);

        guardar.addActionListener(e -> guardar());
        imprimir.addActionListener(e -> imprimirComprobante());
        cerrar.addActionListener(e -> dispose());

        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.anchor = java.awt.GridBagConstraints.CENTER;
        raiz.add(centro, gbc);

        getContentPane().removeAll();
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(raiz, BorderLayout.CENTER);
        getContentPane().revalidate();
        getContentPane().repaint();

        // Recalcular en vivo con cada cambio
        DocumentListener listener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { recalcular(); }
            public void removeUpdate(DocumentEvent e) { recalcular(); }
            public void changedUpdate(DocumentEvent e) { recalcular(); }
        };
        for (javax.swing.JTextField c : new javax.swing.JTextField[]{
                campoBilletes, campoMonedas, campoTarjeta, campoRetiro}) {
            c.getDocument().addDocumentListener(listener);
        }
    }

    /** Una fila: etiqueta a la izquierda, valor o campo a la derecha. */
    private javax.swing.JPanel fila(String etiqueta, java.awt.Component valor) {
        javax.swing.JPanel p = new javax.swing.JPanel(new BorderLayout(10, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        javax.swing.JLabel l = new javax.swing.JLabel(etiqueta);
        l.setPreferredSize(new Dimension(170, 24));
        p.add(l, BorderLayout.WEST);
        if (valor instanceof javax.swing.JTextField) {
            javax.swing.JTextField c = (javax.swing.JTextField) valor;
            c.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            c.setPreferredSize(new Dimension(130, 24));
        } else if (valor instanceof javax.swing.JLabel) {
            javax.swing.JLabel v = (javax.swing.JLabel) valor;
            v.setFont(new Font("SansSerif", Font.BOLD, 14));
            v.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            v.setPreferredSize(new Dimension(130, 24));
        }
        p.add(valor, BorderLayout.EAST);
        return p;
    }

    private javax.swing.JLabel rotulo(String texto) {
        javax.swing.JLabel l = new javax.swing.JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(new Color(110, 110, 110));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    private void separador(javax.swing.JPanel destino) {
        javax.swing.JPanel sep = new javax.swing.JPanel();
        sep.setLayout(new BoxLayout(sep, BoxLayout.X_AXIS));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        javax.swing.JSeparator s = new javax.swing.JSeparator();
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.add(s);
        destino.add(sep);
    }

    // =====================================================================
    // Calculo
    // =====================================================================

    /** Total vendido hoy por el usuario de la sesion. */
    private void cargarVentasDelTurno() {
        ventasTurno = 0;
        LocalDateTime desde = LocalDate.now().atStartOfDay();
        LocalDateTime hasta = LocalDateTime.now();
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COALESCE(SUM(total), 0) FROM ventas "
                  + "WHERE id_usuario = ? AND fecha >= ? AND fecha <= ?")) {
                ps.setString(1, idUsuario);
                ps.setString(2, desde.format(FORMATO_VENTAS));
                ps.setString(3, hasta.format(FORMATO_VENTAS));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ventasTurno = rs.getDouble(1);
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al leer las ventas del turno:\n" + e.getMessage(),
                    "Arqueo de caja", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void recalcular() {
        double billetes = valor(campoBilletes);
        double monedas = valor(campoMonedas);
        double efectivo = billetes + monedas;
        double tarjeta = valor(campoTarjeta);
        double retiro = valor(campoRetiro);

        double deberia = ventasTurno - retiro;
        double hay = efectivo + tarjeta;
        double diferencia = hay - deberia;

        // Nombres para poder localizar las etiquetas desde las pruebas.
        etiquetaVendiste.setName("ventas");
        etiquetaDeberia.setName("cuadrar");
        etiquetaHay.setName("contado");
        etiquetaDiferencia.setName("diferencia");
        etiquetaEstado.setName("estado");
        etiquetaEfectivo.setName("efectivo");

        etiquetaVendiste.setText(moneda(ventasTurno));
        etiquetaEfectivo.setText(moneda(efectivo));
        etiquetaDeberia.setText(moneda(deberia));
        etiquetaHay.setText(moneda(hay));
        etiquetaDiferencia.setText(moneda(diferencia));

        if (Math.abs(diferencia) < 0.005) {
            etiquetaEstado.setText("✓ Cuadra");
            etiquetaEstado.setForeground(new Color(0, 130, 0));
            etiquetaDiferencia.setForeground(new Color(0, 130, 0));
        } else if (diferencia < 0) {
            etiquetaEstado.setText("Falta " + moneda(-diferencia));
            etiquetaEstado.setForeground(new Color(190, 0, 0));
            etiquetaDiferencia.setForeground(new Color(190, 0, 0));
        } else {
            etiquetaEstado.setText("Sobran " + moneda(diferencia));
            etiquetaEstado.setForeground(new Color(190, 0, 0));
            etiquetaDiferencia.setForeground(new Color(190, 0, 0));
        }
    }

    /** Nombre del usuario con la sesion iniciada. */
    private String nombreUsuario() {
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return idUsuario;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT Nombre FROM usuario WHERE id_usuario = ?")) {
                ps.setString(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getString(1);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return idUsuario;
    }

    /** Lee un importe del campo: acepta "1250", "$1,250.00", "1,250.50". */
    static double valor(javax.swing.JTextField campo) {
        if (campo == null) {
            return 0d;
        }
        String t = campo.getText().trim().replace("$", "").replace(",", "").replace(" ", "");
        if (t.isEmpty()) {
            return 0d;
        }
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    static String moneda(double v) {
        DecimalFormat df = new DecimalFormat("$#,##0.00");
        df.setRoundingMode(java.math.RoundingMode.HALF_UP);
        return df.format(v);
    }

    // =====================================================================
    // Impresion del comprobante
    // =====================================================================

    /**
     * Imprime el ticket de comprobante del arqueo con los valores que hay en
     * este momento (sin guardar).
     */
    private void imprimirComprobante() {
        double billetes = valor(campoBilletes);
        double monedas = valor(campoMonedas);
        double efectivo = billetes + monedas;
        double tarjeta = valor(campoTarjeta);
        double retiro = valor(campoRetiro);
        double deberia = ventasTurno - retiro;
        double hay = efectivo + tarjeta;
        double diferencia = hay - deberia;

        imprimirarqueo t = new imprimirarqueo();
        t.usuario = nombreUsuario();
        t.fechaHora = java.time.LocalDateTime.now();
        t.vendiste = ventasTurno;
        t.billetes = billetes;
        t.monedas = monedas;
        t.efectivo = efectivo;
        t.tarjeta = tarjeta;
        t.retiro = retiro;
        t.deberia = deberia;
        t.hay = hay;
        t.diferencia = diferencia;
        t.imprimir();
    }

    // =====================================================================
    // Guardado
    // =====================================================================

    private void guardar() {
        double billetes = valor(campoBilletes);
        double monedas = valor(campoMonedas);
        double efectivo = billetes + monedas;
        double tarjeta = valor(campoTarjeta);
        double retiro = valor(campoRetiro);
        double deberia = ventasTurno - retiro;
        double hay = efectivo + tarjeta;
        double diferencia = hay - deberia;

        if (efectivo == 0 && tarjeta == 0) {
            JOptionPane.showMessageDialog(this,
                    "Captura al menos el total de billetes o el de monedas",
                    "Arqueo de caja", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDateTime desde = LocalDate.now().atStartOfDay();
        LocalDateTime hasta = LocalDateTime.now();
        String sql = "INSERT INTO cortes_caja(id_usuario,fecha,desde,hasta,ventas_turno,"
                + "fondo_inicial,retiro,total_billetes,total_monedas,total_efectivo,"
                + "total_tarjeta,total_contado,diferencia,observaciones,activo) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)";
        try (Connection con = new conexion().conexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idUsuario);
            ps.setString(2, hasta.format(FORMATO_VENTAS));
            ps.setString(3, desde.format(FORMATO_VENTAS));
            ps.setString(4, hasta.format(FORMATO_VENTAS));
            ps.setDouble(5, ventasTurno);
            ps.setDouble(6, 0);              // sin fondo inicial en esta version
            ps.setDouble(7, retiro);
            ps.setDouble(8, billetes);
            ps.setDouble(9, monedas);
            ps.setDouble(10, efectivo);
            ps.setDouble(11, tarjeta);
            ps.setDouble(12, hay);
            ps.setDouble(13, diferencia);
            ps.setString(14, "");
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this,
                    Math.abs(diferencia) < 0.005
                        ? "Arqueo guardado. La caja CUADRA."
                        : "Arqueo guardado con diferencia de " + moneda(diferencia) + ".",
                    "Arqueo de caja", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al guardar el arqueo:\n" + e.getMessage(),
                    "Arqueo de caja", JOptionPane.ERROR_MESSAGE);
        }
    }
}
