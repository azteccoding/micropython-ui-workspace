package dev.mpytester.serial;

import java.util.Map;
import java.util.Optional;

/**
 * USB identifiers of the serial adapters and native USB ports commonly found on MicroPython
 * boards. Used to recognise a freshly plugged board and to show a friendly name for it.
 */
public final class KnownUsbDevices {

    private static final int VENDOR_ESPRESSIF = 0x303A;
    private static final int VENDOR_RASPBERRY_PI = 0x2E8A;
    private static final int VENDOR_MICROPYTHON = 0xF055;

    /** Exact VID:PID matches for USB-to-UART bridge chips. */
    private static final Map<Long, String> BRIDGES = Map.ofEntries(
            Map.entry(key(0x10C4, 0xEA60), "Silicon Labs CP210x"),
            Map.entry(key(0x10C4, 0xEA70), "Silicon Labs CP2105"),
            Map.entry(key(0x1A86, 0x7523), "WCH CH340"),
            Map.entry(key(0x1A86, 0x5523), "WCH CH341"),
            Map.entry(key(0x1A86, 0x55D4), "WCH CH9102"),
            Map.entry(key(0x1A86, 0x55D3), "WCH CH343"),
            Map.entry(key(0x0403, 0x6001), "FTDI FT232R"),
            Map.entry(key(0x0403, 0x6010), "FTDI FT2232"),
            Map.entry(key(0x0403, 0x6015), "FTDI FT231X"),
            Map.entry(key(0x067B, 0x2303), "Prolific PL2303"));

    private KnownUsbDevices() {
    }

    /**
     * Returns a friendly name when the USB identifiers belong to a device that is likely to be
     * a MicroPython board, or empty for unrelated serial devices.
     */
    public static Optional<String> describe(int vendorId, int productId) {
        if (vendorId == VENDOR_ESPRESSIF) {
            return Optional.of("Espressif USB");
        }
        if (vendorId == VENDOR_RASPBERRY_PI) {
            return Optional.of("Raspberry Pi Pico");
        }
        if (vendorId == VENDOR_MICROPYTHON) {
            return Optional.of("MicroPython USB");
        }
        return Optional.ofNullable(BRIDGES.get(key(vendorId, productId)));
    }

    /** Convenience overload for a scanned port. */
    public static Optional<String> describe(SerialPortInfo port) {
        return port.isUsb() ? describe(port.vendorId(), port.productId()) : Optional.empty();
    }

    private static long key(int vendorId, int productId) {
        return ((long) vendorId << 16) | productId;
    }
}
