package Vistas;

import Inventario.ArqueoRegistro;
import Inventario.imprimirarqueo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Reporte de los arqueos de caja de TODOS los usuarios.
 *
 * Vive en ADMINISTRACION, que solo le aparece al administrador, asi que aqui
 * se ven los arqueos de todos los cajeros. Los filtros se combinan entre si:
 *
 *   - Rango de dias, con atajos (hoy, semana, mes, todo).
 *   - Usuario: todos o uno.
 *   - Estado del cuadre: todos, cuadra, falta o sobran.
 *
 * El diseno sigue el del modulo de ReporteVentas: panel de izquierda con
 * secciones numeradas, tabla a la derecha y resultado con los totales.
 */
public class ReportesArqueos extends javax.swing.JInternalFrame {

    /** Formato de la fecha y hora en la tabla. */
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // ---- Filtros ----
    private final com.toedter.calendar.JDateChooser campoDesde =
            new com.toedter.calendar.JDateChooser();
    private final com.toedter.calendar.JDateChooser campoHasta =
            new com.toedter.calendar.JDateChooser();
    private final JComboBox<String> comboUsuario = new JComboBox<>();
    private final JComboBox<String> comboEstado = new JComboBox<>();
    private final JCheckBox checkAgrupar = new JCheckBox();

    // ---- Tabla ----
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Fecha/hora", "Usuario", "Fondo", "Billetes", "Monedas",
                         "Tarjeta", "Retiro", "Venta", "Diferencia", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    /** Los arqueos de la tabla, en el mismo orden (para reimprimir). */
    private final List<ArqueoRegistro.Registro> filas = new ArrayList<>();

    // ---- Resultado ----
    private final JLabel[] etiquetaResumen = new JLabel[5];
    private final JLabel[] valorResumen = new JLabel[5];
    private final JLabel[] etiquetaTotales = new JLabel[6];
    private final JLabel[] valorTotales = new JLabel[6];

    private final JButton botonBuscar = new JButton();
    private final JButton botonImprimir = new JButton();
    private final JButton botonLimpiar = new JButton();

    public ReportesArqueos() {
        setTitle("Reportes de arqueos");
        campoDesde.setDateFormatString("yyyy-MM-dd");
        campoHasta.setDateFormatString("yyyy-MM-dd");
        comboEstado.addItem("Todos");
        comboEstado.addItem("Cuadra");
        comboEstado.addItem("Falta");
        comboEstado.addItem("Sobran");
        redisenarPanel();
        cargarUsuarios();
        atajoMes();
        buscar();
    }

    // =====================================================================
    // Armado (mismo esquema que el modulo de ReporteVentas)
    // =====================================================================

    private void redisenarPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout(18, 0));

        JPanel izq = new JPanel();
        izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));
        izq.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 6));
        izq.setPreferredSize(new Dimension(340, 0));

        // ---- 1 · PERIODO ----
        izq.add(encabezado("1 · PERIODO"));
        izq.add(controlRango());
        izq.add(filaAtajos());
        izq.add(Box.createVerticalStrut(16));

        // ---- 2 · FILTROS ----
        izq.add(encabezado("2 · FILTROS  ·  opcional"));
        izq.add(filaCampo("Usuario", comboUsuario));
        izq.add(filaCampo("Estado", comboEstado));
        izq.add(Box.createVerticalStrut(16));

        // ---- 3 · COMO MOSTRAR ----
        izq.add(encabezado("3 · CÓMO MOSTRAR"));
        izq.add(filaCheck("Agrupar por usuario", checkAgrupar));
        izq.add(Box.createVerticalStrut(18));

        // ---- Accion ----
        botonBuscar.setText("Buscar");
        botonBuscar.setFont(new Font("SansSerif", Font.BOLD, 14));
        botonBuscar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonBuscar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        botonBuscar.addActionListener(e -> buscar());
        izq.add(botonBuscar);
        izq.add(Box.createVerticalStrut(14));

        JSeparator sep = new JSeparator();
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        izq.add(sep);
        izq.add(Box.createVerticalStrut(14));

        // ---- Resultado ----
        izq.add(encabezado("RESULTADO"));
        izq.add(tarjetaResumen());
        izq.add(Box.createVerticalStrut(8));
        izq.add(tarjetaTotales());
        izq.add(Box.createVerticalStrut(18));

        botonImprimir.setText("Imprimir comprobante");
        botonImprimir.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonImprimir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botonImprimir.addActionListener(e -> imprimirSeleccionado());
        botonImprimir.setEnabled(false);
        izq.add(botonImprimir);
        izq.add(Box.createVerticalStrut(8));

        botonLimpiar.setText("Limpiar filtros");
        botonLimpiar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonLimpiar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botonLimpiar.addActionListener(e -> limpiarFiltros());
        izq.add(botonLimpiar);
        izq.add(Box.createVerticalGlue());

        // ---- Tabla ----
        tabla.setFont(new Font("Arial", 0, 14));
        tabla.setRowHeight(26);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(150);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(180);
        JScrollPane scroll = new JScrollPane(tabla);

        panel.add(izq, BorderLayout.WEST);
        panel.add(scroll, BorderLayout.CENTER);
        setContentPane(panel);
    }

    /** Titulo de seccion, como en ReporteVentas. */
    private JLabel encabezado(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(new Color(90, 90, 90));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    /** Control de rango de fechas: desde, flecha, hasta. */
    private JPanel controlRango() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 190)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        p.add(campoDesde);
        p.add(Box.createHorizontalStrut(8));
        JLabel flecha = new JLabel("→");
        flecha.setFont(new Font("SansSerif", Font.BOLD, 14));
        p.add(flecha);
        p.add(Box.createHorizontalStrut(8));
        p.add(campoHasta);
        return p;
    }

    /** Los atajos del periodo: hoy, semana, mes y todo. */
    private JPanel filaAtajos() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        p.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        p.add(botonAtajo("Hoy", e -> atajoHoy()));
        p.add(Box.createHorizontalStrut(6));
        p.add(botonAtajo("Semana", e -> atajoSemana()));
        p.add(Box.createHorizontalStrut(6));
        p.add(botonAtajo("Mes", e -> atajoMes()));
        p.add(Box.createHorizontalStrut(6));
        p.add(botonAtajo("Todo", e -> atajoTodo()));
        return p;
    }

    private JButton botonAtajo(String texto, java.awt.event.ActionListener accion) {
        JButton b = new JButton(texto);
        b.setFont(new Font("SansSerif", Font.PLAIN, 12));
        b.setMargin(new java.awt.Insets(2, 8, 2, 8));
        b.addActionListener(accion);
        return b;
    }

    /** Una fila de filtro: etiqueta a la izquierda, campo a la derecha. */
    private JPanel filaCampo(String etiqueta, Component campo) {
        JPanel p = new JPanel();
        p.setLayout(new BorderLayout(10, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        JLabel l = new JLabel(etiqueta);
        l.setPreferredSize(new Dimension(78, 24));
        p.add(l, BorderLayout.WEST);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    /** Una fila con casilla. */
    private JPanel filaCheck(String etiqueta, JCheckBox check) {
        JPanel p = new JPanel();
        p.setLayout(new BorderLayout(8, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        check.setText(etiqueta);
        p.add(check, BorderLayout.CENTER);
        return p;
    }

    /** Tarjeta con el conteo de arqueos. */
    private JPanel tarjetaResumen() {
        JPanel p = new JPanel();
        p.setLayout(new GridLayout(3, 2, 10, 2));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 190)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        String[] nombres = {"Arqueos", "Cuadraron", "No cuadran"};
        for (int i = 0; i < 3; i++) {
            etiquetaResumen[i] = new JLabel(nombres[i]);
            etiquetaResumen[i].setFont(new Font("Tahoma", Font.BOLD, 18));
            etiquetaResumen[i].setForeground(new Color(102, 204, 0));
            valorResumen[i] = new JLabel("0");
            valorResumen[i].setFont(new Font("SansSerif", Font.BOLD, 16));
            valorResumen[i].setHorizontalAlignment(SwingConstants.RIGHT);
            p.add(etiquetaResumen[i]);
            p.add(valorResumen[i]);
        }
        return p;
    }

    /** Tarjeta con los totales de dinero. */
    private JPanel tarjetaTotales() {
        JPanel p = new JPanel();
        p.setLayout(new GridLayout(6, 2, 10, 2));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 190)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 154));

        String[] nombres = {"Vendido", "Fondo", "Efectivo", "Tarjeta", "Retiros", "Diferencia"};
        for (int i = 0; i < nombres.length; i++) {
            etiquetaTotales[i] = new JLabel(nombres[i]);
            etiquetaTotales[i].setFont(new Font("Tahoma", Font.BOLD, 18));
            etiquetaTotales[i].setForeground(new Color(102, 204, 0));
            valorTotales[i] = new JLabel("$0.00");
            valorTotales[i].setFont(new Font("SansSerif", Font.BOLD, 16));
            valorTotales[i].setHorizontalAlignment(SwingConstants.RIGHT);
            p.add(etiquetaTotales[i]);
            p.add(valorTotales[i]);
        }
        return p;
    }

    // =====================================================================
    // Filtros
    // =====================================================================

    /** Carga la lista de usuarios en el combo (la primera opcion es "Todos"). */
    private void cargarUsuarios() {
        comboUsuario.removeAllItems();
        comboUsuario.addItem("Todos");
        try {
            for (String[] u : ArqueoRegistro.listaUsuarios()) {
                comboUsuario.addItem(u[0] + " - " + u[1]);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudieron cargar los usuarios:\n" + e.getMessage(),
                    "Reportes de arqueos", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Id del usuario elegido en el combo; vacio = todos. */
    private String usuarioElegido() {
        int i = comboUsuario.getSelectedIndex();
        if (i <= 0) {
            return "";
        }
        String texto = comboUsuario.getSelectedItem().toString();
        int guion = texto.indexOf(" - ");
        return guion > 0 ? texto.substring(0, guion) : "";
    }

    private void atajoHoy() {
        LocalDate hoy = LocalDate.now();
        ponerFechas(hoy, hoy);
    }

    private void atajoSemana() {
        LocalDate hoy = LocalDate.now();
        ponerFechas(hoy.minusDays(6), hoy);
    }

    private void atajoMes() {
        LocalDate hoy = LocalDate.now();
        ponerFechas(hoy.withDayOfMonth(1), hoy);
    }

    /** Sin limite de fechas: se limpian los dos campos. */
    private void atajoTodo() {
        campoDesde.setDate(null);
        campoHasta.setDate(null);
    }

    private void ponerFechas(LocalDate desde, LocalDate hasta) {
        campoDesde.setDate(aFecha(desde));
        campoHasta.setDate(aFecha(hasta));
    }

    /** LocalDate a java.util.Date para el JDateChooser. */
    private static java.util.Date aFecha(LocalDate d) {
        return d == null ? null : java.util.Date.from(
                d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /** La fecha de un JDateChooser, o null si esta vacio. */
    private static LocalDate fechaDe(com.toedter.calendar.JDateChooser chooser) {
        java.util.Date d = chooser.getDate();
        if (d == null) {
            return null;
        }
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Vuelve a los filtros de arranque: mes en curso y todos los usuarios. */
    private void limpiarFiltros() {
        comboUsuario.setSelectedIndex(0);
        comboEstado.setSelectedIndex(0);
        checkAgrupar.setSelected(false);
        atajoMes();
        buscar();
    }

    // =====================================================================
    // Consulta
    // =====================================================================

    /** Aplica los filtros y llena la tabla con el resumen. */
    private void buscar() {
        LocalDate desde = fechaDe(campoDesde);
        LocalDate hasta = fechaDe(campoHasta);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            JOptionPane.showMessageDialog(this,
                    "La fecha inicial es posterior a la final",
                    "Reportes de arqueos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String estado = comboEstado.getSelectedItem() == null
                ? "Todos" : comboEstado.getSelectedItem().toString();

        modelo.setRowCount(0);
        filas.clear();
        try {
            List<ArqueoRegistro.Registro> todos =
                    ArqueoRegistro.listarTodos(usuarioElegido(), desde, hasta);
            for (ArqueoRegistro.Registro r : todos) {
                if (!coincideEstado(r, estado)) {
                    continue;
                }
                filas.add(r);
            }
            if (checkAgrupar.isSelected()) {
                filas.sort(Comparator.comparing((ArqueoRegistro.Registro r) -> r.nombreUsuario)
                        .thenComparing(r -> r.dia, Comparator.reverseOrder())
                        .thenComparing(r -> r.fecha, Comparator.reverseOrder()));
            }
            for (ArqueoRegistro.Registro r : filas) {
                modelo.addRow(new Object[]{
                    r.fecha == null ? "" : r.fecha.format(FORMATO_FECHA),
                    r.nombreUsuario,
                    corte.formatoMoneda((float) r.fondoInicial),
                    corte.formatoMoneda((float) r.billetes),
                    corte.formatoMoneda((float) r.monedas),
                    corte.formatoMoneda((float) r.tarjeta),
                    corte.formatoMoneda((float) r.retiro),
                    corte.formatoMoneda((float) r.ventasTurno),
                    corte.formatoMoneda((float) r.diferencia),
                    r.estado()});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al leer los arqueos:\n" + e.getMessage(),
                    "Reportes de arqueos", JOptionPane.ERROR_MESSAGE);
            return;
        }
        calcularResumen();
        botonImprimir.setEnabled(!filas.isEmpty());
    }

    /** El filtro de estado: todos, cuadra, falta o sobran. */
    private boolean coincideEstado(ArqueoRegistro.Registro r, String estado) {
        if ("Todos".equals(estado)) {
            return true;
        }
        return estado.equals(r.estado());
    }

    /** Suma los totales de los arqueos mostrados. */
    private void calcularResumen() {
        double ventas = 0, fondo = 0, efectivo = 0, tarjeta = 0, retiro = 0, diferencia = 0;
        int cuadran = 0, noCuadran = 0;
        for (ArqueoRegistro.Registro r : filas) {
            ventas += r.ventasTurno;
            fondo += r.fondoInicial;
            efectivo += r.efectivo;
            tarjeta += r.tarjeta;
            retiro += r.retiro;
            diferencia += r.diferencia;
            if (Math.abs(r.diferencia) < 0.005) {
                cuadran++;
            } else {
                noCuadran++;
            }
        }
        valorResumen[0].setText(String.valueOf(filas.size()));
        valorResumen[1].setText(String.valueOf(cuadran));
        valorResumen[2].setText(String.valueOf(noCuadran));
        etiquetaResumen[2].setForeground(noCuadran == 0
                ? new Color(102, 204, 0) : new Color(190, 0, 0));

        valorTotales[0].setText(corte.formatoMoneda((float) ventas));
        valorTotales[1].setText(corte.formatoMoneda((float) fondo));
        valorTotales[2].setText(corte.formatoMoneda((float) efectivo));
        valorTotales[3].setText(corte.formatoMoneda((float) tarjeta));
        valorTotales[4].setText(corte.formatoMoneda((float) retiro));
        valorTotales[5].setText(corte.formatoMoneda((float) diferencia));
        etiquetaTotales[5].setForeground(Math.abs(diferencia) < 0.005
                ? new Color(102, 204, 0) : new Color(190, 0, 0));
    }

    // =====================================================================
    // Impresion
    // =====================================================================

    /** Reimprime el comprobante del arqueo seleccionado. */
    private void imprimirSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || fila >= filas.size()) {
            JOptionPane.showMessageDialog(this,
                    "Selecciona un arqueo de la lista",
                    "Imprimir comprobante", JOptionPane.WARNING_MESSAGE);
            return;
        }
        ArqueoRegistro.Registro r = filas.get(fila);
        imprimirarqueo.imprimirRegistro(r, r.nombreUsuario, "*** REIMPRESION ***");
    }
}
