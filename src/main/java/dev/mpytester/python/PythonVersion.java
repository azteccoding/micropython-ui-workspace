package dev.mpytester.python;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A Python interpreter version such as {@code 3.12.4}. */
public record PythonVersion(int major, int minor, int patch) implements Comparable<PythonVersion> {

    private static final Pattern VERSION_OUTPUT = Pattern.compile("Python (\\d+)\\.(\\d+)(?:\\.(\\d+))?");

    /**
     * Parses the output of {@code python --version}.
     *
     * @return the version, or empty when the text is not a Python version banner (this is how
     *         the Microsoft Store placeholder {@code python.exe} is told apart from a real one)
     */
    public static Optional<PythonVersion> parse(String versionOutput) {
        if (versionOutput == null) {
            return Optional.empty();
        }
        Matcher matcher = VERSION_OUTPUT.matcher(versionOutput);
        if (!matcher.find()) {
            return Optional.empty();
        }
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        return Optional.of(new PythonVersion(
                Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)), patch));
    }

    public boolean isAtLeast(PythonVersion other) {
        return compareTo(other) >= 0;
    }

    @Override
    public int compareTo(PythonVersion other) {
        if (major != other.major) {
            return Integer.compare(major, other.major);
        }
        if (minor != other.minor) {
            return Integer.compare(minor, other.minor);
        }
        return Integer.compare(patch, other.patch);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
