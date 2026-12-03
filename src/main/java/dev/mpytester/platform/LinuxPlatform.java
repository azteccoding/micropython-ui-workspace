package dev.mpytester.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** {@link HostPlatform} implementation for Linux, tested on Ubuntu. */
public final class LinuxPlatform implements HostPlatform {

    private static final String APPLICATION_FOLDER = "micropython-tester";

    private final Map<String, String> environment;
    private final Path userHome;
    private final String osName;

    /** Creates a platform bound to the real process environment. */
    public LinuxPlatform() {
        this(System.getenv(), Path.of(System.getProperty("user.home")), System.getProperty("os.name"));
    }

    /** Constructor for tests: every input coming from the outside world is injected. */
    public LinuxPlatform(Map<String, String> environment, Path userHome, String osName) {
        this.environment = Map.copyOf(environment);
        this.userHome = Objects.requireNonNull(userHome);
        this.osName = Objects.requireNonNullElse(osName, "");
    }

    @Override
    public String displayName() {
        return "Linux";
    }

    @Override
    public boolean isCurrentOperatingSystem() {
        return osName.toLowerCase(Locale.ROOT).contains("linux");
    }

    /** Debian and Ubuntu only ship {@code python3}; a bare {@code python} is optional. */
    @Override
    public List<List<String>> pythonLauncherCandidates() {
        return List.of(List.of("python3"), List.of("python"));
    }

    @Override
    public Path venvPythonExecutable(Path venvDirectory) {
        return venvDirectory.resolve("bin").resolve("python");
    }

    /**
     * Follows the XDG Base Directory specification: {@code $XDG_DATA_HOME} when it is set,
     * {@code ~/.local/share} otherwise.
     */
    @Override
    public Path applicationDataDirectory() {
        String dataHome = environment.get("XDG_DATA_HOME");
        Path base = (dataHome == null || dataHome.isBlank())
                ? userHome.resolve(".local").resolve("share")
                : Path.of(dataHome);
        return base.resolve(APPLICATION_FOLDER);
    }

    /** Debian and Ubuntu split the {@code venv} module into a separate package. */
    @Override
    public String venvFailureHint() {
        return "On Ubuntu or Debian, install the venv module with: sudo apt install python3-venv";
    }
}
