/*
 * CRUD de proveedores.
 *
 * Los proveedores antes solo existian como un entero suelto en
 * productos.id_proveedor (sin FK, sin nombre). Esta pantalla los maneja como
 * entidad: tabla proveedores con id automatico, nombre obligatorio y el resto
 * de campos opcionales.
 *
 * Borrado logico: no se borra la fila, se marca activo = 0. Asi el historial
 * de ventas no se rompe.
 *
 * El panel se arma en redisenarPanel() (llamado desde el constructor) con el
 * mismo criterio que ReporteVentas y Corte, para que una regeneracion del form
 * de NetBeans no lo borre.
 */
package Vistas;

import Conexion.conexion;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author 4423449426
 */
public class Proveedores extends javax.swing.JInternalFrame {

    DefaultTableModel modelo;

    /** Filtro de busqueda por nombre o contacto. */
    private javax.swing.JTextField campoBuscar = new javax.swing.JTextField();
    /** Solo los proveedores activos (los dados de baja se ocultan). */
    private javax.swing.JCheckBox checkActivos = new javax.swing.JCheckBox("Solo activos", true);
    private javax.swing.JTable tabla = new javax.swing.JTable();
    private javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(tabla);

    // ---- formulario ----
    private javax.swing.JTextField campoId = new javax.swing.JTextField();
    private javax.swing.JTextField campoNombre = new javax.swing.JTextField();
    private javax.swing.JTextField campoContacto = new javax.swing.JTextField();
    private javax.swing.JTextField campoTelefono = new javax.swing.JTextField();
    private javax.swing.JTextField campoEmail = new javax.swing.JTextField();
    private javax.swing.JTextField campoDireccion = new javax.swing.JTextField();

    private javax.swing.JButton botonBuscar = new javax.swing.JButton("Buscar");
    private javax.swing.JButton botonLimpiar = new javax.swing.JButton("Limpiar");
    private javax.swing.JButton botonGuardar = new javax.swing.JButton("Guardar");
    private javax.swing.JButton botonNuevo = new javax.swing.JButton("Nuevo");
    private javax.swing.JButton botonDarDeBaja = new javax.swing.JButton("Dar de baja");
    private javax.swing.JButton botonReactivar = new javax.swing.JButton("Reactivar");

    public Proveedores() {
        modelo = new DefaultTableModel();
        modelo.addColumn("Id");
        modelo.addColumn("Nombre");
        modelo.addColumn("Contacto");
        modelo.addColumn("Teléfono");
        modelo.addColumn("Email");
        modelo.addColumn("Dirección");
        modelo.addColumn("Activo");
        tabla.setModel(modelo);
        redisenarPanel();
        buscar();
    }

    /**
     * Arma el panel con el flujo entradas -> accion -> resultado, igual que
     * ReporteVentas y Corte.
     */
    private void redisenarPanel() {
        javax.swing.JPanel raiz = new javax.swing.JPanel(new BorderLayout(18, 0));

        javax.swing.JPanel izq = new javax.swing.JPanel();
        izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));
        izq.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 6));
        izq.setPreferredSize(new Dimension(360, 0));

        // ---- 1 · BUSCAR ----
        izq.add(encabezado("1 · BUSCAR"));
        campoBuscar.setToolTipText("Busca por nombre, contacto o id");
        izq.add(filaCampo("Buscar", campoBuscar));
        checkActivos.setAlignmentX(Component.LEFT_ALIGNMENT);
        izq.add(checkActivos);
        izq.add(Box.createVerticalStrut(6));
        botonBuscar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonBuscar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        izq.add(botonBuscar);
        izq.add(Box.createVerticalStrut(16));

        // ---- 2 · PROVEEDOR ----
        izq.add(encabezado("2 · PROVEEDOR"));
        izq.add(filaCampo("Id", campoId));
        izq.add(filaCampo("Nombre *", campoNombre));
        izq.add(filaCampo("Contacto", campoContacto));
        izq.add(filaCampo("Teléfono", campoTelefono));
        izq.add(filaCampo("Email", campoEmail));
        izq.add(filaCampo("Dirección", campoDireccion));
        izq.add(Box.createVerticalStrut(6));

        botonGuardar.setFont(new Font("SansSerif", Font.BOLD, 14));
        botonGuardar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonGuardar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        izq.add(botonGuardar);
        izq.add(Box.createVerticalStrut(8));

        javax.swing.JPanel acciones = new javax.swing.JPanel();
        acciones.setLayout(new BoxLayout(acciones, BoxLayout.X_AXIS));
        acciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        acciones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        botonNuevo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        botonDarDeBaja.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        botonReactivar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        acciones.add(botonNuevo);
        acciones.add(Box.createHorizontalStrut(6));
        acciones.add(botonDarDeBaja);
        acciones.add(Box.createHorizontalStrut(6));
        acciones.add(botonReactivar);
        izq.add(acciones);
        izq.add(Box.createVerticalGlue());

        raiz.add(izq, BorderLayout.WEST);
        raiz.add(scrollTabla(), BorderLayout.CENTER);

        getContentPane().removeAll();
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(raiz, BorderLayout.CENTER);
        getContentPane().revalidate();
        getContentPane().repaint();

        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tabla.setRowHeight(24);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // El nombre y el contacto son los que se leen; el resto se aprieta.
        int[] anchos = {70, 240, 180, 120, 180, 200, 70};
        for (int i = 0; i < anchos.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        botonBuscar.addActionListener(e -> buscar());
        botonLimpiar.addActionListener(e -> { campoBuscar.setText(""); buscar(); });
        botonGuardar.addActionListener(e -> guardar());
        botonNuevo.addActionListener(e -> limpiarFormulario());
        botonDarDeBaja.addActionListener(e -> cambiarActivo(false));
        botonReactivar.addActionListener(e -> cambiarActivo(true));
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarSeleccion();
            }
        });
    }

    private JScrollPane scrollTabla() {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        return scroll;
    }

    private javax.swing.JLabel encabezado(String texto) {
        javax.swing.JLabel l = new javax.swing.JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(new Color(90, 90, 90));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    private javax.swing.JPanel filaCampo(String etiqueta, javax.swing.JTextField campo) {
        javax.swing.JPanel p = new javax.swing.JPanel();
        p.setLayout(new BorderLayout(10, 0));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        javax.swing.JLabel l = new javax.swing.JLabel(etiqueta);
        l.setPreferredSize(new Dimension(96, 24));
        p.add(l, BorderLayout.WEST);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // Logica
    // =====================================================================

    /** Carga la lista filtrada por nombre/contacto. */
    private void buscar() {
        modelo.setRowCount(0);
        String texto = campoBuscar.getText().trim();
        StringBuilder sql = new StringBuilder(
                "SELECT id_proveedor, nombre, contacto, telefono, email, direccion, activo "
                + "FROM proveedores WHERE 1=1");
        List<String> params = new ArrayList<>();
        if (!texto.isEmpty()) {
            sql.append(" AND (nombre LIKE ? OR contacto LIKE ? OR CAST(id_proveedor AS CHAR) LIKE ?)");
            params.add("%" + texto + "%");
            params.add("%" + texto + "%");
            params.add("%" + texto + "%");
        }
        if (checkActivos.isSelected()) {
            sql.append(" AND activo = 1");
        }
        sql.append(" ORDER BY nombre");

        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setString(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        modelo.addRow(new Object[]{
                            rs.getInt("id_proveedor"),
                            rs.getString("nombre"),
                            rs.getString("contacto"),
                            rs.getString("telefono"),
                            rs.getString("email"),
                            rs.getString("direccion"),
                            rs.getInt("activo") == 1 ? "Si" : "No"
                        });
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al buscar proveedores:\n" + e.getMessage(),
                    "Proveedores", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Vuelca la fila seleccionada al formulario. */
    private void cargarSeleccion() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        campoId.setText(String.valueOf(modelo.getValueAt(fila, 0)));
        campoNombre.setText(valor(fila, 1));
        campoContacto.setText(valor(fila, 2));
        campoTelefono.setText(valor(fila, 3));
        campoEmail.setText(valor(fila, 4));
        campoDireccion.setText(valor(fila, 5));
    }

    private String valor(int fila, int columna) {
        Object v = modelo.getValueAt(fila, columna);
        return v == null ? "" : v.toString();
    }

    private void limpiarFormulario() {
        campoId.setText("");
        campoNombre.setText("");
        campoContacto.setText("");
        campoTelefono.setText("");
        campoEmail.setText("");
        campoDireccion.setText("");
        tabla.clearSelection();
        campoNombre.requestFocusInWindow();
    }

    /**
     * Guarda el proveedor: si viene id, actualiza; si no, da de alta con id
     * automatico.
     */
    private void guardar() {
        String nombre = campoNombre.getText().trim();
        if (nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this, "El nombre es obligatorio",
                    "Proveedores", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String idTexto = campoId.getText().trim();
        boolean esNuevo = idTexto.isEmpty();

        // Id automatico: el maximo + 1
        if (esNuevo) {
            try (Connection con = new conexion().conexion();
                 Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COALESCE(MAX(id_proveedor), 0) + 1 FROM proveedores")) {
                if (rs.next()) {
                    idTexto = String.valueOf(rs.getInt(1));
                    campoId.setText(idTexto);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this,
                        "Error al calcular el id:\n" + e.getMessage(),
                        "Proveedores", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        int id;
        try {
            id = Integer.parseInt(idTexto);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "El id debe ser un numero",
                    "Proveedores", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sql = esNuevo
                ? "INSERT INTO proveedores(id_proveedor,nombre,contacto,telefono,email,direccion,activo) "
                  + "VALUES(?,?,?,?,?,?,1)"
                : "UPDATE proveedores SET nombre=?,contacto=?,telefono=?,email=?,direccion=? "
                  + "WHERE id_proveedor=?";
        try (Connection con = new conexion().conexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (esNuevo) {
                ps.setInt(1, id);
                ps.setString(2, nombre);
                ps.setString(3, campoContacto.getText().trim());
                ps.setString(4, campoTelefono.getText().trim());
                ps.setString(5, campoEmail.getText().trim());
                ps.setString(6, campoDireccion.getText().trim());
            } else {
                ps.setString(1, nombre);
                ps.setString(2, campoContacto.getText().trim());
                ps.setString(3, campoTelefono.getText().trim());
                ps.setString(4, campoEmail.getText().trim());
                ps.setString(5, campoDireccion.getText().trim());
                ps.setInt(6, id);
            }
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this,
                    esNuevo ? "Proveedor agregado" : "Proveedor actualizado",
                    "Proveedores", JOptionPane.INFORMATION_MESSAGE);
            buscar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al guardar:\n" + e.getMessage(),
                    "Proveedores", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Da de baja o reactiva un proveedor (borrado logico). No se puede dar de
     * baja si tiene productos o promos apuntando a el.
     */
    private void cambiarActivo(boolean activo) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un proveedor",
                    "Proveedores", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (Integer) modelo.getValueAt(fila, 0);
        String nombre = valor(fila, 1);

        if (!activo) {
            int usos = contarProductos(id);
            if (usos > 0) {
                JOptionPane.showMessageDialog(this,
                        "El proveedor " + nombre + " tiene " + usos
                        + " producto(s) o promo(s) registrados.\n"
                        + "No se puede dar de baja.",
                        "Proveedores", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        try (Connection con = new conexion().conexion();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE proveedores SET activo = ? WHERE id_proveedor = ?")) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setInt(2, id);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this,
                    activo ? "Proveedor reactivado" : "Proveedor dado de baja",
                    "Proveedores", JOptionPane.INFORMATION_MESSAGE);
            buscar();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error:\n" + e.getMessage(),
                    "Proveedores", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Cuantos productos y promos apuntan a ese proveedor. */
    private int contarProductos(int id) {
        int total = 0;
        try (Connection con = new conexion().conexion();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT (SELECT COUNT(*) FROM productos WHERE id_proveedor = ?) "
                   + "    + (SELECT COUNT(*) FROM promos WHERE id_proveedor = ?)")) {
            ps.setInt(1, id);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    total = rs.getInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return total;
    }

    // =====================================================================
    // Utilidad para los demas modulos
    // =====================================================================

    /** Combo con los proveedores activos, para elegir en otros modulos. */
    public static JComboBox<String> comboProveedores() {
        JComboBox<String> combo = new JComboBox<>();
        combo.addItem("");
        try (Connection con = new conexion().conexion();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id_proveedor, nombre FROM proveedores WHERE activo = 1 ORDER BY nombre")) {
            while (rs.next()) {
                combo.addItem(rs.getInt(1) + " - " + rs.getString("nombre"));
            }
        } catch (Exception ignored) {
        }
        return combo;
    }

    /** Id del proveedor elegido en un combo, o 0 si no hay ninguno. */
    public static int idDeCombo(JComboBox<String> combo) {
        if (combo == null || combo.getSelectedIndex() <= 0) {
            return 0;
        }
        String texto = combo.getSelectedItem().toString();
        int guion = texto.indexOf(" - ");
        if (guion <= 0) {
            return 0;
        }
        try {
            return Integer.parseInt(texto.substring(0, guion));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Nombre del proveedor por id (para mostrar en los reportes). */
    public static String nombreDeId(int id) {
        try (Connection con = new conexion().conexion();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT nombre FROM proveedores WHERE id_proveedor = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (Exception ignored) {
        }
        return String.valueOf(id);
    }

}
