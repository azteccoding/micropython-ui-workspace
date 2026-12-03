# MicroPython Tester

Aplicación de escritorio en Java para probar placas con MicroPython (sobre todo ESP32 y
ESP8266): detecta la placa por USB, le graba el firmware oficial y abre la consola `>>>`.

## Ramas

El proyecto tiene una rama por sistema operativo:

| Rama | Estado |
| --- | --- |
| `windows` | Implementada. Empieza por aquí: `git checkout windows`. |
| `linux` | Pendiente. De momento solo contiene esta base común. |
| `mac` | Pendiente. De momento solo contiene esta base común. |

El README de la rama `windows` explica la arquitectura y qué hay que cambiar para portar la
aplicación a los otros sistemas.
