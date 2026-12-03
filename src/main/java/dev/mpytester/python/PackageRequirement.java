package dev.mpytester.python;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what the user typed in the "install package" field into arguments for {@code pip install}.
 *
 * <p>Accepted inputs are regular requirement specifiers ({@code mpremote}, {@code rshell==0.0.36},
 * several of them separated by spaces) and links to GitHub repositories, which are rewritten
 * to the repository's source archive so that pip can install them without needing git.
 */
public final class PackageRequirement {

    /** {@code https://github.com/owner/repo}, optionally followed by {@code .git} or {@code /tree/<branch>}. */
    private static final Pattern GITHUB_REPOSITORY = Pattern.compile(
            "^https?://github\\.com/(?<owner>[\\w.-]+)/(?<repo>[\\w.-]+?)(?:\\.git)?(?:/tree/(?<ref>[\\w./-]+?))?/?$");

    private PackageRequirement() {
    }

    /**
     * Converts user input into pip arguments.
     *
     * @throws IllegalArgumentException if the input is empty or contains command line options
     */
    public static List<String> toPipArguments(String input) {
        List<String> arguments = new ArrayList<>();
        for (String token : input.trim().split("\\s+")) {
            if (token.isEmpty()) {
                continue;
            }
            if (token.startsWith("-")) {
                // Options such as "-r file" or "--index-url" would change what pip does.
                throw new IllegalArgumentException("Options are not allowed: " + token);
            }
            arguments.add(rewriteGitHubLink(token));
        }
        if (arguments.isEmpty()) {
            throw new IllegalArgumentException("No package was given");
        }
        return arguments;
    }

    /** {@code https://github.com/o/r} becomes {@code https://github.com/o/r/archive/HEAD.zip}. */
    private static String rewriteGitHubLink(String token) {
        Matcher matcher = GITHUB_REPOSITORY.matcher(token);
        if (!matcher.matches()) {
            return token;
        }
        String ref = matcher.group("ref") == null ? "HEAD" : matcher.group("ref");
        return "https://github.com/" + matcher.group("owner") + "/" + matcher.group("repo")
                + "/archive/" + ref + ".zip";
    }
}
