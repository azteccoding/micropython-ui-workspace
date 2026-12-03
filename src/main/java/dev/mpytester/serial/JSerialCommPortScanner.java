package dev.mpytester.serial;

import com.fazecast.jSerialComm.SerialPort;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** {@link SerialPortScanner} backed by jSerialComm. */
public final class JSerialCommPortScanner implements SerialPortScanner {

    @Override
    public List<SerialPortInfo> scan() {
        return Arrays.stream(SerialPort.getCommPorts())
                .map(port -> new SerialPortInfo(
                        portIdentifier(port.getSystemPortName(), port.getSystemPortPath()),
                        port.getDescriptivePortName(),
                        port.getVendorID(),
                        port.getProductID()))
                .sorted(Comparator.comparing(SerialPortInfo::systemName))
                .toList();
    }

    /**
     * Chooses the identifier other tools (esptool, mpremote) expect for a port: the device
     * path on Unix-like systems ({@code /dev/ttyUSB0}) and the plain name on Windows
     * ({@code COM3}, whose path would be the less familiar {@code \\.\COM3}).
     */
    static String portIdentifier(String systemName, String systemPath) {
        return systemPath != null && systemPath.startsWith("/dev/") ? systemPath : systemName;
    }
}
