package dev.mpytester.flash;

import java.util.Locale;
import java.util.Optional;

/**
 * Espressif chip families supported by MicroPython, with the flash offset at which the
 * MicroPython firmware image must be written.
 *
 * <p>The offsets come from the "Installation instructions" of each board page on
 * <a href="https://micropython.org/download/">micropython.org/download</a>.
 */
public enum ChipFamily {
    ESP8266("ESP8266", "esp8266", 0x0),
    ESP32("ESP32", "esp32", 0x1000),
    ESP32_S2("ESP32-S2", "esp32s2", 0x1000),
    ESP32_S3("ESP32-S3", "esp32s3", 0x0),
    ESP32_C2("ESP32-C2", "esp32c2", 0x0),
    ESP32_C3("ESP32-C3", "esp32c3", 0x0),
    ESP32_C5("ESP32-C5", "esp32c5", 0x2000),
    ESP32_C6("ESP32-C6", "esp32c6", 0x0),
    ESP32_H2("ESP32-H2", "esp32h2", 0x0),
    ESP32_P4("ESP32-P4", "esp32p4", 0x2000);

    private final String displayName;
    private final String esptoolName;
    private final int firmwareOffset;

    ChipFamily(String displayName, String esptoolName, int firmwareOffset) {
        this.displayName = displayName;
        this.esptoolName = esptoolName;
        this.firmwareOffset = firmwareOffset;
    }

    public String displayName() {
        return displayName;
    }

    /** Value accepted by the {@code --chip} option of esptool. */
    public String esptoolName() {
        return esptoolName;
    }

    /** Flash address where the MicroPython image starts. */
    public int firmwareOffset() {
        return firmwareOffset;
    }

    /**
     * Maps a chip description printed by esptool (for example {@code "ESP32-D0WD-V3 (revision
     * v3.1)"}, {@code "ESP8266EX"} or {@code "ESP32-S3 (QFN56)"}) to its family.
     */
    public static Optional<ChipFamily> fromChipDescription(String description) {
        if (description == null) {
            return Optional.empty();
        }
        String normalized = description.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (normalized.startsWith("ESP8266") || normalized.startsWith("ESP8285")) {
            return Optional.of(ESP8266);
        }
        if (!normalized.startsWith("ESP32")) {
            return Optional.empty();
        }
        // Variants are identified by a letter+digit suffix (S3, C6...). A longer number such as
        // C61 is a different, unsupported chip and must not be mistaken for C6.
        for (ChipFamily family : values()) {
            String key = family.esptoolName.toUpperCase(Locale.ROOT);
            if (family != ESP32 && family != ESP8266 && normalized.startsWith(key)) {
                boolean longerNumber = normalized.length() > key.length()
                        && Character.isDigit(normalized.charAt(key.length()));
                return longerNumber ? Optional.empty() : Optional.of(family);
            }
        }
        // Classic ESP32 names continue with the package (ESP32-D0WD, ESP32-PICO, ESP32-U4WDH...).
        boolean unknownVariant = normalized.matches("ESP32[A-Z]\\d.*") && !normalized.matches("ESP32[DU]\\d.*");
        return unknownVariant ? Optional.empty() : Optional.of(ESP32);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
