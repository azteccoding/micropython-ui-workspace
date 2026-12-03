package dev.mpytester.flash;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EsptoolCommandsTest {

    private static final Path PYTHON = Path.of("venv", "Scripts", "python.exe");
    private static final Path FIRMWARE = Path.of("firmware.bin");

    private final EsptoolCommands commands = new EsptoolCommands(PYTHON);

    @Test
    void detectChipUsesFlashId() {
        assertThat(commands.detectChip("COM3"))
                .containsExactly(PYTHON.toString(), "-m", "esptool", "--port", "COM3", "flash-id");
    }

    @Test
    void eraseFlashNamesTheChip() {
        assertThat(commands.eraseFlash("COM3", ChipFamily.ESP32_S3))
                .containsExactly(PYTHON.toString(), "-m", "esptool", "--port", "COM3",
                        "--chip", "esp32s3", "erase-flash");
    }

    @Test
    void writeFlashUsesTheOffsetOfTheChip() {
        assertThat(commands.writeFlash("COM3", ChipFamily.ESP32, FIRMWARE, 460_800))
                .containsExactly(PYTHON.toString(), "-m", "esptool", "--port", "COM3",
                        "--chip", "esp32", "--baud", "460800", "write-flash", "0x1000", "firmware.bin");
    }

    @Test
    void writeFlashForEsp8266DetectsTheFlashSize() {
        assertThat(commands.writeFlash("COM4", ChipFamily.ESP8266, FIRMWARE, 115_200))
                .containsExactly(PYTHON.toString(), "-m", "esptool", "--port", "COM4",
                        "--chip", "esp8266", "--baud", "115200", "write-flash",
                        "--flash-size", "detect", "0x0", "firmware.bin");
    }
}
