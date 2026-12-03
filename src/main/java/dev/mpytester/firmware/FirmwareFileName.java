package dev.mpytester.firmware;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The information encoded in an official MicroPython firmware file name:
 * {@code BOARD[-VARIANT]-YYYYMMDD-vX.Y.Z[-preview.N.gHASH].bin}.
 *
 * @param boardId   board identifier, e.g. {@code ESP32_GENERIC}
 * @param variant   build variant such as {@code SPIRAM}; empty for the default build
 * @param buildDate date the image was built
 * @param version   version label, e.g. {@code v1.29.0} or {@code v1.30.0-preview.334.g6991212019}
 */
public record FirmwareFileName(String boardId, String variant, LocalDate buildDate, String version) {

    private static final Pattern PATTERN = Pattern.compile(
            "^(?<board>[A-Z0-9_]+)"
            + "(?:-(?<variant>[A-Z0-9_]+))?"
            + "-(?<date>\\d{8})"
            + "-(?<version>v\\d+\\.\\d+(?:\\.\\d+)?(?:-preview\\.[0-9a-z.]+)?)"
            + "\\.bin$");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    /** Parses a file name; returns empty when it does not follow the official naming scheme. */
    public static Optional<FirmwareFileName> parse(String fileName) {
        Matcher matcher = PATTERN.matcher(fileName);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        try {
            String variant = matcher.group("variant") == null ? "" : matcher.group("variant");
            LocalDate date = LocalDate.parse(matcher.group("date"), DATE_FORMAT);
            return Optional.of(new FirmwareFileName(matcher.group("board"), variant, date, matcher.group("version")));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /** Preview (nightly) builds carry a {@code -preview} suffix in their version. */
    public boolean isPreview() {
        return version.contains("-preview");
    }
}
