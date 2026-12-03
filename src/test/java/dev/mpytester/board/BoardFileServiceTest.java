package dev.mpytester.board;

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

class BoardFileServiceTest {

    @TempDir
    Path directory;

    private final List<String> log = new ArrayList<>();

    private BoardFileService serviceWith(FakeProcessRunner runner) {
        return new BoardFileService(TestVenv.existing(directory, runner), runner);
    }

    /** The last command sent to mpremote, starting at the sub-command. */
    private static String lastMpremoteCommand(FakeProcessRunner runner) {
        String line = runner.commandLines().get(runner.commandLines().size() - 1);
        return line.substring(line.indexOf("connect COM3 ") + "connect COM3 ".length());
    }

    @Test
    void listsTheFilesPrintedByTheListingScript() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("MPT|F|139|/boot.py\nMPT|D|0|/lib\n");

        List<BoardFile> files = serviceWith(runner).listFiles("COM3", log::add);

        assertThat(files).containsExactly(new BoardFile("/boot.py", false, 139), new BoardFile("/lib", true, 0));
        assertThat(lastMpremoteCommand(runner)).startsWith("run ").endsWith(".py");
    }

    @Test
    void uploadsIntoTheRequestedDirectory() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        serviceWith(runner).upload("COM3", List.of(Path.of("main.py")), "/lib", log::add);

        assertThat(lastMpremoteCommand(runner)).isEqualTo("fs cp main.py :/lib/");
    }

    @Test
    void downloadsKeepingTheFileName() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        Path saved = serviceWith(runner).download("COM3", new BoardFile("/lib/a.py", false, 1), directory, log::add);

        assertThat(saved).isEqualTo(directory.resolve("a.py"));
        assertThat(lastMpremoteCommand(runner)).isEqualTo("fs cp :/lib/a.py " + saved);
    }

    @Test
    void installsLibrariesFromGitHubLinks() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        serviceWith(runner).installLibrary("COM3", "https://github.com/peterhinch/micropython-mqtt", log::add);

        assertThat(lastMpremoteCommand(runner)).isEqualTo("mip install github:peterhinch/micropython-mqtt");
    }

    @Test
    void refusesToDeleteTheRoot() {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        assertThatThrownBy(() -> serviceWith(runner).delete("COM3", BoardFile.root(), log::add))
                .isInstanceOf(BoardFileException.class);
        assertThat(runner.commands()).isEmpty();
    }

    @Test
    void failuresCarryTheReasonGivenByMpremote() {
        // Only "python -m mpremote ..." fails; the pip checks of the environment succeed.
        FakeProcessRunner runner = new FakeProcessRunner(command -> command.get(2).equals("mpremote")
                ? new ProcessResult(1, "mpremote: failed to access COM3 (it may be in use by another program)")
                : new ProcessResult(0, ""));

        assertThatThrownBy(() -> serviceWith(runner).makeDirectory("COM3", "/data", log::add))
                .isInstanceOf(BoardFileException.class)
                .hasMessageContaining("failed to access COM3");
    }
}
