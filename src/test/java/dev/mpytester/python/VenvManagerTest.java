package dev.mpytester.python;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.testsupport.FakePlatform;
import dev.mpytester.testsupport.FakeProcessRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VenvManagerTest {

    @TempDir
    Path dataDirectory;

    private FakePlatform platform;
    private Path venvDirectory;
    private Path venvPython;
    private final List<String> log = new ArrayList<>();

    @BeforeEach
    void setUp() {
        platform = new FakePlatform(dataDirectory);
        venvDirectory = dataDirectory.resolve("venv");
        venvPython = platform.venvPythonExecutable(venvDirectory);
    }

    private VenvManager managerWith(FakeProcessRunner runner) {
        return new VenvManager(platform, new PythonLocator(platform, runner), runner, venvDirectory);
    }

    /** Simulates {@code python -m venv} by creating the interpreter file it would produce. */
    private void createVenvOnDisk() throws IOException {
        Files.createDirectories(venvPython.getParent());
        Files.createFile(venvPython);
    }

    @Test
    void createsTheEnvironmentAndInstallsTheToolsOnFirstRun() throws Exception {
        FakeProcessRunner runner = new FakeProcessRunner(command -> {
            String line = String.join(" ", command);
            if (line.endsWith("--version")) {
                return new ProcessResult(0, "Python 3.12.4");
            }
            if (line.contains("-m venv")) {
                createVenvOnDisk();
                return new ProcessResult(0, "");
            }
            if (line.contains("pip show")) {
                return new ProcessResult(1, "WARNING: Package(s) not found: esptool");
            }
            return new ProcessResult(0, "Successfully installed esptool");
        });

        VirtualEnvironment environment = managerWith(runner).ensureReady(log::add);

        assertThat(environment.pythonExecutable()).isEqualTo(venvPython);
        assertThat(runner.commandLines()).containsExactly(
                "py -3 --version",
                "py -3 -m venv " + venvDirectory,
                venvPython + " -m pip show --quiet esptool",
                venvPython + " -m pip install --disable-pip-version-check --upgrade esptool",
                venvPython + " -m pip show --quiet mpremote",
                venvPython + " -m pip install --disable-pip-version-check --upgrade mpremote");
        assertThat(log).contains("Successfully installed esptool");
    }

    @Test
    void doesNothingWhenTheEnvironmentIsAlreadyComplete() throws Exception {
        createVenvOnDisk();
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        managerWith(runner).ensureReady(log::add);

        // Only the package checks run: no Python lookup, no venv creation, no installation.
        assertThat(runner.commandLines()).containsExactly(
                venvPython + " -m pip show --quiet esptool",
                venvPython + " -m pip show --quiet mpremote");
    }

    @Test
    void failsWithPythonNotFoundWhenNoInterpreterExists() {
        FakeProcessRunner runner = new FakeProcessRunner(command -> {
            throw new IOException("not found");
        });

        assertThatThrownBy(() -> managerWith(runner).ensureReady(log::add))
                .isInstanceOf(PythonNotFoundException.class);
    }

    @Test
    void aFailedCreationLeavesNoHalfBuiltEnvironment() {
        FakeProcessRunner runner = new FakeProcessRunner(command -> {
            String line = String.join(" ", command);
            if (line.endsWith("--version")) {
                return new ProcessResult(0, "Python 3.12.4");
            }
            // Like Ubuntu without python3-venv: the folder is created, then ensurepip fails.
            createVenvOnDisk();
            return new ProcessResult(1, "ensurepip is not available");
        });

        assertThatThrownBy(() -> managerWith(runner).ensureReady(log::add))
                .isInstanceOf(PythonEnvironmentException.class)
                .hasMessageContaining("python -m venv failed");
        assertThat(venvDirectory).doesNotExist();
    }

    @Test
    void reportsAFailedInstallation() throws Exception {
        createVenvOnDisk();
        FakeProcessRunner runner = new FakeProcessRunner(command -> new ProcessResult(1, "network error"));

        assertThatThrownBy(() -> managerWith(runner).ensureReady(log::add))
                .isInstanceOf(PythonEnvironmentException.class)
                .hasMessageContaining("pip install esptool");
    }
}
