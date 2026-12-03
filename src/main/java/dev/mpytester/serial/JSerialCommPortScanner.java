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
                        port.getSystemPortName(),
                        port.getDescriptivePortName(),
                        port.getVendorID(),
                        port.getProductID()))
                .sorted(Comparator.comparing(SerialPortInfo::systemName))
                .toList();
    }
}
