package dev.mpytester.testsupport;

import dev.mpytester.platform.HostPlatform;
import java.nio.file.Path;
import java.util.List;

/** {@link HostPlatform} test double rooted in a temporary directory. */
public record FakePlatform(Path dataDirectory) implements HostPlatform {

    @Override
    public String displayName() {
        return "Fake";
    }

    @Override
    public boolean isCurrentOperatingSystem() {
        return true;
    }

    @Override
    public List<List<String>> pythonLauncherCandidates() {
        return List.of(List.of("py", "-3"), List.of("python"));
    }

    @Override
    public Path venvPythonExecutable(Path venvDirectory) {
        return venvDirectory.resolve("Scripts").resolve("python.exe");
    }

    @Override
    public Path applicationDataDirectory() {
        return dataDirectory;
    }
}
