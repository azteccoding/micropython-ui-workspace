package dev.mpytester.firmware;

import java.net.URI;

/**
 * A downloadable firmware image.
 *
 * @param fileName    file name on the server, e.g. {@code ESP32_GENERIC-20260824-v1.29.0.bin}
 * @param details     information decoded from the file name
 * @param downloadUri absolute location of the image
 */
public record FirmwareImage(String fileName, FirmwareFileName details, URI downloadUri) {

    /** Label shown in selection lists, e.g. {@code "v1.29.0 (2026-08-24) SPIRAM"}. */
    public String label() {
        String base = details.version() + " (" + details.buildDate() + ")";
        return details.variant().isEmpty() ? base : base + " " + details.variant();
    }

    @Override
    public String toString() {
        return label();
    }
}
