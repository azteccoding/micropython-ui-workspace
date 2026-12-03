package dev.mpytester.firmware;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.function.DoubleConsumer;

/** Minimal HTTP client abstraction, so that catalog and download logic can be tested offline. */
public interface HttpFetcher {

    /** Downloads a text resource. */
    String getText(URI uri) throws IOException, InterruptedException;

    /**
     * Downloads a binary resource into a file, replacing it if it already exists.
     *
     * @param progress receives the downloaded fraction (0.0 - 1.0) when the size is known
     */
    void download(URI uri, Path target, DoubleConsumer progress) throws IOException, InterruptedException;
}
