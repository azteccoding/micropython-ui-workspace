package dev.mpytester.board;

import java.util.ArrayList;
import java.util.List;

/** Parses the output of {@code list_files.py} (see the resources folder). */
public final class BoardFileListingParser {

    private static final String LINE_PREFIX = "MPT|";
    private static final int FIELD_COUNT = 4;

    private BoardFileListingParser() {
    }

    /**
     * Extracts the entries of a listing, ignoring every line that is not part of it
     * (boot messages, warnings printed by mpremote...).
     */
    public static List<BoardFile> parse(String output) {
        List<BoardFile> files = new ArrayList<>();
        for (String line : output.lines().toList()) {
            // The path is the last field, so a limit keeps any '|' it may contain.
            String[] fields = line.strip().split("\\|", FIELD_COUNT);
            if (!line.strip().startsWith(LINE_PREFIX) || fields.length != FIELD_COUNT) {
                continue;
            }
            try {
                files.add(new BoardFile(fields[3], "D".equals(fields[1]), Long.parseLong(fields[2])));
            } catch (NumberFormatException e) {
                // A corrupted line (serial noise): skip it rather than fail the whole listing.
            }
        }
        return files;
    }
}
