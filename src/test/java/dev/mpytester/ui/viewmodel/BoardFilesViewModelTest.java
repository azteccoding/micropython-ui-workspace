package dev.mpytester.ui.viewmodel;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.board.BoardFile;
import dev.mpytester.board.BoardFileService;
import dev.mpytester.process.ProcessResult;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.testsupport.FakeProcessRunner;
import dev.mpytester.testsupport.TestVenv;
import dev.mpytester.ui.AppThreads;
import dev.mpytester.ui.viewmodel.BoardFilesViewModel.Status;
import dev.mpytester.ui.viewmodel.DeviceViewModel.ConnectionState;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BoardFilesViewModelTest {

    private static final SerialPortInfo BOARD = new SerialPortInfo("COM3", "CH340", 0x1A86, 0x7523);
    private static final String LISTING = "MPT|F|139|/boot.py\nMPT|D|0|/lib\nMPT|F|900|/lib/a.py\n";

    @TempDir
    Path directory;

    /** Set by a test to make every mpremote command fail. */
    private boolean boardUnreachable;
    /** Connection state observed each time mpremote runs: the port must be free by then. */
    private final List<ConnectionState> stateDuringCommands = new ArrayList<>();

    private DeviceViewModel device;
    private FakeProcessRunner runner;
    private BoardFilesViewModel viewModel;

    @BeforeEach
    void setUp() {
        AppThreads threads = AppThreads.sameThread();
        device = new DeviceViewModel((port, listener) -> new FakeSerialConnection(listener), threads);
        runner = new FakeProcessRunner(command -> {
            if (!command.get(2).equals("mpremote")) {
                return new ProcessResult(0, ""); // environment checks
            }
            stateDuringCommands.add(device.stateProperty().get());
            if (boardUnreachable) {
                return new ProcessResult(1, "mpremote: no device found");
            }
            return new ProcessResult(0, command.contains("run") ? LISTING : "");
        });
        BoardFileService service = new BoardFileService(TestVenv.existing(directory, runner), runner);
        viewModel = new BoardFilesViewModel(service, device, new ActivityLog(threads.ui()), threads,
                directory.resolve("editor"));
    }

    private void plugBoard() {
        device.onDevicesChanged(List.of(BOARD), List.of(BOARD), List.of());
    }

    /** The mpremote sub-commands that were run, e.g. {@code "fs cp main.py :/lib/"}. */
    private List<String> mpremoteCommands() {
        return runner.commandLines().stream()
                .filter(line -> line.contains("-m mpremote"))
                .map(line -> line.substring(line.indexOf("connect COM3 ") + "connect COM3 ".length()))
                .map(line -> line.startsWith("run ") ? "run <listing script>" : line)
                .toList();
    }

    @Test
    void refreshReadsTheTreeWithThePortReleasedAndReconnectsAfterwards() {
        plugBoard();

        viewModel.refresh();

        assertThat(viewModel.files()).extracting(BoardFile::path).containsExactly("/boot.py", "/lib", "/lib/a.py");
        assertThat(stateDuringCommands).containsOnly(ConnectionState.DISCONNECTED);
        assertThat(device.stateProperty().get()).isEqualTo(ConnectionState.CONNECTED);
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.IDLE);
    }

    @Test
    void nothingHappensWithoutABoard() {
        viewModel.refresh();

        assertThat(runner.commands()).isEmpty();
        assertThat(viewModel.readyBinding().get()).isFalse();
    }

    @Test
    void uploadGoesToTheSelectedDirectoryAndReloadsTheTree() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/lib", true, 0));

        viewModel.upload(List.of(Path.of("main.py")));

        assertThat(mpremoteCommands()).containsExactly("fs cp main.py :/lib/", "run <listing script>");
        assertThat(viewModel.files()).hasSize(3);
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.DONE);
    }

    @Test
    void uploadNextToASelectedFileUsesItsFolder() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/lib/a.py", false, 900));

        viewModel.upload(List.of(Path.of("b.py")));

        assertThat(mpremoteCommands().get(0)).isEqualTo("fs cp b.py :/lib/");
    }

    @Test
    void uploadWithoutSelectionGoesToTheRoot() {
        plugBoard();

        viewModel.upload(List.of(Path.of("main.py")));

        assertThat(mpremoteCommands().get(0)).isEqualTo("fs cp main.py :/");
    }

    @Test
    void createsDirectoriesInsideTheSelectedOne() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/lib", true, 0));

        viewModel.createDirectory("drivers");
        viewModel.createDirectory("not/allowed");

        assertThat(mpremoteCommands()).containsExactly("fs mkdir :/lib/drivers", "run <listing script>");
    }

    @Test
    void deletesTheSelectedEntry() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/lib", true, 0));

        viewModel.deleteSelected();

        assertThat(mpremoteCommands().get(0)).isEqualTo("fs --recursive rm :/lib");
    }

    @Test
    void installsALibraryAndClearsTheField() {
        plugBoard();
        viewModel.libraryProperty().set("umqtt.simple");

        viewModel.installLibrary();

        assertThat(mpremoteCommands().get(0)).isEqualTo("mip install umqtt.simple");
        assertThat(viewModel.libraryProperty().get()).isEmpty();
    }

    @Test
    void editingDownloadsTheSelectedFileAndHandsItToTheEditHandler() {
        plugBoard();
        BoardFile selected = new BoardFile("/lib/a.py", false, 900);
        viewModel.selectedFileProperty().set(selected);
        List<String> opened = new ArrayList<>();
        viewModel.setEditHandlers(file -> false, (file, localCopy) ->
                opened.add(file.path() + " <- " + directory.relativize(localCopy).toString().replace('\\', '/')));

        viewModel.editSelected();

        assertThat(mpremoteCommands().get(0)).startsWith("fs cp :/lib/a.py ");
        assertThat(opened).containsExactly("/lib/a.py <- editor/lib/a.py");
        assertThat(directory.resolve("editor").resolve("lib")).isDirectory();
    }

    @Test
    void aFileThatIsAlreadyOpenIsShownInsteadOfBeingDownloadedAgain() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/boot.py", false, 139));
        List<String> events = new ArrayList<>();
        viewModel.setEditHandlers(
                file -> events.add("show " + file.path()),
                (file, localCopy) -> events.add("open " + file.path()));

        viewModel.editSelected();

        assertThat(events).containsExactly("show /boot.py");
        assertThat(runner.commands()).isEmpty();
    }

    @Test
    void directoriesCannotBeEdited() {
        plugBoard();
        viewModel.selectedFileProperty().set(new BoardFile("/lib", true, 0));

        viewModel.editSelected();

        assertThat(runner.commands()).isEmpty();
    }

    @Test
    void uploadForTheEditorReportsSuccessOnlyWhenTheBoardAcceptedTheFile() {
        plugBoard();
        List<String> events = new ArrayList<>();

        viewModel.upload(List.of(Path.of("a.py")), "/lib", () -> events.add("uploaded"));
        boardUnreachable = true;
        viewModel.upload(List.of(Path.of("a.py")), "/lib", () -> events.add("uploaded although it failed"));

        assertThat(mpremoteCommands().get(0)).isEqualTo("fs cp a.py :/lib/");
        assertThat(events).containsExactly("uploaded");
    }

    @Test
    void aFailureIsReportedAndTheReplIsReconnected() {
        plugBoard();
        boardUnreachable = true;

        viewModel.refresh();

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.FAILED);
        assertThat(viewModel.busyProperty().get()).isFalse();
        assertThat(device.stateProperty().get()).isEqualTo(ConnectionState.CONNECTED);
    }
}
