package dev.mpytester.firmware;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;

/** Parses trimmed copies of the real pages stored under {@code src/test/resources}. */
class DownloadPageParserTest {

    private static final URI BOARD_PAGE = URI.create("https://micropython.org/download/ESP32_GENERIC/");

    private final DownloadPageParser parser = new DownloadPageParser();

    static String resource(String name) throws IOException {
        try (InputStream in = DownloadPageParserTest.class.getResourceAsStream(name)) {
            return new String(Objects.requireNonNull(in, name).readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void readsBoardCards() throws IOException {
        List<Board> boards = parser.parseBoards(resource("board-list.html"));

        assertThat(boards).containsExactly(
                new Board("ARDUINO_NANO_ESP32", "Nano ESP32", "Arduino"),
                new Board("ESP32_GENERIC", "ESP32 / WROOM", "Espressif"),
                new Board("ESP32_GENERIC_S3", "ESP32-S3", "Espressif"));
    }

    @Test
    void readsFirmwareImagesWithoutDuplicates() throws IOException {
        List<FirmwareImage> images = parser.parseFirmwareImages(resource("board-page.html"), BOARD_PAGE);

        assertThat(images).extracting(FirmwareImage::fileName).containsExactly(
                "ESP32_GENERIC-20260824-v1.29.0.bin",
                "ESP32_GENERIC-20260406-v1.28.0.bin",
                "ESP32_GENERIC-20261126-v1.30.0-preview.334.g6991212019.bin",
                "ESP32_GENERIC-SPIRAM-20260824-v1.29.0.bin");
    }

    @Test
    void resolvesAbsoluteDownloadUris() throws IOException {
        FirmwareImage latest = parser.parseFirmwareImages(resource("board-page.html"), BOARD_PAGE).get(0);

        assertThat(latest.downloadUri())
                .isEqualTo(URI.create("https://micropython.org/resources/firmware/ESP32_GENERIC-20260824-v1.29.0.bin"));
        assertThat(latest.label()).isEqualTo("v1.29.0 (2026-08-24)");
    }

    @Test
    void emptyPageYieldsNoResults() {
        assertThat(parser.parseBoards("<html></html>")).isEmpty();
        assertThat(parser.parseFirmwareImages("<html></html>", BOARD_PAGE)).isEmpty();
    }
}
