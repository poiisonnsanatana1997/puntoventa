/*
 * Arqueo de caja (corte de caja chica).
 *
 * Se muestra como DIALOGO modal, con el mismo esqueleto que la reimpresion
 * de ticket (Ventas.DialogoReimpresion): panel de arriba con los datos del
 * arqueo, bloque central con la captura y la vista previa del comprobante, y
 * botones abajo a la derecha.
 *
 * El turno es el dia natural del arqueo, del usuario que tiene la sesion
 * iniciada: desde las 00:00:00 de ese dia hasta el momento del conteo.
 *
 * Solo hay UN arqueo por dia y por usuario: si ya existe, el formulario se
 * abre con los datos guardados y el boton dice "Actualizar". Cada usuario
 * solo ve y modifica el suyo.
 *
 * La pantalla es deliberadamente simple. Cinco campos y un resultado:
 *
 *     Billetes  ┐
 *     Monedas   ┘--> Efectivo en la caja  ┐
 *     Tarjeta  --------------------------┴--> Hay en la caja
 *
 *     Fondo  +  Vendiste en el turno  -  Retiro  =  Deberia haber en la caja
 *
 *     Diferencia = Hay - Deberia
 *
 * El fondo de caja es la base con la que se abrio la gaveta (el cambio para
 * dar vuelto). Va aparte del efectivo contado: es dinero que hay en la caja
 * pero que no es venta, asi que se suma al esperado. Si no se tiene en
 * cuenta, la caja siempre aparece con "sobran" la base.
 *
 * El conteo de efectivo es por TOTALES (no por denominacion): total de
 * billetes y total de monedas.
 */
package Vistas;

import Inventario.ArqueoRegistro;
import Inventario.imprimirarqueo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class ArqueoCaja extends JDialog {

    /** Formato de las fechas de la base (mismo que ventas.fecha). */
    private static final DateTimeFormatter FORMATO_VENTAS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** Formato de fecha del ticket. */
    private static final DateTimeFormatter FORMATO_TICKET =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /** Usuario con la sesion iniciada (el Dueño del arqueo). */
    private final String idUsuario;
    /** Dia al que corresponde el arqueo. */
    private final LocalDate dia;

    /** true si ya habia un arqueo guardado de ese dia: se edita, no se crea. */
    private boolean esEdicion;
    /** Datos del registro guardado (si esEdicion). */
    private ArqueoRegistro.Registro registro;

    // ---- los 5 campos ----
    /** Fondo de caja: la base con la que se abrio la gaveta. */
    private final JTextField campoFondo = new JTextField();
    private final JTextField campoBilletes = new JTextField();
    private final JTextField campoMonedas = new JTextField();
    private final JTextField campoTarjeta = new JTextField();
    private final JTextField campoRetiro = new JTextField();

    // ---- resultado ----
    private final JLabel etiquetaEstado = new JLabel(" ");
    private final JTextArea vistaPrevia = new JTextArea();

    private double ventasTurno;

    public ArqueoCaja(Window owner, String idUsuario, LocalDate dia) {
        super(owner, "Arqueo de caja", ModalityType.APPLICATION_MODAL);
        this.idUsuario = idUsuario == null ? "" : idUsuario.trim();
        this.dia = dia == null ? LocalDate.now() : dia;
        cargarRegistro();
        cargarVentasDelTurno();
        construir();
        if (esEdicion) {
            llenarCampos();
        }
        recalcular();
    }

    // =====================================================================
    // Datos
    // =====================================================================

    /** Busca si ya hay un arqueo de este usuario para este dia. */
    private void cargarRegistro() {
        try {
            registro = ArqueoRegistro.buscar(idUsuario, dia);
            esEdicion = registro != null;
        } catch (Exception e) {
            registro = null;
            esEdicion = false;
            JOptionPane.showMessageDialog(this,
                    "No se pudo revisar si ya habia un arqueo guardado:\n" + e.getMessage(),
                    "Arqueo de caja", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Total vendido por el usuario en el dia, hasta el momento del conteo. */
    private void cargarVentasDelTurno() {
        LocalDateTime hasta = LocalDateTime.now();
        if (dia.isBefore(LocalDate.now())) {
            // Dia pasado: el turno cierra al final de ese dia.
            hasta = dia.plusDays(1).atStartOfDay().minusSeconds(1);
        }
        try {
            ventasTurno = ArqueoRegistro.ventasDelDia(idUsuario, dia, hasta);
        } catch (Exception e) {
            ventasTurno = 0;
            JOptionPane.showMessageDialog(this,
                    "Error al leer las ventas del turno:\n" + e.getMessage(),
                    "Arqueo de caja", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =====================================================================
    // Armado
    // =====================================================================

    private void construir() {
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // ---- Encabezado ----
        add(encabezado(), BorderLayout.NORTH);

        // ---- Captura + vista previa ----
        JPanel centro = new JPanel();
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(formulario());
        centro.add(Box.createVerticalStrut(10));
        centro.add(previa());
        add(centro, BorderLayout.CENTER);

        // ---- Botones ----
        JPanel abajo = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        abajo.add(botonCerrar);
        abajo.add(botonImprimir);
        abajo.add(botonGuardar);
        add(abajo, BorderLayout.SOUTH);

        prepararBotones();
        escucharCambios();

        pack();
        setLocationRelativeTo(getOwner());
    }

    private JPanel encabezado() {
        JPanel p = new JPanel(new BorderLayout(10, 0));

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        JLabel titulo = new JLabel("Arqueo de caja");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 18));
        textos.add(titulo);

        JLabel sub = new JLabel(esEdicion
                ? "Ya existe un arqueo de este dia: estas modificando el registro"
                : "Primer arqueo de este dia: se registrara al guardar");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sub.setForeground(new Color(110, 110, 110));
        textos.add(sub);
        p.add(textos, BorderLayout.CENTER);

        JLabel quien = new JLabel(dia.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + "  ·  " + nombreUsuario());
        quien.setFont(new Font("SansSerif", Font.PLAIN, 13));
        p.add(quien, BorderLayout.EAST);
        return p;
    }

    /** Formulario de captura: los 4 campos y el estado del cuadre. */
    private JPanel formulario() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Conteo"),
                BorderFactory.createEmptyBorder(8, 10, 10, 10)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        p.add(fila("Vendiste en el turno", etiquetaMoneda(ventasTurno)));
        p.add(Box.createVerticalStrut(10));

        p.add(fila("Fondo en la gaveta", campoFondo));
        p.add(fila("Billetes", campoBilletes));
        p.add(fila("Monedas", campoMonedas));
        p.add(fila("Cobrado con tarjeta", campoTarjeta));
        p.add(fila("Sacaste de la caja", campoRetiro));
        p.add(Box.createVerticalStrut(10));

        etiquetaEstado.setFont(new Font("SansSerif", Font.BOLD, 14));
        etiquetaEstado.setName("estado");
        etiquetaEstado.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(etiquetaEstado);
        return p;
    }

    /** Vista previa del comprobante, tal como va a salir en el ticket. */
    private JScrollPane previa() {
        vistaPrevia.setEditable(false);
        vistaPrevia.setFont(new Font("Monospaced", Font.PLAIN, 12));
        vistaPrevia.setRows(24);
        vistaPrevia.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JScrollPane scroll = new JScrollPane(vistaPrevia);
        scroll.setPreferredSize(new Dimension(560, 330));
        scroll.setBorder(BorderFactory.createTitledBorder("Vista previa del comprobante"));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        return scroll;
    }

    /** Una fila: etiqueta a la izquierda, valor o campo a la derecha. */
    private JPanel fila(String etiqueta, Component valor) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel l = new JLabel(etiqueta);
        l.setPreferredSize(new Dimension(180, 24));
        p.add(l, BorderLayout.WEST);
        if (valor instanceof JTextField) {
            JTextField c = (JTextField) valor;
            c.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            c.setPreferredSize(new Dimension(140, 24));
        } else if (valor instanceof JLabel) {
            JLabel v = (JLabel) valor;
            v.setFont(new Font("SansSerif", Font.BOLD, 14));
            v.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            v.setPreferredSize(new Dimension(140, 24));
        }
        p.add(valor, BorderLayout.EAST);
        return p;
    }

    // =====================================================================
    // Botones
    // =====================================================================

    private final JButton botonGuardar = new JButton();
    private final JButton botonImprimir = new JButton("Imprimir");
    private final JButton botonCerrar = new JButton("Cerrar");

    private void prepararBotones() {
        botonGuardar.setText(esEdicion ? "Actualizar arqueo" : "Guardar arqueo");
        botonGuardar.setFont(new Font("SansSerif", Font.BOLD, 14));
        botonGuardar.addActionListener(e -> guardar());
        botonImprimir.addActionListener(e -> imprimirComprobante());
        botonCerrar.addActionListener(e -> dispose());
    }

    // =====================================================================
    // Calculo
    // =====================================================================

    private void llenarCampos() {
        campoFondo.setText(String.valueOf(registro.fondoInicial));
        campoBilletes.setText(String.valueOf(registro.billetes));
        campoMonedas.setText(String.valueOf(registro.monedas));
        campoTarjeta.setText(String.valueOf(registro.tarjeta));
        campoRetiro.setText(String.valueOf(registro.retiro));
    }

    /**
     * Resultado del cuadre: lo capturado y lo que se espera en la caja.
     */
    private static class Cuadre {
        double fondo;
        double billetes;
        double monedas;
        double efectivo;
        double tarjeta;
        double retiro;
        double deberia;
        double hay;
        double diferencia;
    }

    /**
     * Calcula el cuadre con lo capturado en el formulario.
     *
     * El fondo de caja (la base con la que se abrio la gaveta) se suma al
     * total vendido: hay dinero en la caja que no es venta.
     *
     *     deberia = fondo + ventas del turno - retiro
     *     hay     = efectivo + tarjeta
     */
    private Cuadre calcular() {
        Cuadre c = new Cuadre();
        c.fondo = valor(campoFondo);
        c.billetes = valor(campoBilletes);
        c.monedas = valor(campoMonedas);
        c.efectivo = c.billetes + c.monedas;
        c.tarjeta = valor(campoTarjeta);
        c.retiro = valor(campoRetiro);
        c.deberia = ventasTurno + c.fondo - c.retiro;
        c.hay = c.efectivo + c.tarjeta;
        c.diferencia = c.hay - c.deberia;
        return c;
    }

    private void recalcular() {
        Cuadre c = calcular();

        etiquetaEstado.setText("Diferencia: " + moneda(c.diferencia) + "   ·   " + estado(c.diferencia));
        if (Math.abs(c.diferencia) < 0.005) {
            etiquetaEstado.setForeground(new Color(0, 130, 0));
        } else {
            etiquetaEstado.setForeground(new Color(190, 0, 0));
        }
        vistaPrevia.setText(armarVistaPrevia(c));
        vistaPrevia.setCaretPosition(0);
    }

    private String estado(double diferencia) {
        if (Math.abs(diferencia) < 0.005) {
            return "✓ Cuadra";
        }
        return diferencia < 0 ? "Falta " + moneda(-diferencia) : "Sobran " + moneda(diferencia);
    }

    /** Arma el texto del comprobante, igual que el ticket impreso. */
    private String armarVistaPrevia(Cuadre c) {
        StringBuilder sb = new StringBuilder();
        sb.append("********************************\n");
        sb.append(pad(Config.TicketConfig.getNombre())).append("\n");
        sb.append("********************************\n");
        sb.append("--------------------------------\n");
        sb.append("COMPROBANTE DE CORTE DE CAJA\n");
        sb.append("Cajero: ").append(nombreUsuario()).append("\n");
        sb.append(LocalDateTime.now().format(FORMATO_TICKET)).append("\n");
        sb.append("--------------------------------\n");
        sb.append(importe(etiquetaVentas(), ventasTurno)).append("\n");
        sb.append(importe("Fondo en la gaveta", c.fondo)).append("\n");
        sb.append(importe("  Billetes", c.billetes)).append("\n");
        sb.append(importe("  Monedas", c.monedas)).append("\n");
        sb.append(importe("  Efectivo en la caja", c.efectivo)).append("\n");
        sb.append(importe("Cobrado con tarjeta", c.tarjeta)).append("\n");
        sb.append(importe("Sacaste de la caja", c.retiro)).append("\n");
        sb.append("--------------------------------\n");
        sb.append(importe("Deberia haber", c.deberia)).append("\n");
        sb.append(importe("Hay en la caja", c.hay)).append("\n");
        sb.append(importe("Diferencia", c.diferencia)).append("\n");
        sb.append(estadoSinIcono(c.diferencia)).append("\n");
        sb.append("--------------------------------\n");
        sb.append("********************************\n");
        sb.append("      GRACIAS POR VISITAR       \n");
        sb.append("********************************");
        return sb.toString();
    }

    /** "Etiqueta" a la izquierda e importe a la derecha, como en el ticket. */
    private String importe(String etiqueta, double valor) {
        return String.format("%-22s%16s", etiqueta, moneda(valor));
    }

    private String pad(String texto) {
        if (texto.length() >= 32) {
            return texto;
        }
        int espacios = (32 - texto.length()) / 2;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < espacios; i++) {
            sb.append(' ');
        }
        sb.append(texto);
        return sb.toString();
    }

    private String etiquetaVentas() {
        if (dia.equals(LocalDate.now())) {
            return "Vendiste hoy";
        }
        return "Vendiste " + dia.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String estadoSinIcono(double diferencia) {
        if (Math.abs(diferencia) < 0.005) {
            return "Cuadra";
        }
        return diferencia < 0 ? "Falta " + moneda(-diferencia) : "Sobran " + moneda(diferencia);
    }

    /** Recalcular en vivo con cada cambio. */
    private void escucharCambios() {
        DocumentListener listener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { recalcular(); }
            public void removeUpdate(DocumentEvent e) { recalcular(); }
            public void changedUpdate(DocumentEvent e) { recalcular(); }
        };
        for (JTextField c : new JTextField[]{
                campoFondo, campoBilletes, campoMonedas, campoTarjeta, campoRetiro}) {
            c.getDocument().addDocumentListener(listener);
        }
    }

    // =====================================================================
    // Guardado e impresion
    // =====================================================================

    private void guardar() {
        Cuadre c = calcular();

        if (c.efectivo == 0 && c.tarjeta == 0) {
            JOptionPane.showMessageDialog(this,
                    "Captura al menos el total de billetes o el de monedas",
                    "Arqueo de caja", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (c.fondo < 0) {
            JOptionPane.showMessageDialog(this,
                    "El fondo de caja no puede ser negativo",
                    "Arqueo de caja", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ArqueoRegistro.Registro r = new ArqueoRegistro.Registro();
        r.idUsuario = idUsuario;
        r.dia = dia;
        r.fecha = LocalDateTime.now();
        r.ventasTurno = ventasTurno;
        r.fondoInicial = c.fondo;
        r.retiro = c.retiro;
        r.billetes = c.billetes;
        r.monedas = c.monedas;
        r.efectivo = c.efectivo;
        r.tarjeta = c.tarjeta;
        r.totalContado = c.hay;
        r.diferencia = c.diferencia;

        try {
            ArqueoRegistro.guardar(r);
            JOptionPane.showMessageDialog(this,
                    Math.abs(c.diferencia) < 0.005
                        ? "Arqueo guardado. La caja CUADRA."
                        : "Arqueo guardado con diferencia de " + moneda(c.diferencia) + ".",
                    "Arqueo de caja", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (Exception e) {
            String extra = "";
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("dia") || msg.contains("Duplicate entry")) {
                extra = "\n\nFalta ejecutar la actualizacion de la tabla. "
                        + "Corre docs/sql/crear_caja.sql en la base de datos.";
            }
            JOptionPane.showMessageDialog(this,
                    "Error al guardar el arqueo:\n" + msg + extra,
                    "Arqueo de caja", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Imprime el comprobante con lo que hay en el formulario. */
    private void imprimirComprobante() {
        Cuadre c = calcular();

        imprimirarqueo t = new imprimirarqueo();
        t.usuario = nombreUsuario();
        t.fechaHora = LocalDateTime.now();
        t.etiquetaVentas = etiquetaVentas();
        t.vendiste = ventasTurno;
        t.fondo = c.fondo;
        t.billetes = c.billetes;
        t.monedas = c.monedas;
        t.efectivo = c.efectivo;
        t.tarjeta = c.tarjeta;
        t.retiro = c.retiro;
        t.deberia = c.deberia;
        t.hay = c.hay;
        t.diferencia = c.diferencia;
        t.imprimir();
    }

    // =====================================================================
    // Utilidades
    // =====================================================================

    /** Nombre del usuario con la sesion iniciada. */
    private String nombreUsuario() {
        if (idUsuario.isEmpty()) {
            return "";
        }
        try (java.sql.Connection con = new Conexion.conexion().conexion()) {
            if (con == null) {
                return idUsuario;
            }
            try (java.sql.PreparedStatement ps = con.prepareStatement(
                    "SELECT Nombre FROM usuario WHERE id_usuario = ?")) {
                ps.setString(1, idUsuario);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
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
    static double valor(JTextField campo) {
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

    /** Etiqueta fija con el importe (para el resultado del turno). */
    private JLabel etiquetaMoneda(double valor) {
        JLabel l = new JLabel(moneda(valor));
        l.setName("ventas");
        return l;
    }
}
