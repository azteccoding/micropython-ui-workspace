package dev.mpytester.firmware;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFirmwareFolderTest {

    @TempDir
    Path folder;

    @Test
    void listsOnlyBinFilesSortedByName() throws Exception {
        Files.createFile(folder.resolve("ESP32_GENERIC-20260824-v1.29.0.bin"));
        Files.createFile(folder.resolve("ESP32_GENERIC-20260406-v1.28.0.BIN"));
        Files.createFile(folder.resolve("notes.txt"));
        Files.createDirectory(folder.resolve("subfolder.bin"));

        assertThat(LocalFirmwareFolder.listImages(folder))
                .extracting(path -> path.getFileName().toString())
                .containsExactly("ESP32_GENERIC-20260406-v1.28.0.BIN", "ESP32_GENERIC-20260824-v1.29.0.bin");
    }
}
