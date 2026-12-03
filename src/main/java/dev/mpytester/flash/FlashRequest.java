package dev.mpytester.flash;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Everything needed to flash a firmware image.
 *
 * @param port       serial port of the board, e.g. {@code COM3}
 * @param firmware   {@code .bin} image to write
 * @param chip       chip family, or empty to let esptool detect it
 * @param eraseFirst whether the whole flash is erased before writing (recommended the first
 *                   time MicroPython is installed on a board)
 * @param baudRate   serial speed used while writing
 */
public record FlashRequest(String port, Path firmware, Optional<ChipFamily> chip, boolean eraseFirst, int baudRate) {

    public FlashRequest {
        Objects.requireNonNull(port);
        Objects.requireNonNull(firmware);
        Objects.requireNonNull(chip);
    }
}
