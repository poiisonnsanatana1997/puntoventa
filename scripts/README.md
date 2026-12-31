# Scripts del servidor (Linux)

Scripts para trabajar con la app en el servidor: pantalla virtual (Xvfb) y
acceso remoto desde el navegador (noVNC). En Windows se usa `build.sh` de la
raiz.

Todos detectan el layout solos: funcionan igual en el repo (donde el proyecto
esta en la raiz) y en el servidor (donde esta dentro de `PuntoVenta/`).

## Que hace cada uno

| Script | Que hace | Uso |
| --- | --- | --- |
| `build.sh` | Compila con Java 8 y arma el JAR portable en `dist/` | `./scripts/build.sh` |
| `run-app.sh` | Levanta la app desde `dist/` en el display virtual | `./scripts/run-app.sh` |
| `restart-app.sh` | Cierra y vuelve a levantar la app | `./scripts/restart-app.sh` |
| `start-dev-gui.sh` | Levanta Xvfb + fluxbox + x11vnc + websockify | `VNC_PASS=<clave> ./scripts/start-dev-gui.sh` |
| `start-novnc.sh` | Levanta websockify para publicar el VNC | `./scripts/start-novnc.sh` |
| `screenshot.sh` | Captura la pantalla a un PNG | `./scripts/screenshot.sh nombre` |

## Notas de uso

### build.sh
Compila todo `src/` con `-target 8 -source 8`, verifica que las clases
queden en version 52 y arma `dist/PuntoVenta.jar` con las librerias y las
imagenes. Limpia `build/classes` y `build/portable` antes de compilar para
que no queden clases viejas en el JAR.

`db.properties` y `ticket.properties` **nunca** van dentro del JAR: se
quedan junto a el, en `dist/`.

### run-app.sh
Corre la app desde `dist/` porque el codigo lee `db.properties`,
`ticket.properties` e `imagenes/` desde `System.getProperty("user.dir")`.
Si no encuentra un Xvfb en el display, llama a `start-dev-gui.sh`.

### restart-app.sh
Mata solo el proceso `java` de PuntoVenta (nunca el shell que lo invoca) y lo
vuelve a levantar. El log queda en `logs/app.log`.

### start-dev-gui.sh
Stack completa: `Xvfb :99` -> `x11vnc :5900` -> `websockify :6080` ->
nginx (HTTPS). Necesita **`VNC_PASS`**, que no se versiona:

```bash
VNC_PASS=<clave> ./scripts/start-dev-gui.sh
```

O deja la clave en el archivo `.vnc-pass` en la raiz (esta en
`.gitignore`, no se sube al repo):

```bash
echo '<clave>' > .vnc-pass
```

Requisitos: `xvfb`, `fluxbox`, `x11vnc`, `websockify` (paquete noVNC) y
`nginx`.

### start-novnc.sh
Solo levanta `websockify`. El usuario y la clave del sitio los maneja nginx
en su configuracion, no este script.

### screenshot.sh
Guarda la captura en la raiz del proyecto: `./scripts/screenshot.sh arqueo`
produce `arqueo.png`. Usa `DISPLAY` (por defecto `:99`).

## Claves y datos del servidor

Las claves **no se versionan**. Van por variable de entorno (`VNC_PASS`) o en
el archivo `.vnc-pass`, que esta en `.gitignore`. Lo mismo con
`db.properties` y `ticket.properties`: solo existen las plantillas
`db.properties.example` y `ticket.properties.example`.
