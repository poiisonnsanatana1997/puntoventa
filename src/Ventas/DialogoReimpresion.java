package Ventas;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Dialogo para reimprimir el ticket de una venta a partir de su folio.
 *
 * La busqueda es por folio parcial: se listan los folios que coinciden y el
 * usuario elige uno. Al seleccionar se muestra una vista previa de la venta
 * antes de imprimir.
 *
 * El ticket sale con Ventas.ticket, identico al de una venta, mas la leyenda
 * de reimpresion.
 */
public class DialogoReimpresion extends JDialog {

    /** Leyenda que se imprime bajo el folio en el ticket reimpreso. */
    public static final String LEYENDA = "*** REIMPRESION ***";

    private final JTextField campoFolio = new JTextField(24);
    private final JButton botonBuscar = new JButton("Buscar");
    private final JButton botonImprimir = new JButton("Imprimir");
    private final JButton botonCancelar = new JButton("Cerrar");

    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Folio", "Fecha", "Lineas", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel vistaPrevia = new JLabel(" ");

    private List<ReimpresionTicket.Candidato> candidatos;

    public DialogoReimpresion(java.awt.Window owner) {
        super(owner, "Reimprimir ticket", ModalityType.APPLICATION_MODAL);
        construir();
        cargar("");
    }

    private void construir() {
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // ---- Buscador ----
        JPanel arriba = new JPanel(new BorderLayout(8, 0));
        JLabel etiqueta = new JLabel("Folio");
        etiqueta.setPreferredSize(new Dimension(48, 24));
        arriba.add(etiqueta, BorderLayout.WEST);
        arriba.add(campoFolio, BorderLayout.CENTER);
        arriba.add(botonBuscar, BorderLayout.EAST);
        add(arriba, BorderLayout.NORTH);

        // ---- Lista de candidatos + vista previa ----
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        tabla.getTableHeader().setReorderingAllowed(false);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(560, 200));

        vistaPrevia.setVerticalAlignment(SwingConstants.TOP);
        vistaPrevia.setFont(new Font("Monospaced", Font.PLAIN, 12));
        vistaPrevia.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Vista previa"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        JScrollPane scrollPrevia = new JScrollPane(vistaPrevia);
        scrollPrevia.setPreferredSize(new Dimension(560, 170));

        JPanel centro = new JPanel();
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(scroll);
        centro.add(Box.createVerticalStrut(10));
        centro.add(scrollPrevia);
        add(centro, BorderLayout.CENTER);

        // ---- Botones ----
        JPanel abajo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        abajo.add(botonCancelar);
        abajo.add(botonImprimir);
        add(abajo, BorderLayout.SOUTH);

        botonImprimir.setEnabled(false);

        botonBuscar.addActionListener(e -> cargar(campoFolio.getText()));
        campoFolio.addActionListener(e -> cargar(campoFolio.getText()));
        botonCancelar.addActionListener(e -> dispose());
        botonImprimir.addActionListener(e -> imprimirSeleccionado());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarVistaPrevia();
            }
        });

        pack();
        setLocationRelativeTo(getOwner());
    }

    /** Busca los folios que coinciden y llena la tabla. */
    private void cargar(String texto) {
        modelo.setRowCount(0);
        vistaPrevia.setText(" ");
        botonImprimir.setEnabled(false);
        try {
            candidatos = ReimpresionTicket.buscar(texto);
            for (ReimpresionTicket.Candidato c : candidatos) {
                modelo.addRow(new Object[]{
                    c.folio, c.fecha, c.lineas, String.format("$%.2f", c.total)});
            }
            if (candidatos.isEmpty()) {
                vistaPrevia.setText("Sin resultados para: " + texto);
            } else {
                tabla.setRowSelectionInterval(0, 0);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error al buscar folios:\n" + ex.getMessage(),
                    "Reimpresion", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String folioSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || candidatos == null || fila >= candidatos.size()) {
            return null;
        }
        return candidatos.get(fila).folio;
    }

    private void actualizarVistaPrevia() {
        String folio = folioSeleccionado();
        if (folio == null) {
            vistaPrevia.setText(" ");
            botonImprimir.setEnabled(false);
            return;
        }
        try {
            ReimpresionTicket.Venta v = ReimpresionTicket.cargar(folio);
            if (v == null) {
                vistaPrevia.setText("No se pudo reconstruir la venta " + folio);
                botonImprimir.setEnabled(false);
                return;
            }
            StringBuilder sb = new StringBuilder("<html>");
            sb.append("Folio: <b>").append(v.folio).append("</b><br>");
            sb.append("Fecha: ").append(v.fechaHora).append("<br>");
            sb.append("Usuario: ").append(v.idUsuario).append("<br><br>");
            for (ReimpresionTicket.Linea l : v.lineas) {
                sb.append(String.format("%d x %s &mdash; $%.2f<br>",
                        l.cantidad, escapar(l.nombre), l.subtotal));
            }
            sb.append("<br>Total: <b>$").append(String.format("%.2f", v.total)).append("</b>");
            sb.append("<br><br><i>").append(LEYENDA).append("</i>");
            sb.append("</html>");
            vistaPrevia.setText(sb.toString());
            botonImprimir.setEnabled(true);
        } catch (SQLException ex) {
            vistaPrevia.setText("Error: " + ex.getMessage());
            botonImprimir.setEnabled(false);
        }
    }

    private void imprimirSeleccionado() {
        String folio = folioSeleccionado();
        if (folio == null) {
            return;
        }
        try {
            ReimpresionTicket.Venta v = ReimpresionTicket.cargar(folio);
            if (v == null) {
                JOptionPane.showMessageDialog(this, "No se encontro la venta " + folio,
                        "Reimpresion", JOptionPane.WARNING_MESSAGE);
                return;
            }
            ReimpresionTicket.reimprimir(v, LEYENDA);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error al cargar la venta:\n" + ex.getMessage(),
                    "Reimpresion", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String escapar(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
