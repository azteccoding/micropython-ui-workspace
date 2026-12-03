package dev.mpytester.firmware;

import java.io.IOException;
import java.net.URI;
import java.util.List;

/** {@link FirmwareCatalog} that reads <a href="https://micropython.org/download/">micropython.org</a>. */
public final class MicroPythonOrgCatalog implements FirmwareCatalog {

    public static final URI DOWNLOAD_PAGE = URI.create("https://micropython.org/download/");

    private final HttpFetcher http;
    private final DownloadPageParser parser;
    private final URI downloadPage;

    public MicroPythonOrgCatalog(HttpFetcher http) {
        this(http, new DownloadPageParser(), DOWNLOAD_PAGE);
    }

    MicroPythonOrgCatalog(HttpFetcher http, DownloadPageParser parser, URI downloadPage) {
        this.http = http;
        this.parser = parser;
        this.downloadPage = downloadPage;
    }

    @Override
    public List<Board> listBoards(BoardFamily family) throws IOException, InterruptedException {
        URI uri = downloadPage.resolve("?port=" + family.portQueryValue());
        return parser.parseBoards(http.getText(uri));
    }

    @Override
    public List<FirmwareImage> listFirmwareImages(Board board) throws IOException, InterruptedException {
        URI uri = downloadPage.resolve(board.id() + "/");
        return parser.parseFirmwareImages(http.getText(uri), uri);
    }
}
