package dev.mpytester.python;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.testsupport.FakePlatform;
import dev.mpytester.testsupport.FakeProcessRunner;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PythonLocatorTest {

    private final FakePlatform platform = new FakePlatform(Path.of("data"));

    @Test
    void returnsTheFirstWorkingCandidate() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("Python 3.12.4");

        Optional<PythonInstallation> python = new PythonLocator(platform, runner).locate();

        assertThat(python).isPresent();
        assertThat(python.get().command()).containsExactly("py", "-3");
        assertThat(python.get().version()).isEqualTo(new PythonVersion(3, 12, 4));
        assertThat(runner.commandLines()).containsExactly("py -3 --version");
    }

    @Test
    void skipsMissingLaunchersAndTriesTheNextOne() throws Exception {
        FakeProcessRunner runner = new FakeProcessRunner(command -> {
            if (command.get(0).equals("py")) {
                throw new IOException("Cannot run program \"py\"");
            }
            return new ProcessResult(0, "Python 3.11.9");
        });

        Optional<PythonInstallation> python = new PythonLocator(platform, runner).locate();

        assertThat(python).isPresent();
        assertThat(python.get().command()).containsExactly("python");
    }

    @Test
    void ignoresInterpretersOlderThanTheMinimum() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("Python 3.8.10");

        assertThat(new PythonLocator(platform, runner).locate()).isEmpty();
    }

    @Test
    void ignoresTheMicrosoftStorePlaceholder() throws Exception {
        // The placeholder python.exe exits with an error and prints an advertisement.
        FakeProcessRunner runner = new FakeProcessRunner(
                command -> new ProcessResult(9009, "Python was not found; run without arguments to install"));

        assertThat(new PythonLocator(platform, runner).locate()).isEmpty();
    }
}
