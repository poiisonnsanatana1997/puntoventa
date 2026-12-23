# Ticket Width Configuration - Design Spec

**Date:** 2026-05-08
**Status:** Approved

## Context
El sistema de punto de venta imprime tickets en papel térmico. El usuario necesita poder configurar el ancho del ticket entre 58mm y 80mm sin recompilar, usando un archivo de configuración externo.

## Solución

### Archivo de Configuración
- **Ubicación:** Junto al JAR compilado (carpeta `dist/`)
- **Nombre:** `ticket.properties`
- **Formato:**
```properties
# Ancho del ticket en milímetros: 58 o 80
ticket.width=80
```

### Clase Lectora — `TicketConfig`
- **Ubicación:** `src/Config/TicketConfig.java`
- **Paquete:** `Config`
- **Responsabilidad:** Leer `ticket.properties` desde el directorio de ejecución, validar que el valor sea 58 o 80. Cualquier otro valor retorna 80 por defecto.

```java
public static double getTicketWidthCM() {
    // ...
    String width = prop.getProperty("ticket.width", "80");
    double value = Double.parseDouble(width) / 10.0; // mm a cm

    // Validación: solo acepta 58mm o 80mm
    if (value != 5.8 && value != 8.0) {
        return 8.0; // default a 80mm
    }
    return value;
}
```

### Comportamiento
1. Si `ticket.properties` no existe o no se puede leer → usa 80mm por defecto
2. Si existe pero el valor no es 58 ni 80 → usa 80mm por defecto
3. Si existe y el valor es 58 o 80 → usa ese valor

### Archivos a Modificar

| Archivo | Cambio |
|---------|--------|
| `src/Config/TicketConfig.java` | Agregar validación 58/80 en `getTicketWidthCM()` |
| `src/Ventas/ticket.java` | Ya usa `TicketConfig.getTicketWidthCM()` — sin cambios |
| `src/Ventas/ticketmodificar.java` | Ya usa `TicketConfig.getTicketWidthCM()` — sin cambios |
| `src/Inventario/imprimirinventario.java` | Ya usa `TicketConfig.getTicketWidthCM()` — sin cambios |

### Verificación
1. Crear `ticket.properties` con `ticket.width=58` → validar que imprime en 58mm
2. Crear `ticket.properties` con `ticket.width=80` → validar que imprime en 80mm
3. Crear `ticket.properties` con `ticket.width=70` (valor inválido) → debe usar 80mm por defecto
4. Sin archivo `ticket.properties` → debe usar 80mm por defecto

## Archivos
- `src/Config/TicketConfig.java` (modificado — agregar validación)
- `ticket.properties` (creado por usuario junto al JAR)
