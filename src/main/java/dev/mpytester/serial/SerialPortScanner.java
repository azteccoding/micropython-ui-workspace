package dev.mpytester.serial;

import java.util.List;

/** Enumerates the serial ports currently present on the machine. */
@FunctionalInterface
public interface SerialPortScanner {

    List<SerialPortInfo> scan();
}
