package dev.mpytester.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WindowsPlatformTest {

    private static final Path HOME = Path.of("home", "jorge");

    @Test
    void usesLocalAppDataForApplicationData() {
        Path localAppData = Path.of("data", "Local");
        WindowsPlatform platform = new WindowsPlatform(
                Map.of("LOCALAPPDATA", localAppData.toString()), HOME, "Windows 11");

        assertThat(platform.applicationDataDirectory()).isEqualTo(localAppData.resolve("MicroPythonTester"));
    }

    @Test
    void fallsBackToUserHomeWhenLocalAppDataIsMissing() {
        WindowsPlatform platform = new WindowsPlatform(Map.of(), HOME, "Windows 11");

        assertThat(platform.applicationDataDirectory())
                .isEqualTo(HOME.resolve("AppData").resolve("Local").resolve("MicroPythonTester"));
    }

    @Test
    void venvInterpreterLivesInScriptsFolder() {
        WindowsPlatform platform = new WindowsPlatform(Map.of(), HOME, "Windows 11");

        assertThat(platform.venvPythonExecutable(Path.of("venv")))
                .isEqualTo(Path.of("venv", "Scripts", "python.exe"));
    }

    @Test
    void prefersThePyLauncher() {
        WindowsPlatform platform = new WindowsPlatform(Map.of(), HOME, "Windows 11");

        assertThat(platform.pythonLauncherCandidates().get(0)).containsExactly("py", "-3");
    }

    @Test
    void detectsWhetherItRunsOnWindows() {
        assertThat(new WindowsPlatform(Map.of(), HOME, "Windows 11").isCurrentOperatingSystem()).isTrue();
        assertThat(new WindowsPlatform(Map.of(), HOME, "Linux").isCurrentOperatingSystem()).isFalse();
    }

    @Test
    void appPathsAreDerivedFromTheDataDirectory() {
        AppPaths paths = new AppPaths(Path.of("data"));

        assertThat(paths.venvDirectory()).isEqualTo(Path.of("data", "venv"));
        assertThat(paths.firmwareCacheDirectory()).isEqualTo(Path.of("data", "firmware"));
    }
}
