package dev.mpytester.firmware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import org.junit.jupiter.api.Test;

class MicroPythonOrgCatalogTest {

    private final FakeHttpFetcher http = new FakeHttpFetcher();
    private final MicroPythonOrgCatalog catalog = new MicroPythonOrgCatalog(http);

    @Test
    void listsBoardsFilteredByPort() throws Exception {
        http.serve("https://micropython.org/download/?port=esp8266",
                DownloadPageParserTest.resource("board-list.html"));

        assertThat(catalog.listBoards(BoardFamily.ESP8266)).hasSize(3);
        assertThat(http.requests).containsExactly(URI.create("https://micropython.org/download/?port=esp8266"));
    }

    @Test
    void listsFirmwareFromTheBoardPage() throws Exception {
        http.serve("https://micropython.org/download/ESP32_GENERIC/",
                DownloadPageParserTest.resource("board-page.html"));

        assertThat(catalog.listFirmwareImages(new Board("ESP32_GENERIC", "ESP32 / WROOM", "Espressif")))
                .hasSize(4);
    }

    @Test
    void propagatesNetworkErrors() {
        assertThatThrownBy(() -> catalog.listBoards(BoardFamily.ESP32)).isInstanceOf(IOException.class);
    }
}
