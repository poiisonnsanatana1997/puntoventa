/*
 * Corte del dia: ventas de un usuario en una fecha.
 *
 * El panel de control se rediseno con el mismo criterio que Inventario:
 * entradas -> accion -> resultado, con los filtros sin checkboxes (se aplican
 * si el campo tiene texto), la tabla ocupando el ancho disponible y el total
 * en formato de moneda.
 *
 * La redistribucion vive en redisenarPanel(), que se llama desde el constructor
 * para que una regeneracion del form de NetBeans no la borre.
 */
package Vistas;

import Conexion.conexion;
// En el paquete Vistas ya hay una CLASE llamada Inventario (el JInternalFrame),
// asi que las clases del paquete Inventario se importan una por una.
import Inventario.ArqueoRegistro;
import Inventario.imprimirarqueo;
import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author 4423449426
 */
public class corte extends javax.swing.JInternalFrame {

    DefaultTableModel modelo;

    /** Usuario logueado; se usa como valor inicial del filtro de usuario. */
    private javax.swing.JLabel oculto2;
    /** Etiqueta con el nombre del usuario; se refresca cuando Principal asigna el usuario. */
    private javax.swing.JLabel etiquetaUsuario = new javax.swing.JLabel();
    /** Agrupa las lineas por producto en vez de listarlas una por una. */
    private javax.swing.JCheckBox checkAgrupar = new javax.swing.JCheckBox("Agrupar por producto");
    private javax.swing.JButton botonReimprimir = new javax.swing.JButton("Reimprimir ticket");
    /** Abre el arqueo de caja del turno del usuario de la sesion. */
    private javax.swing.JButton botonArqueo = new javax.swing.JButton("Arqueo de caja");
    /** Fin del periodo del corte (como en Inventario). */

    // ---- Pestana de arqueos ----
    /** Tabla con el arqueo del usuario de la sesion (solo el suyo). */
    private final DefaultTableModel modeloArqueos = new DefaultTableModel(
            new Object[]{"Hora", "Vendiste", "Efectivo", "Tarjeta", "Retiro",
                         "Hay en caja", "Diferencia", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final javax.swing.JTable tablaArqueos = new javax.swing.JTable(modeloArqueos);
    /** Registra el arqueo del dia o abre el existente para corregirlo. */
    private final javax.swing.JButton botonArqueoDelDia = new javax.swing.JButton("Registrar arqueo");
    /** Reimprime el comprobante del arqueo seleccionado. */
    private final javax.swing.JButton botonImprimirArqueo = new javax.swing.JButton("Imprimir comprobante");
    /** Arqueos cargados del usuario para el dia del corte. */
    private final List<ArqueoRegistro.Registro> arqueos = new ArrayList<>();

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        corte = new javax.swing.JTable();
        Primero = new com.toedter.calendar.JDateChooser();
        jButton1 = new javax.swing.JButton();
        oculto2 = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        total = new javax.swing.JLabel();

        corte.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4", "Title 5", "Title 6"
            }
        ));
        jScrollPane1.setViewportView(corte);

        Primero.setDateFormatString("yyyy-MM-dd");

        jButton1.setText("Buscar");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jLabel1.setFont(new java.awt.Font("Tahoma", 1, 24)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(102, 204, 0));
        jLabel1.setText("Total:");

        total.setFont(new java.awt.Font("Tahoma", 1, 24)); // NOI18N
        total.setText("$0.00");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(oculto2)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jButton1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(botonReimprimir, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(Primero, javax.swing.GroupLayout.DEFAULT_SIZE, 124, Short.MAX_VALUE))
                            .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(total, javax.swing.GroupLayout.PREFERRED_SIZE, 163, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addComponent(oculto2)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(Primero, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(45, 45, 45)
                        .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(botonReimprimir, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(34, 34, 34)
                        .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 27, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(total))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE, Short.MAX_VALUE))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * Creates new form corte
     */
    public corte() {
        initComponents();
        modelo = new DefaultTableModel();
        modelo.addColumn("Fecha");
        modelo.addColumn("Usuario");
        modelo.addColumn("Producto");
        modelo.addColumn("Cantidad");
        modelo.addColumn("Importe");
        modelo.addColumn("Folio");
        this.corte.setModel(modelo);
        botonReimprimir.addActionListener(e -> abrirReimpresion());
        // El periodo arranca de hoy: si no, hay que escreverlo siempre a mano.
        Primero.setDate(new java.util.Date());
        Primero.setDateFormatString("yyyy-MM-dd");
        redisenarPanel();
    }

    /**
     * Reacomoda el panel de controles con el flujo entradas -> accion -> resultado.
     *
     * Reusa los mismos componentes y listeners de initComponents(); solo cambia
     * la presentacion. Va en el constructor para que una regeneracion del form
     * de NetBeans no lo borre.
     */
    private void redisenarPanel() {
        // El scroll pane estaba fijo en 465x318 por el GroupLayout, asi que el
        // marco maximized dejaba la mayor parte de la pantalla vacia.
        javax.swing.JPanel raiz = new javax.swing.JPanel(new BorderLayout(18, 0));

        javax.swing.JPanel izq = new javax.swing.JPanel();
        izq.setLayout(new javax.swing.BoxLayout(izq, javax.swing.BoxLayout.Y_AXIS));
        izq.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 18, 18, 6));
        izq.setPreferredSize(new java.awt.Dimension(340, 0));

        // ---- 1 · CORTE DEL DIA ----
        izq.add(encabezado("1 · CORTE DEL DÍA"));
        izq.add(controlFecha());
        izq.add(filaUsuario());
        izq.add(javax.swing.Box.createVerticalStrut(16));

        // ---- 2 · COMO MOSTRAR ----
        izq.add(encabezado("2 · CÓMO MOSTRAR"));
        checkAgrupar.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        izq.add(checkAgrupar);
        izq.add(javax.swing.Box.createVerticalStrut(18));

        // ---- Accion ----
        jButton1.setText("Buscar");
        jButton1.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
        jButton1.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        jButton1.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 42));
        izq.add(jButton1);
        izq.add(javax.swing.Box.createVerticalStrut(14));

        javax.swing.JSeparator sep = new javax.swing.JSeparator();
        sep.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 1));
        izq.add(sep);
        izq.add(javax.swing.Box.createVerticalStrut(14));

        // ---- Resultado ----
        izq.add(encabezado("RESULTADO"));
        izq.add(tarjetaTotales());
        izq.add(javax.swing.Box.createVerticalStrut(18));

        botonReimprimir.setText("Imprimir ticket");
        botonReimprimir.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        botonReimprimir.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 38));
        izq.add(botonReimprimir);
        izq.add(javax.swing.Box.createVerticalStrut(8));

        botonArqueo.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
        botonArqueo.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        botonArqueo.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        botonArqueo.addActionListener(e -> abrirArqueo());
        izq.add(botonArqueo);
        izq.add(javax.swing.Box.createVerticalGlue());

        raiz.add(izq, BorderLayout.WEST);
        raiz.add(pestanas(), BorderLayout.CENTER);

        // El content pane usaba GroupLayout; hay que cambiarlo explicitamente
        // o el panel nuevo no se dibuja (mismo caso que Inventario con jPanel1).
        getContentPane().removeAll();
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(raiz, BorderLayout.CENTER);
        getContentPane().revalidate();
        getContentPane().repaint();

        // Las columnas se reparten el ancho disponible.
        corte.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        corte.setRowHeight(26);
    }

    private javax.swing.JLabel encabezado(String texto) {
        javax.swing.JLabel l = new javax.swing.JLabel(texto);
        l.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
        l.setForeground(new java.awt.Color(90, 90, 90));
        l.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        l.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    private javax.swing.JPanel filaCampo(String etiqueta, java.awt.Component campo) {
        javax.swing.JPanel p = new javax.swing.JPanel();
        p.setLayout(new BorderLayout(10, 0));
        p.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 34));
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));
        javax.swing.JLabel l = new javax.swing.JLabel(etiqueta);
        l.setPreferredSize(new java.awt.Dimension(78, 24));
        p.add(l, BorderLayout.WEST);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    /** Tarjeta con Total y Utilidad. */
    private javax.swing.JPanel tarjetaTotales() {
        javax.swing.JPanel p = new javax.swing.JPanel();
        p.setLayout(new java.awt.GridLayout(2, 2, 10, 6));
        p.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(new java.awt.Color(190, 190, 190)),
                javax.swing.BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        p.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 76));

        jLabel1.setText("Total");
        javax.swing.JLabel etiquetaUtilidad = new javax.swing.JLabel("Utilidad");
        java.awt.Font valor = new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16);
        java.awt.Font etiqueta = new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12);
        total.setFont(valor);
        total.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        utilidad.setFont(valor);
        utilidad.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        jLabel1.setFont(etiqueta);
        etiquetaUtilidad.setFont(etiqueta);

        p.add(jLabel1);
        p.add(total);
        p.add(etiquetaUtilidad);
        p.add(utilidad);
        return p;
    }

    /**
     * Control de periodo, identico al de Inventario: [desde] -> [hasta] dentro de
     * un panel con borde. El corte cubre lo que se elija.
     */
    /**
     * Control de un solo dia, con el mismo tratamiento que el de Inventario:
     * el selector de fecha dentro de un panel con borde.
     */
    private javax.swing.JPanel controlFecha() {
        javax.swing.JPanel p = new javax.swing.JPanel();
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.X_AXIS));
        p.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(new java.awt.Color(190, 190, 190)),
                javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        p.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        p.add(Primero);
        return p;
    }

    /**
     * El usuario no se puede cambiar desde la pantalla: es el que inicio sesion.
     * Se muestra su nombre como texto para que se sepa de quien es el corte.
     */
    private javax.swing.JPanel filaUsuario() {
        javax.swing.JPanel p = new javax.swing.JPanel();
        p.setLayout(new BorderLayout(10, 0));
        p.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 34));
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 6, 0));

        javax.swing.JLabel l = new javax.swing.JLabel("Usuario");
        l.setPreferredSize(new java.awt.Dimension(78, 24));
        p.add(l, BorderLayout.WEST);

        etiquetaUsuario.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 13));
        etiquetaUsuario.setText(nombreUsuario());
        p.add(etiquetaUsuario, BorderLayout.CENTER);
        return p;
    }

    /** Nombre del usuario que inicio sesion (si no se encuentra, su id). */
    private String nombreUsuario() {
        String id = oculto2.getText();
        if (id == null || id.trim().isEmpty()) {
            return "";
        }
        try (Connection con = new conexion().conexion()) {
            if (con == null) {
                return id;
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT Nombre FROM usuario WHERE id_usuario = ?")) {
                ps.setString(1, id.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String n = rs.getString("Nombre");
                        if (n != null && !n.isEmpty()) {
                            return n;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return id;
    }

    /** Componente de edicion del JDateChooser (el campo de texto real). */
    private java.awt.Component dateEditor(com.toedter.calendar.JDateChooser chooser) {
        return chooser.getDateEditor().getUiComponent();
    }

    /** Formatea un importe como $1,234.50. */
    public static String formatoMoneda(float valor) {
        java.text.DecimalFormat df = new java.text.DecimalFormat("$#,##0.00");
        df.setRoundingMode(java.math.RoundingMode.HALF_UP);
        return df.format(valor);
    }

    /**
     * El resultado del corte se parte en dos pestanas: las ventas del dia y
     * los arqueos del usuario de la sesion.
     */
    private javax.swing.JTabbedPane pestanas() {
        javax.swing.JTabbedPane tabs = new javax.swing.JTabbedPane();
        tabs.addTab("Ventas del día", jScrollPane1);
        tabs.addTab("Arqueos", panelArqueos());
        return tabs;
    }

    /** Panel de la pestana de arqueos: aviso, tabla y botones. */
    private javax.swing.JPanel panelArqueos() {
        javax.swing.JPanel p = new javax.swing.JPanel(new BorderLayout(10, 10));
        p.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));

        javax.swing.JLabel aviso = new javax.swing.JLabel(
                "Aquí solo se muestra tu arqueo (un arqueo por día). "
                + "Si ya existe, el botón lo abre para corregirlo.");
        aviso.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 13));
        aviso.setForeground(new java.awt.Color(90, 90, 90));
        p.add(aviso, BorderLayout.NORTH);

        tablaArqueos.setRowHeight(26);
        tablaArqueos.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(tablaArqueos);
        p.add(scroll, BorderLayout.CENTER);

        javax.swing.JPanel botones = new javax.swing.JPanel(
                new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        botonArqueoDelDia.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
        botonArqueoDelDia.addActionListener(e -> abrirArqueo());
        botonImprimirArqueo.addActionListener(e -> imprimirArqueoSeleccionado());
        botonImprimirArqueo.setEnabled(false);
        botones.add(botonArqueoDelDia);
        botones.add(botonImprimirArqueo);
        p.add(botones, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Carga el arqueo del usuario de la sesion para el dia del corte.
     *
     * Cada cajero solo ve el suyo: la consulta siempre filtra por el usuario
     * de la sesion.
     */
    private void cargarArqueos() {
        modeloArqueos.setRowCount(0);
        arqueos.clear();
        botonImprimirArqueo.setEnabled(false);
        String usuario = oculto2.getText().trim();
        LocalDate dia = diaSeleccionado();
        if (usuario.isEmpty() || dia == null) {
            botonArqueoDelDia.setText("Registrar arqueo");
            return;
        }
        try {
            for (ArqueoRegistro.Registro r : ArqueoRegistro.listar(usuario, dia)) {
                arqueos.add(r);
                modeloArqueos.addRow(new Object[]{
                    r.fecha == null ? "" : r.fecha.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                    formatoMoneda((float) r.ventasTurno),
                    formatoMoneda((float) r.efectivo),
                    formatoMoneda((float) r.tarjeta),
                    formatoMoneda((float) r.retiro),
                    formatoMoneda((float) r.totalContado),
                    formatoMoneda((float) r.diferencia),
                    textoEstado(r.diferencia)});
            }
            botonArqueoDelDia.setText(arqueos.isEmpty() ? "Registrar arqueo" : "Editar arqueo");
            botonImprimirArqueo.setEnabled(!arqueos.isEmpty());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Error al leer los arqueos:\n" + e.getMessage(),
                    "Corte", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Estado del cuadre: Cuadra / Falta $x / Sobran $x. */
    private String textoEstado(double diferencia) {
        if (Math.abs(diferencia) < 0.005) {
            return "Cuadra";
        }
        return diferencia < 0
                ? "Falta " + formatoMoneda((float) -diferencia)
                : "Sobran " + formatoMoneda((float) diferencia);
    }

    /** Dia seleccionado en el control de fecha (yyyy-MM-dd). */
    private LocalDate diaSeleccionado() {
        String texto = ((javax.swing.JTextField) dateEditor(Primero)).getText();
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            return null;
        }
    }

    /** Abre el dialogo de arqueo: nuevo, o el existente para corregirlo. */
    private void abrirArqueo() {
        java.awt.Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        String usuario = oculto2.getText().trim();
        LocalDate dia = diaSeleccionado();
        if (dia == null) {
            dia = LocalDate.now();
        }
        ArqueoCaja dialogo = new ArqueoCaja(owner, usuario, dia);
        dialogo.setVisible(true);
        cargarArqueos();
    }

    /** Reimprime el comprobante del arqueo seleccionado. */
    private void imprimirArqueoSeleccionado() {
        int fila = tablaArqueos.getSelectedRow();
        if (fila < 0 || fila >= arqueos.size()) {
            JOptionPane.showMessageDialog(this, "Selecciona un arqueo de la lista",
                    "Imprimir comprobante", JOptionPane.WARNING_MESSAGE);
            return;
        }
        imprimirarqueo.imprimirRegistro(arqueos.get(fila), nombreUsuario(), "*** REIMPRESION ***");
    }

    private void abrirReimpresion() {
        java.awt.Window owner = javax.swing.SwingUtilities.getWindowAncestor(this);
        new Ventas.DialogoReimpresion(owner).setVisible(true);
    }

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        cancelar();
        // El periodo se toma de los dos selectores, igual que en Inventario.
        String Fecha = ((javax.swing.JTextField) dateEditor(Primero)).getText();
        // El usuario no se puede cambiar desde la pantalla: es el que inicio sesion.
        String usuario = oculto2.getText().trim();

        if (Fecha.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese la fecha");
            return;
        }

        // El filtro de usuario es opcional: vacio = todos los usuarios.
        StringBuilder sql = new StringBuilder(
                "SELECT v.fecha, v.id_usuario, v.cantidad, v.total, v.folio, "
                + "COALESCE(p.nombre, pr.nombre, v.codigo) AS nombre_producto, "
                + "COALESCE(p.costo_t, pr.costo_t, 0) AS costo_unitario "
                + "FROM ventas v "
                + "LEFT JOIN productos p ON v.codigo = p.id_producto "
                + "LEFT JOIN promos pr ON v.codigo = pr.id_producto "
                + "WHERE DATE(v.fecha) = ?");
        List<String> params = new ArrayList<>();
        params.add(Fecha);

        if (!usuario.isEmpty()) {
            sql.append(" AND v.id_usuario = ?");
            params.add(usuario);
        }
        sql.append(" ORDER BY v.fecha DESC, v.folio DESC");

        List<Object[]> filas = new ArrayList<>();
        conexion con = new conexion();
        try (Connection acceso = con.conexion();
             PreparedStatement ps = acceso.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    String folio = rs.getString("folio");
                    filas.add(new Object[]{
                        rs.getString("fecha"),
                        rs.getString("id_usuario"),
                        rs.getString("nombre_producto"),
                        rs.getString("cantidad"),
                        rs.getString("total"),
                        folio,
                        Double.parseDouble(rs.getString("costo_unitario")),
                        folio
                    });
                }
                if (!found) {
                    JOptionPane.showMessageDialog(this,
                            "No hay ventas en la fecha " + Fecha
                            + (usuario.isEmpty() ? "" : " del usuario " + usuario));
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "error en la base de datos: " + e.getMessage());
            return;
        }

        if (checkAgrupar.isSelected()) {
            filas = agruparPorProducto(filas);
        }

        for (Object[] f : filas) {
            String[] info = new String[6];
            info[0] = (String) f[0];
            info[1] = (String) f[1];
            info[2] = (String) f[2];
            info[3] = (String) f[3];
            info[4] = formatoMoneda((float) Double.parseDouble((String) f[4]));
            info[5] = (String) f[7];   // lista de folios si la fila esta agrupada
            modelo.addRow(info);
        }

        this.total.setText(formatoMoneda(SumarTabla()));
        this.utilidad.setText(formatoMoneda(SumarUtilidad(filas)));
        cargarArqueos();
    }//GEN-LAST:event_jButton1ActionPerformed

    /**
     * Consolida las lineas por producto: suma cantidades e importes y deja la
     * lista de folios. La utilidad se calcula con el costo unitario de la
     * primera linea del grupo (los folios de un mismo producto comparten costo).
     */
    private List<Object[]> agruparPorProducto(List<Object[]> filas) {
        List<Object[]> salida = new ArrayList<>();
        java.util.Map<String, Object[]> grupos = new java.util.LinkedHashMap<>();
        for (Object[] f : filas) {
            String clave = f[1] + "|" + f[2];
            Object[] g = grupos.get(clave);
            if (g == null) {
                grupos.put(clave, new Object[]{f[0], f[1], f[2],
                        f[3], f[4], f[5], f[6], f[5]});
            } else {
                double cant = Double.parseDouble((String) g[3]) + Double.parseDouble((String) f[3]);
                double imp = Double.parseDouble((String) g[4]) + Double.parseDouble((String) f[4]);
                g[3] = String.valueOf(cant);
                g[4] = String.valueOf(imp);
                g[7] = g[7] + ", " + f[5];
            }
        }
        salida.addAll(grupos.values());
        return salida;
    }

    public float SumarTabla() {
        float suma = 0;
        for (int i = 0; i < corte.getRowCount(); i++) {
            Object val = corte.getValueAt(i, 4);
            if (val != null) {
                try {
                    suma += Float.parseFloat(val.toString().replace("$", "").replace(",", ""));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return suma;
    }

    /** Utilidad = importe - (cantidad x costo unitario). */
    private float SumarUtilidad(List<Object[]> filas) {
        float utilidad = 0;
        for (Object[] f : filas) {
            try {
                double cant = Double.parseDouble((String) f[3]);
                double imp = Double.parseDouble((String) f[4]);
                double costo = (Double) f[6];
                utilidad += (float) (imp - cant * costo);
            } catch (Exception ignored) {
            }
        }
        return utilidad;
    }

    public void cancelar() {
        modelo.setRowCount(0);
        this.total.setText(formatoMoneda(0f));
        this.utilidad.setText(formatoMoneda(0f));
    }

    /** El usuario logueado; Principal lo escribe al abrir el corte. */
    public void setUsuario(String usuario) {
        this.oculto2.setText(usuario);
        // Principal asigna el usuario despues de crear el corte, asi que el
        // nombre se resuelve aqui y no en el constructor.
        etiquetaUsuario.setText(nombreUsuario());
        cargarArqueos();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private com.toedter.calendar.JDateChooser Primero;
    private javax.swing.JTable corte;
    private javax.swing.JButton jButton1;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel total;
    private javax.swing.JLabel utilidad = new javax.swing.JLabel("$0.00");
    // End of variables declaration - do not modify//GEN-END:variables
}
