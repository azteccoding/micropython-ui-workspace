package dev.mpytester.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LinuxPlatformTest {

    private static final Path HOME = Path.of("/home/jorge");

    @Test
    void usesXdgDataHomeForApplicationData() {
        LinuxPlatform platform = new LinuxPlatform(Map.of("XDG_DATA_HOME", "/data/xdg"), HOME, "Linux");

        assertThat(platform.applicationDataDirectory()).isEqualTo(Path.of("/data/xdg/micropython-tester"));
    }

    @Test
    void fallsBackToLocalShareWhenXdgDataHomeIsMissing() {
        LinuxPlatform platform = new LinuxPlatform(Map.of(), HOME, "Linux");

        assertThat(platform.applicationDataDirectory())
                .isEqualTo(Path.of("/home/jorge/.local/share/micropython-tester"));
    }

    @Test
    void venvInterpreterLivesInBinFolder() {
        LinuxPlatform platform = new LinuxPlatform(Map.of(), HOME, "Linux");

        assertThat(platform.venvPythonExecutable(Path.of("venv"))).isEqualTo(Path.of("venv", "bin", "python"));
    }

    @Test
    void prefersPython3() {
        LinuxPlatform platform = new LinuxPlatform(Map.of(), HOME, "Linux");

        assertThat(platform.pythonLauncherCandidates().get(0)).containsExactly("python3");
    }

    @Test
    void explainsHowToFixAMissingVenvModule() {
        assertThat(new LinuxPlatform(Map.of(), HOME, "Linux").venvFailureHint()).contains("python3-venv");
    }

    @Test
    void detectsWhetherItRunsOnLinux() {
        assertThat(new LinuxPlatform(Map.of(), HOME, "Linux").isCurrentOperatingSystem()).isTrue();
        assertThat(new LinuxPlatform(Map.of(), HOME, "Windows 11").isCurrentOperatingSystem()).isFalse();
    }

    @Test
    void appPathsAreDerivedFromTheDataDirectory() {
        AppPaths paths = new AppPaths(Path.of("data"));

        assertThat(paths.venvDirectory()).isEqualTo(Path.of("data", "venv"));
        assertThat(paths.firmwareCacheDirectory()).isEqualTo(Path.of("data", "firmware"));
    }
}
