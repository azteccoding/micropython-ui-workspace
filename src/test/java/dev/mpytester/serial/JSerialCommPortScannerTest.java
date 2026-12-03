package dev.mpytester.serial;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JSerialCommPortScannerTest {

    @Test
    void windowsPortsAreIdentifiedByName() {
        assertThat(JSerialCommPortScanner.portIdentifier("COM3", "\\\\.\\COM3")).isEqualTo("COM3");
    }

    @Test
    void unixPortsAreIdentifiedByDevicePath() {
        assertThat(JSerialCommPortScanner.portIdentifier("ttyUSB0", "/dev/ttyUSB0")).isEqualTo("/dev/ttyUSB0");
        assertThat(JSerialCommPortScanner.portIdentifier("cu.usbserial-10", "/dev/cu.usbserial-10"))
                .isEqualTo("/dev/cu.usbserial-10");
    }
}
