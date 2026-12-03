# MicroPython Tester

Aplicación de escritorio en Java para **probar placas con MicroPython**, pensada sobre todo para
**ESP32** y **ESP8266**. Detecta la placa al conectarla por USB, le graba el firmware oficial y
abre la consola interactiva (`>>>`) para escribirle directamente.

> **Rama `windows`.** El repositorio tiene una rama por sistema operativo (`windows`, `linux`,
> `mac`). De momento solo está implementada la de Windows; las otras dos contienen únicamente
> la base común. Ver [Ramas](#ramas).

## Qué hace

| Función | Cómo funciona |
| --- | --- |
| **Detección automática de USB** | Vigila los puertos serie cada segundo. Al enchufar una placa la selecciona y, si está activado *Conectar automáticamente*, abre la consola sin tocar nada. Reconoce los chips USB habituales (CH340, CP210x, FTDI, USB nativo de Espressif). |
| **Consola REPL** | Terminal real contra la placa a 115200 baudios: historial con las flechas, autocompletado con `Tab`, `Ctrl+C` (interrumpir), `Ctrl+D` (reinicio suave), `Ctrl+E` (modo pegado), y botones para reinicio físico, pegar y limpiar. |
| **Firmware desde micropython.org** | Lee el catálogo de <https://micropython.org/download/>: eliges familia, placa y versión, y la aplicación descarga el `.bin` (queda en caché para no volver a bajarlo). |
| **Firmware desde una carpeta** | Alternativamente eliges una carpeta local y cualquiera de sus archivos `.bin`. |
| **Grabación (flasheo)** | Usa `esptool`: detecta el chip, borra la flash (opcional) y escribe el firmware en la dirección correcta para cada chip (`0x1000` en ESP32, `0x0` en ESP8266/S3/C3, etc.). Al terminar reconecta la consola. |
| **Entorno virtual de Python** | Si el equipo tiene Python 3.10 o superior, al arrancar crea sola un `venv` propio e instala `esptool` dentro. No toca tu instalación de Python. |

## Requisitos

- **Windows 10 u 11.**
- **JDK 21** o superior para compilar (por ejemplo [Eclipse Temurin](https://adoptium.net/)).
  No hace falta instalar Maven: el proyecto incluye el *wrapper* (`mvnw.cmd`).
- **Python 3.10 o superior** (solo para grabar firmware; la consola funciona sin él).
  Instálalo desde <https://www.python.org/downloads/> marcando *Add python.exe to PATH*.
- **Driver USB de la placa**, si Windows no lo trae: CH340/CH9102 (WCH) o CP210x (Silicon Labs).
  Si la placa no aparece en la lista, casi siempre es el driver o un cable que solo carga.

## Uso rápido

```bat
:: Ejecutar desde el código fuente
mvnw.cmd javafx:run

:: Ejecutar los tests
mvnw.cmd test

:: Generar la aplicación portable (carpeta dist\MicroPythonTester)
scripts\package-windows.bat
```

### Aplicación portable

`scripts\package-windows.bat` compila, ejecuta los tests y usa `jpackage` (incluido en el JDK)
para crear `dist\MicroPythonTester\`. Esa carpeta **incluye su propio Java**: se puede copiar a
otro equipo o a una memoria USB y arrancar con `MicroPythonTester.exe`, sin instalar nada.
(Python sigue siendo necesario en el equipo de destino para poder grabar firmware.)

### Flujo de trabajo típico

1. Abre la aplicación y conecta la placa. Aparece en la lista de arriba y se conecta sola.
2. Pestaña **Firmware**: elige familia, placa y versión (o una carpeta local) y pulsa
   **Grabar firmware**. El *Registro de actividad* muestra la salida de `esptool`.
   - Deja el chip en *Automático* salvo que la detección falle.
   - Si la placa no entra sola en modo de grabación, mantén pulsado su botón **BOOT** mientras
     empieza la grabación.
3. Pestaña **Consola REPL**: al terminar verás el arranque de MicroPython y el prompt `>>>`.

## Dónde guarda sus datos

Todo queda en `%LOCALAPPDATA%\MicroPythonTester\`:

| Carpeta | Contenido |
| --- | --- |
| `venv\` | Entorno virtual de Python con `esptool`. Se puede borrar: se vuelve a crear al arrancar. |
| `firmware\` | Firmware descargado de micropython.org. |

## Tecnologías

| Para qué | Biblioteca |
| --- | --- |
| Interfaz gráfica | [JavaFX 21](https://openjfx.io/) con el tema [AtlantaFX](https://github.com/mkpaz/atlantafx) (claro/oscuro) e iconos [Ikonli](https://kordamp.org/ikonli/) |
| Puerto serie | [jSerialComm](https://fazecast.github.io/jSerialComm/) |
| Catálogo de firmware | `java.net.http.HttpClient` del JDK + [jsoup](https://jsoup.org/) para leer el HTML |
| Grabación | [esptool](https://github.com/espressif/esptool) (Python), dentro del `venv` |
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
├── platform/    HostPlatform        Todo lo que depende del sistema operativo (única implementación: WindowsPlatform)
├── process/     ProcessRunner       Ejecución de programas externos (python, pip, esptool)
├── python/      PythonLocator, VenvManager      Búsqueda de Python y creación del entorno virtual
├── serial/      DeviceMonitor, SerialConnection Detección de USB y enlace serie con la placa
├── firmware/    FirmwareCatalog, FirmwareDownloader, DownloadPageParser   Catálogo y descargas
├── flash/       FlashService, EsptoolCommands, ChipFamily                 Grabación con esptool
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

`mvnw.cmd test` ejecuta 117 tests unitarios que cubren el emulador de terminal, el mapeo de
teclado, el análisis de las páginas de micropython.org, la descarga con caché, la creación del
entorno virtual, la construcción de los comandos de `esptool`, el flujo de grabación, la
detección de dispositivos y los modelos de vista.

Lo que los tests **no** cubren, porque necesita hardware: la comunicación real con una placa y
la grabación real con `esptool`.

## Ramas

| Rama | Estado |
| --- | --- |
| `windows` | Implementada. |
| `linux` | Solo la base común. Pendiente. |
| `mac` | Solo la base común. Pendiente. |

Portar la aplicación a otro sistema consiste, en esencia, en:

1. Crear otra implementación de `platform/HostPlatform` (comandos de Python `python3`,
   intérprete del venv en `bin/python`, carpeta de datos del sistema) y usarla en `AppContext`.
2. Usar la ruta completa del puerto (`/dev/ttyUSB0`, `/dev/cu.usbserial-…`) en
   `serial/JSerialCommPortScanner`.
3. Añadir el script de empaquetado con `jpackage` para ese sistema (las dependencias de JavaFX
   de Maven ya se resuelven según el sistema donde se compila).

## Limitaciones conocidas

- Solo graba imágenes `.bin` con `esptool` (familias ESP32 y ESP8266). Las placas que se
  programan copiando un `.uf2` (por ejemplo Raspberry Pi Pico) pueden usar la consola REPL,
  pero no la pestaña de firmware.
- micropython.org no ofrece una API: el catálogo se obtiene leyendo su HTML. Si cambian el
  diseño de la página habrá que ajustar `firmware/DownloadPageParser` (sus tests usan copias
  recortadas de las páginas reales).
