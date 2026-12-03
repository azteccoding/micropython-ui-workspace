package dev.mpytester.flash;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds esptool command lines (esptool 5.x syntax).
 *
 * <p>esptool is always started as {@code python -m esptool} with the interpreter of the
 * application's virtual environment, so it never depends on the user's PATH.
 */
public final class EsptoolCommands {

    /** Fast baud rate recommended by the MicroPython installation instructions. */
    public static final int DEFAULT_FLASH_BAUD = 460_800;

    private final Path pythonExecutable;

    public EsptoolCommands(Path pythonExecutable) {
        this.pythonExecutable = pythonExecutable;
    }

    /** {@code flash-id} connects to the bootloader and prints, among others, the chip type. */
    public List<String> detectChip(String port) {
        List<String> command = base(port);
        command.add("flash-id");
        return command;
    }

    public List<String> eraseFlash(String port, ChipFamily chip) {
        List<String> command = base(port);
        command.addAll(List.of("--chip", chip.esptoolName(), "erase-flash"));
        return command;
    }

    public List<String> writeFlash(String port, ChipFamily chip, Path firmware, int baudRate) {
        List<String> command = base(port);
        command.addAll(List.of("--chip", chip.esptoolName(), "--baud", Integer.toString(baudRate), "write-flash"));
        if (chip == ChipFamily.ESP8266) {
            // Recommended by the MicroPython ESP8266 tutorial: lets esptool patch the image header.
            command.addAll(List.of("--flash-size", "detect"));
        }
        command.add(String.format("0x%x", chip.firmwareOffset()));
        command.add(firmware.toString());
        return command;
    }

    private List<String> base(String port) {
        List<String> command = new ArrayList<>();
        command.addAll(List.of(pythonExecutable.toString(), "-m", "esptool", "--port", port));
        return command;
    }
}
