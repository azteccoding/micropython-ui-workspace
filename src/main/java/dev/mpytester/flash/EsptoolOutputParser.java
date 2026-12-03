package dev.mpytester.flash;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts structured information from the console output of esptool. */
public final class EsptoolOutputParser {

    /** esptool 5.x prints {@code "Chip type:   ESP32-D0WD-V3 (revision v3.1)"}. */
    private static final Pattern CHIP_TYPE_V5 = Pattern.compile("(?m)^Chip type:\\s+(\\S.*?)\\s*$");
    /** esptool 4.x prints {@code "Chip is ESP32-D0WD-V3 (revision v3.1)"}. */
    private static final Pattern CHIP_TYPE_V4 = Pattern.compile("(?m)^Chip is\\s+(\\S.*?)\\s*$");
    private static final Pattern PERCENTAGE = Pattern.compile("(\\d{1,3}(?:\\.\\d+)?)\\s?%");

    private EsptoolOutputParser() {
    }

    /** Returns the chip description reported by {@code flash-id}, if any. */
    public static Optional<String> parseChipDescription(String output) {
        for (Pattern pattern : new Pattern[] {CHIP_TYPE_V5, CHIP_TYPE_V4}) {
            Matcher matcher = pattern.matcher(output);
            if (matcher.find()) {
                return Optional.of(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the progress (0.0 - 1.0) contained in a progress line such as
     * {@code "Writing at 0x0005a000 [=====>     ]  45.3% 294912/651264 bytes..."}.
     */
    public static OptionalDouble parseProgress(String line) {
        Matcher matcher = PERCENTAGE.matcher(line);
        if (!matcher.find()) {
            return OptionalDouble.empty();
        }
        double percent = Double.parseDouble(matcher.group(1));
        return percent > 100 ? OptionalDouble.empty() : OptionalDouble.of(percent / 100.0);
    }
}
