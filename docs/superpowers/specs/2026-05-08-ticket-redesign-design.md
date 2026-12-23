# Ticket Redesign - Design Spec

**Date:** 2026-05-08
**Status:** Draft

## Context
El ticket de venta actual tiene dos problemas:
1. **Letra muy pequeña** — Font `Monospaced` size 7 en ticket.java, `Arial BOLD` size 5 en ticketmodificar.java
2. **Nitidez deficiente** — El uso de bold en impresoras térmicas requiere más calor, causando impresión borrosa/corrida

Información obligatoria en el ticket:
- Nombre de la tienda y dirección (sí son obligatorios)
- Lista de productos con nombre, cantidad y precio

## Solution Overview

### Problema raíz
- Fuente pequeña + bold = mala calidad en impresoras térmicas
- No hay adaptación del tamaño de fuente al ancho real del ticket
- El layout usa coordenadas fijas que no escalan con el ancho

### Solución
- **Sin negrita** — Solo `Font.PLAIN`, nunca `Font.BOLD`
- **Fuente adaptativa** — Tamaño calculado dinámicamente según el ancho real imprimible del ticket
- **Layout proporcional** — Las posiciones de columnas se recalculan con cada impresión

---

## ticket.java — Nuevo Diseño

### Fuente
```
Font name:  Monospaced (fijo, siempre)
Font style: Font.PLAIN (nunca BOLD)
Font size:  Calculado dinámicamente (ver tabla abajo)
```

### Tamaño de fuente por ancho
| Ancho ticket | Área imprimible aprox. | Font size |
|-------------|----------------------|-----------|
| 58mm        | ~20mm (57pt)         | 9pt       |
| 80mm        | ~27mm (77pt)         | 10pt      |

El tamaño se calcula con la fórmula:
```java
double fontSize = (ticketWidthCM >= 7.0) ? 10.0 : 9.0;
// 80mm → 10pt, 58mm → 9pt
```

### Layout del ticket (ticket.java)

```
Línea 1:  ****************************************
Línea 2:       MODELORAMA TRES CANTOS
Línea 3:  ****************************************
Línea 4:  Carrt. Acapulco Pinotepa S/N
Línea 5:  Plan de los Amates, Aca. Gro.
Línea 6:  ---------- (guiones, ancho total)
Línea 7:  Producto    Cant.   SubT.
Línea 8:  ---------- (guiones, ancho total)

[Para cada producto]
  Nombre producto (wrapped si ocupa más de 1 línea)
  Cant.: XX   SubT.: XX.XX

Línea N:  ---------- (guiones, ancho total)
         TOTAL: XXXX.XX
Línea N+2: yyyy/MM/dd HH:mm:ss
Línea N+3: ****************************************
Línea N+4:       GRACIAS POR VISITAR
Línea N+5:      MODELORAMA TRES CANTOS
Línea N+6: ****************************************
```

### Estructura del papel
```java
double headerHeight = 20.0;
double middleHeight = 80.0;   // se expande dinámicamente
double footerHeight = 20.0;
// height total = headerHeight + middleHeight + footerHeight
```

### Columnas
- **productPosition:** `0`
- **qtyPosition:** calculado desde la derecha menos `qtyLength + columnGap`
- **amtPosition:** calculado desde la derecha menos `amtLength`
- Los anchos de `qtyLength` y `amtLength` se calculan con `FontMetrics` de la fuente efectiva

### Wrapping de texto
- `wrapText()` ya existe en `ticket.java` — se reutiliza sin cambios
- El producto puede ocupar 1 o más líneas; las líneas subsecuentes solo muestran texto (sin cantidad ni subtotal)

---

## ticketmodificar.java — Nuevo Diseño

### Fuente
```
Font name:  Monospaced (fijo, siempre —一致的)
Font style: Font.PLAIN (nunca BOLD)
Font size:  Mismo cálculo dinámico que ticket.java
```

### Layout del ticket (ticketmodificar.java)

```
Línea 1:  ----------
Línea 2:  Fecha de ejecución: yyyy/MM/dd HH:mm:ss
Línea 3:  ----------

[Para cada producto]
  Nombre: XXXXXXXXXX
  Stock: XX   Costo: XX.XX   Precio: XX.XX

Línea N:  ----------
```

### Estructura del papel
Same as ticket.java — `headerHeight + middleHeight + footerHeight`

### Columnas (ticketmodificar.java)
- **qtyPosition:** calculado dinámicamente
- **amtPosition:** calculado dinámicamente
- Se eliminan las coordenadas hardcoded (90, 120, 60)

---

## Cambios en TicketConfig

No cambios necesarios en `TicketConfig.java` — se mantiene la validación 58/80 existente.

Se agrega método辅助:

```java
public static double getTicketFontSize() {
    double width = getTicketWidthCM();
    return (width >= 7.0) ? 10.0 : 9.0;
}
```

---

## Archivos a Modificar

| Archivo | Cambios |
|---------|---------|
| `src/Config/TicketConfig.java` | Agregar `getTicketFontSize()` |
| `src/Ventas/ticket.java` | Font size dinámico, quitar BOLD, eliminar encabezado tienda, alinear columnas con metrics |
| `src/Ventas/ticketmodificar.java` | Font size dinámico, quitar BOLD, quitar coordenadas hardcoded |

---

## Verificación
1. Imprimir ticket en 58mm → texto legible, sin negrita, sin borrosidad
2. Imprimir ticket en 80mm → texto más grande, mismo layout proportionally wider
3. Imprimir reporte en 58mm y 80mm → mismo comportamiento
4. Productos con nombres largos → se hacen wrap correctamente
5. Productos con nombres cortos → se alinean bien las columnas
