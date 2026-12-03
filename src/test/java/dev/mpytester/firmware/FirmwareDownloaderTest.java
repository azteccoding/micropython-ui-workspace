package dev.mpytester.firmware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FirmwareDownloaderTest {

    private static final String FILE_NAME = "ESP32_GENERIC-20260824-v1.29.0.bin";
    private static final FirmwareImage IMAGE = new FirmwareImage(
            FILE_NAME,
            FirmwareFileName.parse(FILE_NAME).orElseThrow(),
            URI.create("https://micropython.org/resources/firmware/" + FILE_NAME));

    @TempDir
    Path directory;

    private final FakeHttpFetcher http = new FakeHttpFetcher();

    @Test
    void downloadsIntoTheCacheFolder() throws Exception {
        Path cache = directory.resolve("cache"); // does not exist yet: it must be created
        List<Double> progress = new ArrayList<>();

        Path file = new FirmwareDownloader(http, cache).fetch(IMAGE, progress::add);

        assertThat(file).isEqualTo(cache.resolve(FILE_NAME)).hasContent("firmware from " + IMAGE.downloadUri());
        assertThat(progress).endsWith(1.0);
        assertThat(cache.resolve(FILE_NAME + ".part")).doesNotExist();
    }

    @Test
    void reusesAnImageThatIsAlreadyCached() throws Exception {
        Files.writeString(directory.resolve(FILE_NAME), "cached");

        Path file = new FirmwareDownloader(http, directory).fetch(IMAGE, fraction -> { });

        assertThat(file).hasContent("cached");
        assertThat(http.requests).isEmpty();
    }

    @Test
    void aFailedDownloadLeavesNoFileBehind() {
        http.failDownloads = true;

        assertThatThrownBy(() -> new FirmwareDownloader(http, directory).fetch(IMAGE, fraction -> { }))
                .isInstanceOf(IOException.class);
        assertThat(directory).isEmptyDirectory();
    }
}
