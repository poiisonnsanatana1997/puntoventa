package Vistas;

/**
 * Clase que representa un producto para el sistema de autocompletado.
 * Encapsula la información básica de un producto de la base de datos.
 *
 * @author Sistema PuntoVenta
 */
public class ProductoItem {
    private String id_producto;
    private String nombre;
    private float costo;
    private int stock;

    /**
     * Constructor para crear un nuevo ProductoItem
     * @param id_producto Código de barras o ID del producto
     * @param nombre Nombre del producto
     * @param costo Precio del producto
     * @param stock Cantidad disponible en inventario
     */
    public ProductoItem(String id_producto, String nombre, float costo, int stock) {
        this.id_producto = id_producto;
        this.nombre = nombre;
        this.costo = costo;
        this.stock = stock;
    }

    public String getIdProducto() {
        return id_producto;
    }

    public String getNombre() {
        return nombre;
    }

    public float getCosto() {
        return costo;
    }

    public int getStock() {
        return stock;
    }

    /**
     * Representación en texto del producto para mostrar en la lista de autocompletado
     * Formato: "CODIGO - NOMBRE ($PRECIO)"
     */
    @Override
    public String toString() {
        return id_producto + " - " + nombre + " ($" + String.format("%.2f", costo) + ")";
    }
}
