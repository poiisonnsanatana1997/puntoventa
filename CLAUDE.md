# PuntoVenta - Reglas de Construcción

## Java Version

**Java 8 (1.8) es la versión obligatoria para compilar y ejecutar.**

### Reglas de compilación
- `javac.source=1.8`
- `javac.target=1.8`
- NO usar características de versiones superiores (9+)
- Verificar class file version 52 después de compilar

### Build manual
```bash
rm -rf build/classes && mkdir -p build/classes
javac -target 8 -source 8 -encoding UTF-8 -cp "lib/mysql-connector-java-5.1.47-bin.jar;lib/jcalendar-1.4.jar" -sourcepath src -d build/classes $(find src -name "*.java")
```

**Siempre limpiar `build/classes` antes de compilar.** `javac` solo sobrescribe: si
una clase se renombra o se borra, su `.class` viejo se queda en la carpeta y
viaja al JAR. En el servidor esto lo hace `scripts/build.sh`; en Windows lo
hace `build.sh`.

### Crear JAR
```bash
jar cfm dist/PuntoVenta.jar manifest.mf -C build/classes .
```

### Manifest (manifest.mf)
```mf
Manifest-Version: 1.0
Main-Class: Vistas.Login
```

**El JAR siempre debe tener Main-Class: Vistas.Login para iniciar por Login, no por Principal.**

### Verificar version de clases
```bash
javap -v build/classes/Ventas/ticket.class | grep "major version"
# Debe mostrar: 52
```

## Reglas de construcción

### No borrar carpetas sin autorización
NO usar `rm -rf` en carpetas como `dist/`, `build/`, etc. sin permiso del usuario. Si necesitas crear una carpeta que no existe, usar `mkdir -p`. Si necesitas limpiar, preguntar primero.

**Excepción autorizada:** los scripts de build (`build.sh` y
`scripts/build.sh`) limpian `build/classes` y `build/portable` antes de
compilar. Eso lo pidió el usuario para que no queden clases viejas en el JAR.
Nunca se borra `dist/` ni `src/`.

### JAR portable con todas las dependencias
El JAR se distribuye como aplicación portable. Debe incluir:
- Clases compiladas del proyecto
- Librerías externas (mysql-connector, jcalendar)
- Recursos propios (carpeta imagenes/)

Solo UN JAR en `dist/`.

**Build completo:**
```bash
rm -rf build/classes && mkdir -p build/classes
javac -target 8 -source 8 -encoding UTF-8 -cp "lib/mysql-connector-java-5.1.47-bin.jar;lib/jcalendar-1.4.jar" -sourcepath src -d build/classes $(find src -name "*.java")
```

En Linux el build completo se hace con `scripts/build.sh`, que además arma el
JAR portable y verifica que no se cuele `db.properties` dentro.

**Crear JAR portable:**
```bash
mkdir -p build/portable
cp -r build/classes/* build/portable/
unzip -qo lib/mysql-connector-java-5.1.47-bin.jar -d build/portable/
unzip -qo lib/jcalendar-1.4.jar -d build/portable/
cp -r src/imagenes build/portable/
jar cfm dist/PuntoVenta.jar manifest.mf -C build/portable .
```

**Verificar recursos (imágenes) dentro del JAR:**
```bash
jar tf dist/PuntoVenta.jar | grep imagenes
```

**El manifest.mf debe tener Main-Class: Vistas.Login para iniciar por Login.**

## Scripts del servidor

En Linux el trabajo con la app (build, ejecucion en display virtual, capturas
y acceso remoto) se hace con los scripts de `scripts/`. Cada uno documenta su
uso en su cabecera y el detalle esta en `scripts/README.md`.

**Las claves no se versionan.** El VNC usa `VNC_PASS` o el archivo local
`.vnc-pass` (esta en `.gitignore`). `db.properties` y `ticket.properties`
tampoco: solo existen las plantillas `.example`.