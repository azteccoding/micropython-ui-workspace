package dev.mpytester.board;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normalises what the user typed in the "install library on the board" field into a package
 * specification understood by {@code mip}, MicroPython's package manager.
 *
 * <p>{@code mip} already accepts library names from micropython-lib ({@code umqtt.simple}),
 * {@code github:owner/repo[@branch]} references and direct URLs. The only convenience added
 * here is accepting the address of a GitHub repository copied from the browser.
 */
public final class MipPackageSpec {

    private static final Pattern GITHUB_REPOSITORY = Pattern.compile(
            "^https?://github\\.com/(?<owner>[\\w.-]+)/(?<repo>[\\w.-]+?)(?:\\.git)?(?:/tree/(?<ref>[\\w./-]+?))?/?$");

    private MipPackageSpec() {
    }

    /**
     * @throws IllegalArgumentException if the input is empty, has spaces or looks like an option
     */
    public static String normalize(String input) {
        String spec = input.trim();
        if (spec.isEmpty()) {
            throw new IllegalArgumentException("No library was given");
        }
        if (spec.startsWith("-") || spec.matches(".*\\s.*")) {
            throw new IllegalArgumentException("Not a valid library name: " + spec);
        }
        Matcher matcher = GITHUB_REPOSITORY.matcher(spec);
        if (!matcher.matches()) {
            return spec;
        }
        String reference = "github:" + matcher.group("owner") + "/" + matcher.group("repo");
        return matcher.group("ref") == null ? reference : reference + "@" + matcher.group("ref");
    }
}
