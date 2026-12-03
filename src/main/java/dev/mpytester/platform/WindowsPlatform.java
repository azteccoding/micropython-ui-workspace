package dev.mpytester.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** {@link HostPlatform} implementation for Microsoft Windows. */
public final class WindowsPlatform implements HostPlatform {

    private static final String APPLICATION_FOLDER = "MicroPythonTester";

    private final Map<String, String> environment;
    private final Path userHome;
    private final String osName;

    /** Creates a platform bound to the real process environment. */
    public WindowsPlatform() {
        this(System.getenv(), Path.of(System.getProperty("user.home")), System.getProperty("os.name"));
    }

    /** Constructor for tests: every input coming from the outside world is injected. */
    public WindowsPlatform(Map<String, String> environment, Path userHome, String osName) {
        this.environment = Map.copyOf(environment);
        this.userHome = Objects.requireNonNull(userHome);
        this.osName = Objects.requireNonNullElse(osName, "");
    }

    @Override
    public String displayName() {
        return "Windows";
    }

    @Override
    public boolean isCurrentOperatingSystem() {
        return osName.toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * {@code py} is the official Python launcher installed by python.org; it is preferred because
     * a bare {@code python} may resolve to the Microsoft Store stub that only opens the store.
     */
    @Override
    public List<List<String>> pythonLauncherCandidates() {
        return List.of(List.of("py", "-3"), List.of("python"), List.of("python3"));
    }

    @Override
    public Path venvPythonExecutable(Path venvDirectory) {
        return venvDirectory.resolve("Scripts").resolve("python.exe");
    }

    @Override
    public Path applicationDataDirectory() {
        String localAppData = environment.get("LOCALAPPDATA");
        Path base = (localAppData == null || localAppData.isBlank())
                ? userHome.resolve("AppData").resolve("Local")
                : Path.of(localAppData);
        return base.resolve(APPLICATION_FOLDER);
    }
}
