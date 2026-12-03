package dev.mpytester.board;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class MpremoteCommandsTest {

    private static final Path PYTHON = Path.of("venv", "python");
    private static final String PREFIX = PYTHON + " -m mpremote connect COM3 ";

    private final MpremoteCommands commands = new MpremoteCommands(PYTHON);

    private static String line(List<String> command) {
        return String.join(" ", command);
    }

    @Test
    void runsAScript() {
        assertThat(line(commands.runScript("COM3", Path.of("list.py")))).isEqualTo(PREFIX + "run list.py");
    }

    @Test
    void uploadsSeveralFilesIntoADirectory() {
        List<Path> files = List.of(Path.of("main.py"), Path.of("config.json"));

        assertThat(line(commands.upload("COM3", files, "/lib"))).isEqualTo(PREFIX + "fs cp main.py config.json :/lib/");
        assertThat(line(commands.upload("COM3", files, "/"))).endsWith(" :/");
    }

    @Test
    void downloadsAFile() {
        assertThat(line(commands.download("COM3", "/main.py", Path.of("backup", "main.py"))))
                .isEqualTo(PREFIX + "fs cp :/main.py " + Path.of("backup", "main.py"));
    }

    @Test
    void deletesFilesAndWholeDirectories() {
        assertThat(line(commands.delete("COM3", new BoardFile("/main.py", false, 10))))
                .isEqualTo(PREFIX + "fs rm :/main.py");
        assertThat(line(commands.delete("COM3", new BoardFile("/lib", true, 0))))
                .isEqualTo(PREFIX + "fs --recursive rm :/lib");
    }

    @Test
    void createsDirectoriesAndInstallsLibraries() {
        assertThat(line(commands.makeDirectory("COM3", "/data"))).isEqualTo(PREFIX + "fs mkdir :/data");
        assertThat(line(commands.installLibrary("COM3", "umqtt.simple"))).isEqualTo(PREFIX + "mip install umqtt.simple");
    }
}
