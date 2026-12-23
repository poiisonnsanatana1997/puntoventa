# Ticket Width Configuration Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Implementar configuración externa para tamaño de ticket (58mm o 80mm) sin recompilar.

**Architecture:** Clase utilitaria `TicketConfig` en paquete `Config` que lee archivo properties externo. Los 3 archivos de impresión usan `TicketConfig.getTicketWidthCM()` en lugar de valor hardcodeado.

**Tech Stack:** Java puro (java.util.Properties), sin dependencias externas.

---

## Tasks

### Task 1: Crear TicketConfig.java

**Files:**
- Create: `src/Config/TicketConfig.java`

**Step 1: Crear archivo con la clase**

```java
package Config;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class TicketConfig {
    private static final String CONFIG_FILE = "ticket.properties";
    private static final double DEFAULT_WIDTH_CM = 8.0; // 80mm

    public static double getTicketWidthCM() {
        Properties prop = new Properties();
        try {
            // Cargar desde el directorio donde se ejecuta el JAR
            String userDir = System.getProperty("user.dir");
            String configPath = userDir + System.getProperty("file.separator") + CONFIG_FILE;

            try (FileInputStream fis = new FileInputStream(configPath)) {
                prop.load(fis);
                String width = prop.getProperty("ticket.width", "80");
                return Double.parseDouble(width) / 10.0; // mm a cm
            }
        } catch (IOException | NumberFormatException e) {
            // Archivo no existe o malformado - usar default
            return DEFAULT_WIDTH_CM;
        }
    }
}
```

**Step 2: Commit**

```bash
git add src/Config/TicketConfig.java
git commit -m "feat: add TicketConfig for external ticket width configuration"
```

---

### Task 2: Modificar ticket.java para usar TicketConfig

**Files:**
- Modify: `src/Ventas/ticket.java:42`

**Step 1: Agregar import después de package Ventas**

```java
import Config.TicketConfig;
```

**Step 2: Cambiar línea 42**

```java
// Antes:
double width = convert_CM_To_PPI(8);

// Después:
double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
```

**Step 3: Commit**

```bash
git add src/Ventas/ticket.java
git commit -m "feat: use TicketConfig for width in ticket.java"
```

---

### Task 3: Modificar ticketmodificar.java

**Files:**
- Modify: `src/Ventas/ticketmodificar.java:41`

**Step 1: Agregar import**

```java
import Config.TicketConfig;
```

**Step 2: Cambiar línea 41**

```java
// Antes:
double width = convert_CM_To_PPI(8);

// Después:
double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
```

**Step 3: Commit**

```bash
git add src/Ventas/ticketmodificar.java
git commit -m "feat: use TicketConfig for width in ticketmodificar.java"
```

---

### Task 4: Modificar imprimirinventario.java

**Files:**
- Modify: `src/Inventario/imprimirinventario.java:41`

**Step 1: Agregar import**

```java
import Config.TicketConfig;
```

**Step 2: Cambiar línea 41**

```java
// Antes:
double width = convert_CM_To_PPI(8);

// Después:
double width = convert_CM_To_PPI(TicketConfig.getTicketWidthCM());
```

**Step 3: Commit**

```bash
git add src/Inventario/imprimirinventario.java
git commit -m "feat: use TicketConfig for width in imprimirinventario.java"
```

---

### Task 5: Crear archivo de configuración de ejemplo

**Files:**
- Create: `dist/ticket.properties.example`

**Step 1: Crear archivo**

```properties
# Tamaño del ticket en milímetros
# Opciones: 58 o 80
ticket.width=80
```

**Step 2: Explicar al usuario**

El archivo `ticket.properties` debe crearse manualmente junto al JAR en la carpeta `dist/`. Copiar `ticket.properties.example` a `ticket.properties` y cambiar el valor según necesidad.

**Step 3: Commit**

```bash
git add dist/ticket.properties.example
git commit -m "docs: add ticket.properties.example template"
```

---

### Task 6: Verificación

**Step 1: Compilar proyecto en NetBeans**

```bash
# Clean and build
ant clean dist
```

**Step 2: En carpeta dist/, crear ticket.properties con contenido**

```properties
ticket.width=58
```

**Step 3: Imprimir ticket de prueba desde la aplicación**

**Step 4: Verificar que el ticket sale en 58mm**

**Step 5: Cambiar a ticket.width=80, re-imprimir**

**Step 6: Verificar que el ticket sale en 80mm**

---

## Resumen de archivos a crear/modificar

| Acción | Archivo |
|--------|---------|
| Create | `src/Config/TicketConfig.java` |
| Modify | `src/Ventas/ticket.java` |
| Modify | `src/Ventas/ticketmodificar.java` |
| Modify | `src/Inventario/imprimirinventario.java` |
| Create | `dist/ticket.properties.example` |

## Uso después de implementar

1. Compilar → genera JAR en `dist/`
2. Copiar `ticket.properties.example` a `ticket.properties` junto al JAR
3. Editar `ticket.width=58` o `ticket.width=80`
4. Imprimir - el sistema usa el ancho configurado