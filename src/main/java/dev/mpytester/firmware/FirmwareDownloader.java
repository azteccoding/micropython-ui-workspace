package dev.mpytester.firmware;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.DoubleConsumer;

/** Downloads firmware images into a local cache folder. */
public final class FirmwareDownloader {

    private final HttpFetcher http;
    private final Path cacheDirectory;

    public FirmwareDownloader(HttpFetcher http, Path cacheDirectory) {
        this.http = http;
        this.cacheDirectory = cacheDirectory;
    }

    public Path cacheDirectory() {
        return cacheDirectory;
    }

    /**
     * Returns the local copy of an image, downloading it first when it is not cached yet.
     * The download goes to a temporary file that is renamed at the end, so an interrupted
     * download never leaves a truncated image behind.
     */
    public Path fetch(FirmwareImage image, DoubleConsumer progress) throws IOException, InterruptedException {
        Path target = cacheDirectory.resolve(image.fileName());
        if (Files.isRegularFile(target) && Files.size(target) > 0) {
            progress.accept(1.0);
            return target;
        }
        Files.createDirectories(cacheDirectory);
        Path partial = cacheDirectory.resolve(image.fileName() + ".part");
        try {
            http.download(image.downloadUri(), partial, progress);
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
        return target;
    }
}
