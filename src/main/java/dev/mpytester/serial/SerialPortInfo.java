package dev.mpytester.serial;

/**
 * Snapshot of a serial port known to the operating system.
 *
 * @param systemName  identifier used to open the port: {@code COM3} on Windows,
 *                    {@code /dev/ttyUSB0} on Linux
 * @param description description reported by the driver, e.g. {@code "USB-SERIAL CH340 (COM3)"}
 * @param vendorId    USB vendor id, or {@link #NO_USB_ID} for non-USB ports
 * @param productId   USB product id, or {@link #NO_USB_ID} for non-USB ports
 */
public record SerialPortInfo(String systemName, String description, int vendorId, int productId) {

    public static final int NO_USB_ID = -1;

    /** Whether the port belongs to a USB device (as opposed to a legacy or Bluetooth port). */
    public boolean isUsb() {
        return vendorId != NO_USB_ID && productId != NO_USB_ID;
    }

    /** USB identifier in the conventional {@code VID:PID} hexadecimal notation. */
    public String usbId() {
        return isUsb() ? String.format("%04X:%04X", vendorId, productId) : "";
    }
}
