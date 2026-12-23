package Vistas;

import javax.swing.*;
import java.awt.*;

/**
 * Renderizador personalizado para las celdas de la lista de autocompletado.
 * Aplica el tema oscuro consistente con la interfaz de VENTAS.
 *
 * @author Sistema PuntoVenta
 */
public class ProductoCellRenderer extends DefaultListCellRenderer {

    // Colores del tema oscuro (consistente con TextPrincipal)
    private static final Color BG_COLOR = new Color(9, 31, 58);         // #091F3A - Fondo oscuro
    private static final Color FG_COLOR = Color.WHITE;                  // Texto blanco
    private static final Color SELECTED_BG = new Color(20, 50, 90);     // Azul más claro para selección
    private static final Color SELECTED_FG = new Color(247, 193, 15);   // Dorado para texto seleccionado

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value,
                                                 int index, boolean isSelected,
                                                 boolean cellHasFocus) {
        JLabel label = (JLabel) super.getListCellRendererComponent(
            list, value, index, isSelected, cellHasFocus);

        // Configurar fuente y padding
        label.setFont(new Font("Tahoma", Font.PLAIN, 16));
        label.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        // Aplicar colores según estado de selección
        if (isSelected) {
            label.setBackground(SELECTED_BG);
            label.setForeground(SELECTED_FG);
        } else {
            label.setBackground(BG_COLOR);
            label.setForeground(FG_COLOR);
        }

        label.setOpaque(true);
        return label;
    }
}
