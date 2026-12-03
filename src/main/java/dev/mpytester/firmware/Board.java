package dev.mpytester.firmware;

/**
 * A board listed on the MicroPython download page.
 *
 * @param id      identifier used in URLs and firmware file names, e.g. {@code ESP32_GENERIC}
 * @param product product name, e.g. {@code "ESP32 / WROOM"}
 * @param vendor  manufacturer, e.g. {@code "Espressif"}
 */
public record Board(String id, String product, String vendor) {

    @Override
    public String toString() {
        return vendor.isBlank() ? product : vendor + " - " + product;
    }
}
