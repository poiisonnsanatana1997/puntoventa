package Vistas;

import Conexion.conexion;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/**
 * Perfiles de usuario: alta, modificacion y baja.
 *
 * El diseno sigue la base de los reportes: panel de izquierda con secciones
 * numeradas y la tabla a la derecha.
 *
 *     1 · BUSCAR             filtrar por ID o por nombre
 *     2 · DATOS DEL USUARIO  id, nombre, contrasena y rol
 *     3 · ACCIONES           agregar, modificar y eliminar
 *     RESULTADO              cuantos usuarios hay de cada tipo
 *
 * La contrasena se escribe en un campo oculto (JPasswordField) y NO aparece en
 * la tabla: se cambia solo si se escribe una nueva. Para modificarla o borrar
 * un usuario hace falta la clave maestra de un administrador.
 */
public class Perfil extends javax.swing.JInternalFrame {

    // ---- Filtro y datos ----
    private final JTextField campoBuscar = new JTextField();
    private final JTextField campoUsuario = new JTextField();
    private final JTextField campoNombre = new JTextField();
    private final JPasswordField campoClave = new JPasswordField();
    private final JComboBox<String> comboRol = new JComboBox<>();

    // ---- Tabla ----
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID", "Nombre", "Rol"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    // ---- Resultado ----
    private final JLabel[] etiquetaResumen = new JLabel[3];
    private final JLabel[] valorResumen = new JLabel[3];

    private final JButton botonBuscar = new JButton();
    private final JButton botonAgregar = new JButton();
    private final JButton botonModificar = new JButton();
    private final JButton botonEliminar = new JButton();

    public Perfil() {
        setTitle("Perfiles de usuario");
        comboRol.addItem("cajero");
        comboRol.addItem("adm");
        redisenarPanel();
        cargarTabla("");
    }

    // =====================================================================
    // Armado (misma base que los reportes)
    // =====================================================================

    private void redisenarPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout(18, 0));

        JPanel izq = new JPanel();
        izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));
        izq.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 6));
        izq.setPreferredSize(new Dimension(340, 0));

        // ---- 1 · BUSCAR ----
        izq.add(encabezado("1 · BUSCAR  ·  opcional"));
        izq.add(filaCampo("ID o nombre", campoBuscar));
        izq.add(Box.createVerticalStrut(10));
        botonBuscar.setText("Buscar");
        botonBuscar.setFont(new Font("SansSerif", Font.BOLD, 14));
        botonBuscar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonBuscar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        botonBuscar.addActionListener(e -> buscar());
        izq.add(botonBuscar);
        izq.add(Box.createVerticalStrut(16));

        // ---- 2 · DATOS DEL USUARIO ----
        izq.add(encabezado("2 · DATOS DEL USUARIO"));
        izq.add(filaCampo("Usuario", campoUsuario));
        izq.add(filaCampo("Nombre", campoNombre));
        izq.add(filaCampo("Contraseña", campoClave));
        izq.add(filaCampo("Rol", comboRol));
        izq.add(Box.createVerticalStrut(16));

        // ---- 3 · ACCIONES ----
        izq.add(encabezado("3 · ACCIONES"));
        botonAgregar.setText("Agregar");
        botonAgregar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonAgregar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botonAgregar.addActionListener(e -> agregar());
        izq.add(botonAgregar);
        izq.add(Box.createVerticalStrut(8));

        botonModificar.setText("Modificar");
        botonModificar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonModificar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botonModificar.addActionListener(e -> modificar());
        izq.add(botonModificar);
        izq.add(Box.createVerticalStrut(8));

        botonEliminar.setText("Eliminar");
        botonEliminar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonEliminar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botonEliminar.addActionListener(e -> eliminar());
        izq.add(botonEliminar);
        izq.add(Box.createVerticalStrut(16));

        // ---- Resultado ----
        izq.add(encabezado("RESULTADO"));
        izq.add(tarjetaResumen());
        izq.add(Box.createVerticalGlue());

        // ---- Tabla ----
        tabla.setFont(new Font("Arial", 0, 14));
        tabla.setRowHeight(26);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarFormulario();
            }
        });
        JScrollPane scroll = new JScrollPane(tabla);

        panel.add(izq, BorderLayout.WEST);
        panel.add(scroll, BorderLayout.CENTER);
        setContentPane(panel);
    }

    /** Titulo de seccion, como en los reportes. */
    private JLabel encabezado(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(new Color(90, 90, 90));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    /** Una fila de captura: etiqueta a la izquierda, campo a la derecha. */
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

    /** Tarjeta con el conteo de usuarios. */
    private JPanel tarjetaResumen() {
        JPanel p = new JPanel();
        p.setLayout(new GridLayout(3, 2, 10, 2));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 190, 190)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        String[] nombres = {"Usuarios", "Admins", "Cajeros"};
        for (int i = 0; i < nombres.length; i++) {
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

    // =====================================================================
    // Tabla
    // =====================================================================

    /**
     * Llena la tabla con los usuarios. La contrasena NO se trae: es un dato
     * que no debe quedar a la vista.
     */
    private void cargarTabla(String filtro) {
        modelo.setRowCount(0);
        String busqueda = filtro == null ? "" : filtro.trim();
        String sql;
        if (busqueda.isEmpty()) {
            sql = "SELECT id_usuario, Nombre, rol FROM usuario ORDER BY id_usuario";
        } else {
            sql = "SELECT id_usuario, Nombre, rol FROM usuario "
                    + "WHERE CAST(id_usuario AS CHAR) LIKE ? OR Nombre LIKE ? ORDER BY id_usuario";
        }
        int admins = 0, cajeros = 0;
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if (!busqueda.isEmpty()) {
                    ps.setString(1, "%" + busqueda + "%");
                    ps.setString(2, "%" + busqueda + "%");
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String rol = rs.getString("rol");
                        if ("adm".equals(rol)) {
                            admins++;
                        } else {
                            cajeros++;
                        }
                        modelo.addRow(new Object[]{
                            rs.getString("id_usuario"),
                            rs.getString("Nombre"),
                            "adm".equals(rol) ? "Administrador" : "Cajero"});
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al leer los usuarios:\n" + e.getMessage(),
                    "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
            return;
        }
        valorResumen[0].setText(String.valueOf(modelo.getRowCount()));
        valorResumen[1].setText(String.valueOf(admins));
        valorResumen[2].setText(String.valueOf(cajeros));
    }

    /** Filtra la tabla; si queda un solo usuario, lo selecciona. */
    private void buscar() {
        cargarTabla(campoBuscar.getText());
        if (modelo.getRowCount() == 1) {
            tabla.setRowSelectionInterval(0, 0);
        } else {
            tabla.clearSelection();
        }
    }

    /** Pasa a los campos el usuario que este seleccionado en la tabla. */
    private void cargarFormulario() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        campoUsuario.setText(String.valueOf(modelo.getValueAt(fila, 0)));
        campoNombre.setText(String.valueOf(modelo.getValueAt(fila, 1)));
        String rol = String.valueOf(modelo.getValueAt(fila, 2));
        comboRol.setSelectedItem("Administrador".equals(rol) ? "adm" : "cajero");
        // La contrasena se deja vacia a proposito: si se escribe una, se
        // cambia; si no, se conserva la que ya tiene.
        campoClave.setText("");
    }

    /** Limpia los campos del formulario. */
    private void limpiarCampos() {
        campoUsuario.setText("");
        campoNombre.setText("");
        campoClave.setText("");
        comboRol.setSelectedIndex(0);
    }

    // =====================================================================
    // Alta, modificacion y baja
    // =====================================================================

    /** Da de alta un usuario nuevo. */
    private void agregar() {
        String id = campoUsuario.getText().trim();
        String nombre = campoNombre.getText().trim();
        String clave = new String(campoClave.getPassword());
        if (id.isEmpty() || nombre.isEmpty() || clave.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Usuario, nombre y contraseña son obligatorios",
                    "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int numero;
        try {
            numero = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                    "El usuario debe ser un número",
                    "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String rol = String.valueOf(comboRol.getSelectedItem());
        if (!pideClaveMaestra("Para agregar un usuario")) {
            return;
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_usuario FROM usuario WHERE id_usuario = ?")) {
                ps.setInt(1, numero);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        JOptionPane.showMessageDialog(this,
                                "El usuario " + numero + " ya existe",
                                "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO usuario(id_usuario,Nombre,contraseña,rol,sec) VALUES(?,?,?,?,?)")) {
                ps.setInt(1, numero);
                ps.setString(2, nombre);
                ps.setString(3, clave);
                ps.setString(4, rol);
                ps.setInt(5, 0);
                ps.executeUpdate();
            }
            JOptionPane.showMessageDialog(this, "Usuario agregado",
                    "Perfiles de usuario", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla(campoBuscar.getText());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error en la base de datos:\n" + e.getMessage(),
                    "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Modifica el usuario seleccionado. */
    private void modificar() {
        String id = campoUsuario.getText().trim();
        String nombre = campoNombre.getText().trim();
        if (id.isEmpty() || nombre.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Usuario y nombre son obligatorios",
                    "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String clave = new String(campoClave.getPassword());
        String rol = String.valueOf(comboRol.getSelectedItem());
        if (!pideClaveMaestra("Para modificar")) {
            return;
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            int numero;
            try {
                numero = Integer.parseInt(id);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this,
                        "El usuario debe ser un número",
                        "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Con la contrasena vacia se conserva la que ya tiene.
            String sql = clave.isEmpty()
                    ? "UPDATE usuario SET Nombre=?,rol=? WHERE id_usuario=?"
                    : "UPDATE usuario SET Nombre=?,contraseña=?,rol=? WHERE id_usuario=?";
            int cambios;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                int i = 1;
                ps.setString(i++, nombre);
                if (!clave.isEmpty()) {
                    ps.setString(i++, clave);
                }
                ps.setString(i++, rol);
                ps.setInt(i, numero);
                cambios = ps.executeUpdate();
            }
            if (cambios == 0) {
                JOptionPane.showMessageDialog(this,
                        "El usuario " + id + " no existe",
                        "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Usuario modificado",
                    "Perfiles de usuario", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla(campoBuscar.getText());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error en la base de datos:\n" + e.getMessage(),
                    "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Da de baja el usuario seleccionado. */
    private void eliminar() {
        String id = campoUsuario.getText().trim();
        if (id.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Selecciona un usuario de la lista",
                    "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Eliminar al usuario " + id + "?",
                "Perfiles de usuario", JOptionPane.YES_NO_OPTION);
        if (opcion != JOptionPane.YES_OPTION) {
            return;
        }
        if (!pideClaveMaestra("Para eliminar")) {
            return;
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return;
            }
            int borrados;
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM usuario WHERE id_usuario = ?")) {
                ps.setString(1, id);
                borrados = ps.executeUpdate();
            }
            if (borrados == 0) {
                JOptionPane.showMessageDialog(this,
                        "El usuario " + id + " no existe",
                        "Perfiles de usuario", JOptionPane.WARNING_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Usuario eliminado",
                    "Perfiles de usuario", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            campoBuscar.setText("");
            cargarTabla("");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error en la base de datos:\n" + e.getMessage(),
                    "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Pide la clave maestra de un administrador. Sin ella no se toca nada.
     *
     * @return true si la clave es correcta
     */
    private boolean pideClaveMaestra(String motivo) {
        String clave = JOptionPane.showInputDialog(this, motivo + "\nIngrese la clave maestra");
        if (clave == null || clave.trim().isEmpty()) {
            return false;
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return false;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id_usuario FROM usuario WHERE rol = 'adm' AND sec = ?")) {
                ps.setString(1, clave.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error en la base de datos:\n" + e.getMessage(),
                    "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
        }
        JOptionPane.showMessageDialog(this,
                "Clave maestra incorrecta",
                "Perfiles de usuario", JOptionPane.ERROR_MESSAGE);
        return false;
    }
}
