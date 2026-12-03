package dev.mpytester.firmware;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/**
 * Parses the HTML of <a href="https://micropython.org/download/">micropython.org/download</a>.
 *
 * <p>The site offers no JSON API, so the parser relies on two stable traits of its markup:
 * board cards are {@code <a class="board-card" href="BOARD_ID">} elements and firmware files
 * are plain links to {@code /resources/firmware/<file name>}.
 */
public final class DownloadPageParser {

    private static final String FIRMWARE_PATH = "/resources/firmware/";

    /** Extracts the boards of a board listing page. */
    public List<Board> parseBoards(String html) {
        Document document = Jsoup.parse(html);
        List<Board> boards = new ArrayList<>();
        for (Element card : document.select("a.board-card[href]")) {
            String id = card.attr("href").replace("/", "").trim();
            if (id.isEmpty()) {
                continue;
            }
            String product = textOf(card, ".board-product");
            String vendor = textOf(card, ".board-vendor");
            boards.add(new Board(id, product.isEmpty() ? id : product, vendor));
        }
        return boards;
    }

    /**
     * Extracts the {@code .bin} firmware images of a board page, in page order (newest first).
     * Each release is linked more than once on the page, so duplicates are removed.
     *
     * @param pageUri location of the page, used to resolve relative links
     */
    public List<FirmwareImage> parseFirmwareImages(String html, URI pageUri) {
        Document document = Jsoup.parse(html, pageUri.toString());
        Map<String, FirmwareImage> imagesByFileName = new LinkedHashMap<>();
        for (Element link : document.select("a[href$=.bin]")) {
            String url = link.absUrl("href");
            int pathStart = url.indexOf(FIRMWARE_PATH);
            if (pathStart < 0) {
                continue;
            }
            String fileName = url.substring(pathStart + FIRMWARE_PATH.length());
            FirmwareFileName.parse(fileName).ifPresent(details ->
                    imagesByFileName.putIfAbsent(fileName, new FirmwareImage(fileName, details, URI.create(url))));
        }
        return List.copyOf(imagesByFileName.values());
    }

    private static String textOf(Element parent, String cssQuery) {
        Element element = parent.selectFirst(cssQuery);
        return element == null ? "" : element.text().trim();
    }
}
