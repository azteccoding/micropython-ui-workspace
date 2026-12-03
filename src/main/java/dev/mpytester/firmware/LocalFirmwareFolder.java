package dev.mpytester.firmware;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Lists the firmware images stored in a folder chosen by the user. */
public final class LocalFirmwareFolder {

    private LocalFirmwareFolder() {
    }

    /** Returns the {@code .bin} files directly inside the folder, sorted by name (newest last). */
    public static List<Path> listImages(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".bin"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
        }
    }
}
