package dev.mpytester.python;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.testsupport.FakeProcessRunner;
import dev.mpytester.testsupport.TestVenv;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PipServiceTest {

    @TempDir
    Path directory;

    private final List<String> log = new ArrayList<>();

    private PipService serviceWith(FakeProcessRunner runner) {
        return new PipService(TestVenv.existing(directory, runner), runner);
    }

    /** The last command sent to pip, without the interpreter path. */
    private String lastPipCommand(FakeProcessRunner runner) {
        String line = runner.commandLines().get(runner.commandLines().size() - 1);
        return line.substring(line.indexOf("-m pip"));
    }

    @Test
    void listsInstalledPackagesSortedByName() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("pyserial==3.5\nesptool==5.7.0\nClick==8.5.1\n");

        List<InstalledPackage> packages = serviceWith(runner).listPackages();

        assertThat(packages).containsExactly(
                new InstalledPackage("Click", "8.5.1"),
                new InstalledPackage("esptool", "5.7.0"),
                new InstalledPackage("pyserial", "3.5"));
        assertThat(lastPipCommand(runner)).isEqualTo("-m pip --disable-pip-version-check list --format=freeze");
    }

    @Test
    void installsARequirement() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("Successfully installed rshell");

        serviceWith(runner).install("rshell==0.0.36", log::add);

        assertThat(lastPipCommand(runner))
                .isEqualTo("-m pip --disable-pip-version-check install --upgrade rshell==0.0.36");
        assertThat(log).contains("Successfully installed rshell");
    }

    @Test
    void installsFromAGitHubLink() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        serviceWith(runner).install("https://github.com/dhylands/rshell", log::add);

        assertThat(lastPipCommand(runner)).endsWith("https://github.com/dhylands/rshell/archive/HEAD.zip");
    }

    @Test
    void uninstallsWithoutAskingForConfirmation() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        serviceWith(runner).uninstall("rshell", log::add);

        assertThat(lastPipCommand(runner)).isEqualTo("-m pip --disable-pip-version-check uninstall --yes rshell");
    }

    @Test
    void reportsAFailedInstallation() {
        FakeProcessRunner runner = new FakeProcessRunner(command ->
                new ProcessResult(command.contains("install") ? 1 : 0, "No matching distribution found"));

        assertThatThrownBy(() -> serviceWith(runner).install("no-such-package", log::add))
                .isInstanceOf(PythonEnvironmentException.class)
                .hasMessageContaining("pip install failed");
    }
}
