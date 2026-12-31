package Vistas;

import Inventario.ArqueoRegistro;
import Inventario.imprimirarqueo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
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
 * Al pie se puede reimprimir el comprobante del arqueo que este seleccionado.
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

    // ---- Resumen ----
    private final JLabel etiquetaResumen = new JLabel(" ");
    private final JLabel etiquetaTotales = new JLabel(" ");

    private final JButton botonImprimir = new JButton("Imprimir comprobante");

    public ReportesArqueos() {
        setTitle("Reportes de arqueos");
        construir();
        cargarUsuarios();
        atajoMes();
        buscar();
    }

    // =====================================================================
    // Armado
    // =====================================================================

    private void construir() {
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(panelFiltros(), BorderLayout.NORTH);
        add(panelTabla(), BorderLayout.CENTER);
        add(panelResumen(), BorderLayout.SOUTH);
    }

    /** Panel de arriba: rango de dias, usuario, estado y botones. */
    private JPanel panelFiltros() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder("Filtros"));

        campoDesde.setDateFormatString("yyyy-MM-dd");
        campoHasta.setDateFormatString("yyyy-MM-dd");
        campoDesde.setPreferredSize(new Dimension(130, 26));
        campoHasta.setPreferredSize(new Dimension(130, 26));

        comboEstado.addItem("Todos");
        comboEstado.addItem("Cuadra");
        comboEstado.addItem("Falta");
        comboEstado.addItem("Sobran");

        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        fila1.add(new JLabel("Desde"));
        fila1.add(campoDesde);
        fila1.add(new JLabel("Hasta"));
        fila1.add(campoHasta);
        fila1.add(Box.createHorizontalStrut(20));
        fila1.add(boton("Hoy", e -> atajoHoy()));
        fila1.add(boton("Semana", e -> atajoSemana()));
        fila1.add(boton("Mes", e -> atajoMes()));
        fila1.add(boton("Todo", e -> atajoTodo()));

        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        fila2.add(new JLabel("Usuario"));
        fila2.add(comboUsuario);
        fila2.add(Box.createHorizontalStrut(20));
        fila2.add(new JLabel("Estado"));
        fila2.add(comboEstado);
        fila2.add(Box.createHorizontalStrut(20));
        fila2.add(boton("Buscar", e -> buscar()));
        fila2.add(boton("Limpiar filtros", e -> limpiarFiltros()));

        p.add(fila1);
        p.add(fila2);
        return p;
    }

    /** Tabla del centro. */
    private javax.swing.JComponent panelTabla() {
        tabla.setRowHeight(26);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(150);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(180);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createTitledBorder("Arqueos"));
        return scroll;
    }

    /** Panel de abajo: resumen de los totales y el boton de imprimir. */
    private JPanel panelResumen() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(BorderFactory.createTitledBorder("Resumen"));

        etiquetaResumen.setFont(new Font("SansSerif", Font.BOLD, 14));
        etiquetaTotales.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(etiquetaResumen);
        textos.add(Box.createVerticalStrut(4));
        textos.add(etiquetaTotales);
        p.add(textos, BorderLayout.CENTER);

        botonImprimir.addActionListener(e -> imprimirSeleccionado());
        botonImprimir.setEnabled(false);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.add(botonImprimir);
        p.add(botones, BorderLayout.EAST);
        return p;
    }

    /** Un boton con su accion. */
    private JButton boton(String texto, java.awt.event.ActionListener accion) {
        JButton b = new JButton(texto);
        b.addActionListener(accion);
        return b;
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
        double difCuadran = 0, difNoCuadran = 0;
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
                difNoCuadran += r.diferencia;
            }
        }
        etiquetaResumen.setText("Arqueos: " + filas.size()
                + "   ·   Cuadraron: " + cuadran
                + "   ·   No cuadraron: " + noCuadran);
        etiquetaTotales.setText("Vendido: " + corte.formatoMoneda((float) ventas)
                + "   ·   Fondo: " + corte.formatoMoneda((float) fondo)
                + "   ·   Efectivo: " + corte.formatoMoneda((float) efectivo)
                + "   ·   Tarjeta: " + corte.formatoMoneda((float) tarjeta)
                + "   ·   Retiros: " + corte.formatoMoneda((float) retiro)
                + "   ·   Diferencia: " + corte.formatoMoneda((float) diferencia));
        etiquetaResumen.setForeground(noCuadran == 0
                ? new Color(0, 130, 0) : new Color(190, 0, 0));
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
