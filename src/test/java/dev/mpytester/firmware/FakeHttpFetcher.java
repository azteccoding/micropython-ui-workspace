package dev.mpytester.firmware;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleConsumer;

/** {@link HttpFetcher} test double serving canned content and recording the requested URIs. */
final class FakeHttpFetcher implements HttpFetcher {

    private final Map<URI, String> pages = new HashMap<>();
    final List<URI> requests = new ArrayList<>();
    boolean failDownloads;

    void serve(String uri, String content) {
        pages.put(URI.create(uri), content);
    }

    @Override
    public String getText(URI uri) throws IOException {
        requests.add(uri);
        String page = pages.get(uri);
        if (page == null) {
            throw new IOException("HTTP 404 for " + uri);
        }
        return page;
    }

    @Override
    public void download(URI uri, Path target, DoubleConsumer progress) throws IOException {
        requests.add(uri);
        Files.writeString(target, "partial");
        if (failDownloads) {
            throw new IOException("connection reset");
        }
        Files.writeString(target, "firmware from " + uri);
        progress.accept(1.0);
    }
}
