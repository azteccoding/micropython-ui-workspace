package dev.mpytester.serial;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KnownUsbDevicesTest {

    @Test
    void recognisesCommonUsbToSerialBridges() {
        assertThat(KnownUsbDevices.describe(0x1A86, 0x7523)).contains("WCH CH340");
        assertThat(KnownUsbDevices.describe(0x10C4, 0xEA60)).contains("Silicon Labs CP210x");
    }

    @Test
    void recognisesNativeUsbBoardsByVendor() {
        assertThat(KnownUsbDevices.describe(0x303A, 0x1001)).contains("Espressif USB");
        assertThat(KnownUsbDevices.describe(0x2E8A, 0x0005)).contains("Raspberry Pi Pico");
    }

    @Test
    void unknownDevicesAreNotDescribed() {
        assertThat(KnownUsbDevices.describe(0x046D, 0xC52B)).isEmpty();
        assertThat(KnownUsbDevices.describe(new SerialPortInfo(
                "COM1", "Communications Port", SerialPortInfo.NO_USB_ID, SerialPortInfo.NO_USB_ID))).isEmpty();
    }

    @Test
    void formatsUsbIdentifiers() {
        assertThat(new SerialPortInfo("COM3", "CH340", 0x1A86, 0x7523).usbId()).isEqualTo("1A86:7523");
    }
}
