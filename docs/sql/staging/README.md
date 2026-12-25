# Staging local - PuntoVenta

## 📦 Qué pasar al equipo de staging

**El código ya está en GitHub.** No hay que copiar archivos sueltos:

```bash
git clone https://github.com/poiisonnsanatana1997/puntoventa.git
cd puntoventa
git checkout develop
```

`develop` tiene los 13 commits: folio, reportes, ticket de inventario y reimpresión.

**Lo que sí hay que pasar aparte** (está en esta carpeta `staging/`):

| Archivo | Para qué |
|---------|----------|
| `01-esquema-y-datos.sql` | Crea la base con tablas + usuarios, productos y promos |
| `02-ventas-prueba.sql` | 21 ventas de prueba en 3 días |
| `db.properties.ejemplo` | Plantilla de conexión |

---

## 1️⃣ Base de datos

Requiere **MySQL 8**. Ejecuta en orden:

```bash
mysql --default-character-set=utf8mb4 -u root -p < 01-esquema-y-datos.sql
mysql --default-character-set=utf8mb4 -u root -p < 02-ventas-prueba.sql
```

> ⚠️ **`--default-character-set=utf8mb4` es obligatorio.** La columna
> `usuario.contraseña` lleva ñ; si la codificación se pierde, el login falla con
> `Unknown column 'contraseña'`.

> ⚠️ **Guarda los archivos en UTF-8.** Si el editor los guarda en otra
> codificación, la ñ se corrompe igual.

### Qué crea

| Objeto | Detalle |
|--------|---------|
| Base | `puntoventa_folio` (utf8mb4) |
| Tablas | `productos`, `promos`, `usuario`, `ventas` |
| Usuario app | `puntoventa_app` / `puntoventa_dev_123` (solo SELECT/INSERT/UPDATE/DELETE) |
| Datos | 2 usuarios, 3 productos, 9 promos, 21 ventas |

### Verificar

```sql
USE puntoventa_folio;
SELECT COUNT(*) FROM usuario;    -- 2
SELECT COUNT(*) FROM productos;  -- 3
SELECT COUNT(*) FROM promos;     -- 9
SELECT COUNT(*) FROM ventas;     -- 21
DESCRIBE usuario;                -- la columna debe decir contraseña, con ñ
```

---

## 2️⃣ Configurar la conexión

El repo trae `dist/db.properties` apuntando a **producción** (`DESKTOP-R9KCOTV`).
Hay que reemplazarlo por el de staging:

```bash
cp staging/db.properties.ejemplo dist/db.properties
```

Ajusta usuario y contraseña si en tu equipo son distintos.

> La app lee `db.properties` de la **carpeta desde la que ejecutas el JAR**
> (`System.getProperty("user.dir")`), o sea `dist/`. Nunca va dentro del JAR.

---

## 3️⃣ Ejecutar

Requiere **JDK 8** (o superior compilando con `-target 8`).

```bash
cd dist
java -jar PuntoVenta.jar
```

El `dist/PuntoVenta.jar` del repo **ya está compilado** con todos los cambios.

### Login

| Campo | Valor |
|-------|-------|
| Usuario | **`1`** |
| Contraseña | `prueba` |

> ⚠️ El campo "Usuario" es el **id numérico**, no el nombre. `1` = admin (menú
> completo), `2` = cajero (menú limitado).

---

## 4️⃣ Qué probar

### Reporte de inventario

**Administración → Inventario**, fechas `2026-12-21` a `2026-12-23`:

| Modo | Filas esperadas |
|------|-----------------|
| Sin marcar "R" (individual) | **21** |
| Marcando "R" (agrupado) | **12** |

Columna **Folio** al final. Filtros: Producto, Proveedor, Usuario, Folio
(combinables, sin checkboxes).

### Corte

Usuario `1`, fecha `2026-12-23` → 6 filas con su folio.

### Reimpresión de ticket

Botón **"Reimprimir ticket"** en Inventario y en Corte.

- Busca por folio parcial, ej. `0915` → lista candidatos
- Selecciona → vista previa → Imprimir
- El ticket sale idéntico al de ventas + `*** REIMPRESION ***` bajo el folio

**Folio con 2 líneas** para probar: `V-20261225-194755`

### Imprimir el reporte de inventario

Botón **Imprimir** en Inventario. Ahora sí abre el diálogo (antes reventaba con
`NumberFormatException`).

---

## 5️⃣ Correr las pruebas

```bash
javac -cp "build/classes:dist/PuntoVenta.jar" -d /tmp/t test/OrdenarFechaTest.java
cd dist
java -cp "/tmp/t:.:PuntoVenta.jar" OrdenarFechaTest
```

> ⚠️ **Ejecutar desde `dist/`.** Desde la raíz, `conexion()` no encuentra
> `db.properties`, abre un `JOptionPane` modal y el test se cuelga.

| Suite | Esperado |
|-------|----------|
| `OrdenarFechaTest` | 25/25 |
| `ReimpresionTicketTest` | 19/19 |

---

## ⚠️ Cosas que conviene saber

**El `dist/db.properties` del repo tiene credenciales de producción.** No lo
subas con tus datos de staging; el `db.properties` real va en `.gitignore`
mentalmente — el repo sí lo versiona, así que cuidado al commitear.

**`ventas` no tiene columna de orden de línea.** Al reimprimir, el orden de las
líneas depende del orden natural de MySQL (el de inserción). Funciona, pero no
está garantizado.

**El alto del papel del ticket de inventario se ajusta a las filas** (1 fila =
340 pt, 20 filas = 1280 pt). El de ventas sigue siendo un rollo fijo de ~3464 pt.
