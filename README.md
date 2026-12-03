# MicroPython Tester

Aplicación de escritorio en Java para **probar placas con MicroPython**, pensada sobre todo para
**ESP32** y **ESP8266**. Detecta la placa al conectarla por USB, le graba el firmware oficial y
abre la consola interactiva (`>>>`) para escribirle directamente.

> **Rama `linux`.** El repositorio tiene una rama por sistema operativo (`windows`, `linux`,
> `mac`). Están implementadas `windows` y `linux` (Ubuntu); `mac` contiene únicamente la base
> común. Ver [Ramas](#ramas).

## Qué hace

| Función | Cómo funciona |
| --- | --- |
| **Detección automática de USB** | Vigila los puertos serie cada segundo. Al enchufar una placa la selecciona y, si está activado *Conectar automáticamente*, abre la consola sin tocar nada. Reconoce los chips USB habituales (CH340, CP210x, FTDI, USB nativo de Espressif). |
| **Consola REPL** | Terminal real contra la placa a 115200 baudios: historial con las flechas, autocompletado con `Tab`, `Ctrl+C` (interrumpir), `Ctrl+D` (reinicio suave), `Ctrl+E` (modo pegado), y botones para reinicio físico, pegar y limpiar. |
| **Firmware desde micropython.org** | Lee el catálogo de <https://micropython.org/download/>: eliges familia, placa y versión, y la aplicación descarga el `.bin` (queda en caché para no volver a bajarlo). |
| **Firmware desde una carpeta** | Alternativamente eliges una carpeta local y cualquiera de sus archivos `.bin`. |
| **Grabación (flasheo)** | Usa `esptool`: detecta el chip, borra la flash (opcional) y escribe el firmware en la dirección correcta para cada chip (`0x1000` en ESP32, `0x0` en ESP8266/S3/C3, etc.). Al terminar reconecta la consola. |
| **Entorno virtual de Python** | Si el equipo tiene Python 3.10 o superior, al arrancar crea sola un `venv` propio e instala dentro `esptool` y `mpremote`. No toca tu instalación de Python. |
| **Librerías de Python** | Pestaña para instalar paquetes en ese `venv`, igual que `pip install`: por nombre, con versión fija o pegando el enlace de un repositorio de GitHub. Muestra lo instalado y permite desinstalar. |
| **Archivos de la placa** | Pestaña con el árbol de archivos de la placa: subir archivos elegidos en el PC, descargar, crear carpetas y eliminar. También instala librerías de MicroPython en la placa con `mip` (por nombre o enlace de GitHub). |
| **Editor rápido** | El botón *Modificar* de la pestaña anterior abre el archivo seleccionado en una pestaña de editor propia (verde sobre negro, letra de consola); puedes tener varios archivos abiertos a la vez, y volver a pulsar *Modificar* sobre uno ya abierto solo te lleva a su pestaña. Sirve para cambios pequeños, como corregir un valor: *Subir a la placa* (o Ctrl+S) lo devuelve a su sitio, y *Guardar en este equipo* deja una copia en la carpeta que elijas. *Descartar cambios* devuelve el texto a como está en la placa, *Volver a archivos de la placa* cambia de pestaña sin cerrar nada, y la ✕ de la pestaña cierra el editor y desecha su copia de trabajo; el archivo de la placa no se toca. |

## Requisitos

Probado en **Ubuntu 24.04**; debería funcionar igual en otras distribuciones recientes.

```bash
# JDK 21 para compilar y el módulo venv de Python (Ubuntu lo trae en un paquete aparte)
sudo apt install openjdk-21-jdk python3-venv

# Permiso para usar los puertos serie (/dev/ttyUSB0, /dev/ttyACM0): cierra la sesión y vuelve a entrar
sudo usermod -aG dialout $USER
```

- No hace falta instalar Maven: el proyecto incluye el *wrapper* (`./mvnw`).
- **Python 3.10 o superior** con `python3-venv` (para grabar firmware y gestionar archivos y
  librerías; la consola funciona sin él).
- Los drivers CH340, CP210x y FTDI ya vienen en el kernel.
- Si una placa con chip CH340 aparece y desaparece al conectarla, el servicio de lectores
  braille `brltty` se está quedando con el puerto. Si no lo usas: `sudo apt remove brltty`.

## Uso rápido

```bash
# Ejecutar desde el código fuente
./mvnw javafx:run

# Ejecutar los tests
./mvnw test

# Generar la aplicación portable (carpeta dist/MicroPythonTester)
scripts/package-linux.sh

# Generar el paquete .deb para Ubuntu/Debian (requiere: sudo apt install fakeroot binutils)
scripts/package-linux.sh deb
```

### Aplicación portable

`scripts/package-linux.sh` compila, ejecuta los tests y usa `jpackage` (incluido en el JDK)
para crear `dist/MicroPythonTester/`. Esa carpeta **incluye su propio Java**: se puede copiar a
otro equipo y arrancar con `bin/MicroPythonTester`, sin instalar Java.

### Paquete .deb

`scripts/package-linux.sh deb` genera `dist/micropythontester_0.1.0_amd64.deb`. Se instala con:

```bash
sudo apt install ./dist/micropythontester_0.1.0_amd64.deb
```

La aplicación queda en `/opt/micropythontester` y aparece en el menú de aplicaciones. Para
quitarla: `sudo apt remove micropythontester`.

### Flujo de trabajo típico

1. Abre la aplicación y conecta la placa. Aparece en la lista de arriba y se conecta sola.
2. Pestaña **Firmware**: elige familia, placa y versión (o una carpeta local) y pulsa
   **Grabar firmware**. El *Registro de actividad* muestra la salida de `esptool`.
   - Deja el chip en *Automático* salvo que la detección falle.
   - Si la placa no entra sola en modo de grabación, mantén pulsado su botón **BOOT** mientras
     empieza la grabación.
3. Pestaña **Consola REPL**: al terminar verás el arranque de MicroPython y el prompt `>>>`.
4. Pestaña **Archivos de la placa**: pulsa *Actualizar* para ver el árbol, y *Subir archivos*
   para copiar tu `main.py` o tus módulos. Para una librería publicada, escribe su nombre
   (por ejemplo `umqtt.simple`) o pega el enlace de GitHub y pulsa *Instalar*.
5. Pestaña **Librerías de Python**: instala en el entorno de la aplicación las herramientas
   de PC que necesites (por ejemplo `rshell`).

Mientras se graba firmware o se usan los archivos de la placa, la consola se desconecta sola
(esas herramientas necesitan el puerto serie en exclusiva) y se reconecta al terminar.

## Dónde guarda sus datos

Todo queda en `~/.local/share/micropython-tester/` (o en `$XDG_DATA_HOME` si está definido):

| Carpeta | Contenido |
| --- | --- |
| `venv/` | Entorno virtual de Python con `esptool`, `mpremote` y lo que instales desde la aplicación. Se puede borrar: se vuelve a crear al arrancar. |
| `firmware/` | Firmware descargado de micropython.org. |

## Tecnologías

| Para qué | Biblioteca |
| --- | --- |
| Interfaz gráfica | [JavaFX 21](https://openjfx.io/) con el tema [AtlantaFX](https://github.com/mkpaz/atlantafx) (claro/oscuro) e iconos [Ikonli](https://kordamp.org/ikonli/) |
| Puerto serie | [jSerialComm](https://fazecast.github.io/jSerialComm/) |
| Catálogo de firmware | `java.net.http.HttpClient` del JDK + [jsoup](https://jsoup.org/) para leer el HTML |
| Grabación | [esptool](https://github.com/espressif/esptool) (Python), dentro del `venv` |
| Archivos y librerías de la placa | [mpremote](https://docs.micropython.org/en/latest/reference/mpremote.html) y `mip`, dentro del `venv` |
| Registro (logs) | SLF4J + Logback |
| Tests | JUnit 5 + AssertJ |
| Construcción | Maven (con wrapper) y `jpackage` |

## Arquitectura

El código (todo en inglés) está en `src/main/java/dev/mpytester` y se organiza en capas: los
paquetes de lógica no conocen JavaFX, y la interfaz sigue el patrón **MVVM** (vista → modelo de
vista → servicios).

```
dev.mpytester
├── Launcher, MicroPythonTesterApp   Arranque de JavaFX y ventana principal
├── AppContext                       "Composition root": aquí se crean y conectan todos los objetos
├── platform/    HostPlatform        Todo lo que depende del sistema operativo (única implementación: LinuxPlatform)
├── process/     ProcessRunner       Ejecución de programas externos (python, pip, esptool)
├── python/      PythonLocator, VenvManager, PipService   Búsqueda de Python, entorno virtual y pip
├── serial/      DeviceMonitor, SerialConnection Detección de USB y enlace serie con la placa
├── firmware/    FirmwareCatalog, FirmwareDownloader, DownloadPageParser   Catálogo y descargas
├── flash/       FlashService, EsptoolCommands, ChipFamily                 Grabación con esptool
├── board/       BoardFileService, MpremoteCommands                        Archivos y librerías de la placa (mpremote)
├── terminal/    TerminalBuffer, KeyMapper       Emulación mínima de terminal para el REPL
└── ui/
    ├── viewmodel/   Estado y comportamiento de cada pantalla (sin controles gráficos)
    └── view/        Controles JavaFX; solo enlazan propiedades de los modelos de vista
```

Decisiones de diseño que conviene conocer antes de modificarlo:

- **Inyección de dependencias manual.** Cada clase recibe sus colaboradores por el constructor y
  `AppContext` es el único sitio que hace `new` de los servicios. Para este tamaño de aplicación
  es más fácil de seguir y depurar que un framework de inyección.
- **Interfaces en las fronteras con el exterior** (`ProcessRunner`, `HttpFetcher`,
  `SerialPortScanner`, `SerialConnectionFactory`, `HostPlatform`). Gracias a ellas los tests
  usan dobles en memoria y no necesitan placa, red ni Python.
- **Hilos.** El trabajo lento (serie, red, procesos) corre en segundo plano y los resultados se
  publican en el hilo de JavaFX a través de `AppThreads`. En los tests ambos ejecutores son
  síncronos, por eso los modelos de vista se prueban sin arrancar JavaFX.
- **El REPL es una terminal "cruda".** La aplicación no edita la línea: envía cada tecla a la
  placa y dibuja lo que MicroPython responde (`TerminalBuffer` interpreta `\r`, `\b` y las
  secuencias ANSI que usa MicroPython). Así el historial, el autocompletado y el modo pegado
  funcionan igual que en PuTTY o `mpremote`.
- **Textos de la interfaz fuera del código.** Están en
  `src/main/resources/dev/mpytester/messages.properties` (inglés) y `messages_es.properties`
  (español). La aplicación elige el idioma del sistema. Un test verifica que ambos archivos
  tengan las mismas claves.
- **JavaFX desde el classpath.** No se usa `module-info.java` para simplificar el empaquetado;
  por eso `main` está en `Launcher` y al arrancar aparece el aviso inofensivo
  *"Unsupported JavaFX configuration"*.

### Cómo extenderla

- **Otra familia de placas en el catálogo:** añade un valor a `firmware/BoardFamily`.
- **Otro chip de Espressif:** añade un valor a `flash/ChipFamily` con su dirección de grabación.
- **Otro adaptador USB reconocido:** añade su VID:PID en `serial/KnownUsbDevices`.
- **Otro paquete de Python en el entorno:** añádelo a `VenvManager.REQUIRED_PACKAGES`.
- **Un texto nuevo en pantalla:** añade la clave en los dos archivos `messages*.properties`.

## Tests

`./mvnw test` ejecuta 197 tests unitarios que cubren el emulador de terminal, el mapeo de
teclado, el análisis de las páginas de micropython.org, la descarga con caché, la creación del
entorno virtual, pip, la construcción de los comandos de `esptool` y `mpremote`, el flujo de
grabación, la gestión de archivos de la placa, la detección de dispositivos y los modelos de
vista.

Lo que los tests **no** cubren, porque necesita hardware: la comunicación real con una placa,
la grabación real con `esptool` y las transferencias reales con `mpremote`.

## Ramas

| Rama | Estado |
| --- | --- |
| `windows` | Implementada. |
| `linux` | Implementada para Ubuntu (paquete `.deb`). |
| `mac` | Solo la base común. Pendiente. |

Las ramas `windows` y `linux` comparten todo el código salvo lo que depende del sistema:
la implementación de `platform/HostPlatform` (`WindowsPlatform` o `LinuxPlatform`), la línea
de `AppContext` que la crea, los scripts de `scripts/` y este README. Para portar un cambio de
una rama a otra basta con `git cherry-pick` del commit.

Para hacer la rama `mac` habría que crear `MacPlatform` (intérprete del venv en `bin/python`,
datos en `~/Library/Application Support`) y un script de empaquetado con
`jpackage --type dmg`.

## Limitaciones conocidas

- Solo graba imágenes `.bin` con `esptool` (familias ESP32 y ESP8266). Las placas que se
  programan copiando un `.uf2` (por ejemplo Raspberry Pi Pico) pueden usar la consola REPL y
  la pestaña de archivos, pero no la de firmware.
- Usar los archivos de la placa interrumpe el programa que esté corriendo en ella (`mpremote`
  necesita tomar el control del intérprete).
- micropython.org no ofrece una API: el catálogo se obtiene leyendo su HTML. Si cambian el
  diseño de la página habrá que ajustar `firmware/DownloadPageParser` (sus tests usan copias
  recortadas de las páginas reales).
