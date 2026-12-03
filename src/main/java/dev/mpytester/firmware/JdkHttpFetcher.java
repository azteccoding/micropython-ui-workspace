package dev.mpytester.firmware;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.DoubleConsumer;

/** {@link HttpFetcher} built on the JDK {@link HttpClient}. */
public final class JdkHttpFetcher implements HttpFetcher {

    private static final String USER_AGENT = "MicroPythonTester/0.1";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(5);
    private static final int BUFFER_SIZE = 16 * 1024;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Override
    public String getText(URI uri) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request(uri), BodyHandlers.ofString());
        requireOk(response, uri);
        return response.body();
    }

    @Override
    public void download(URI uri, Path target, DoubleConsumer progress) throws IOException, InterruptedException {
        HttpResponse<InputStream> response = client.send(request(uri), BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            requireOk(response, uri);
            long totalBytes = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            try (OutputStream out = Files.newOutputStream(target)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                long received = 0;
                int read;
                while ((read = body.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    received += read;
                    if (totalBytes > 0) {
                        progress.accept((double) received / totalBytes);
                    }
                }
            }
        }
    }

    private static HttpRequest request(URI uri) {
        return HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
    }

    private static void requireOk(HttpResponse<?> response, URI uri) throws IOException {
        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " for " + uri);
        }
    }
}
