package dev.mpytester.ui.viewmodel;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.board.BoardFile;
import dev.mpytester.ui.viewmodel.EditorViewModel.Status;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EditorViewModelTest {

    private static final BoardFile CONFIG = new BoardFile("/lib/config.py", false, 20);

    /** {@link BoardTransfer} double: records what was sent and lets the test decide when it finishes. */
    private static final class FakeBoard implements BoardTransfer {

        private final BooleanProperty ready = new SimpleBooleanProperty(true);
        private final BooleanBinding readyBinding = ready.not().not();
        private final List<String> uploads = new ArrayList<>();
        private String uploadedContent;
        private Runnable pendingSuccess;

        @Override
        public BooleanBinding readyBinding() {
            return readyBinding;
        }

        @Override
        public void upload(List<Path> localFiles, String remoteDirectory, Runnable onSuccess) {
            Path file = localFiles.get(0);
            uploads.add(file.getFileName() + " -> " + remoteDirectory);
            try {
                uploadedContent = Files.readString(file);
            } catch (IOException e) {
                throw new AssertionError(e);
            }
            pendingSuccess = onSuccess;
        }

        void finishUpload() {
            pendingSuccess.run();
        }
    }

    @TempDir
    Path directory;

    private final FakeBoard board = new FakeBoard();
    private EditorViewModel viewModel;

    @BeforeEach
    void setUp() {
        viewModel = new EditorViewModel(board, new ActivityLog(Runnable::run));
    }

    private void openConfigWith(String content) throws IOException {
        Path localCopy = directory.resolve("config.py");
        Files.writeString(localCopy, content);
        viewModel.openBoardFile(CONFIG, localCopy);
    }

    @Test
    void nothingCanBeUploadedBeforeAFileIsOpen() {
        assertThat(viewModel.canUploadBinding().get()).isFalse();

        viewModel.uploadToBoard();

        assertThat(board.uploads).isEmpty();
    }

    @Test
    void openingABoardFileLoadsItsTextAndRemembersWhereItCameFrom() throws IOException {
        openConfigWith("DELAY = 500\r\nNAME = 'led'\r\n");

        assertThat(viewModel.textProperty().get()).isEqualTo("DELAY = 500\nNAME = 'led'\n");
        assertThat(viewModel.fileNameProperty().get()).isEqualTo("config.py");
        assertThat(viewModel.boardDirectoryProperty().get()).isEqualTo("/lib");
        assertThat(viewModel.boardPath()).isEqualTo("/lib/config.py");
        assertThat(viewModel.modifiedProperty().get()).isFalse();
        assertThat(viewModel.canUploadBinding().get()).isTrue();
    }

    @Test
    void typingMarksTheDocumentAsModifiedAndUndoingTheChangeClearsTheMark() throws IOException {
        openConfigWith("DELAY = 500\n");

        viewModel.textProperty().set("DELAY = 250\n");
        assertThat(viewModel.modifiedProperty().get()).isTrue();

        viewModel.textProperty().set("DELAY = 500\n");
        assertThat(viewModel.modifiedProperty().get()).isFalse();
    }

    @Test
    void uploadSendsTheEditedTextBackToTheDirectoryItCameFrom() throws IOException {
        openConfigWith("DELAY = 500\n");
        viewModel.textProperty().set("DELAY = 250\n");

        viewModel.uploadToBoard();

        assertThat(board.uploads).containsExactly("config.py -> /lib");
        assertThat(board.uploadedContent).isEqualTo("DELAY = 250\n");
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.UPLOADING);

        board.finishUpload();

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.DONE);
        assertThat(viewModel.modifiedProperty().get()).isFalse();
    }

    @Test
    void textTypedDuringAnUploadStaysMarkedAsModified() throws IOException {
        openConfigWith("DELAY = 500\n");
        viewModel.textProperty().set("DELAY = 250\n");
        viewModel.uploadToBoard();

        viewModel.textProperty().set("DELAY = 100\n");
        board.finishUpload();

        assertThat(viewModel.modifiedProperty().get()).isTrue();
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.EDITING);

        // Going back to what was uploaded matches the board again.
        viewModel.textProperty().set("DELAY = 250\n");
        assertThat(viewModel.modifiedProperty().get()).isFalse();
    }

    @Test
    void uploadIsIgnoredWhileTheBoardIsBusyOrMissing() throws IOException {
        openConfigWith("DELAY = 500\n");
        board.ready.set(false);

        viewModel.uploadToBoard();

        assertThat(board.uploads).isEmpty();
        assertThat(viewModel.canUploadBinding().get()).isFalse();
    }

    @Test
    void savingWritesACopyWithoutChangingTheBoardDestination() throws IOException {
        openConfigWith("DELAY = 500\n");
        viewModel.textProperty().set("DELAY = 250\n");
        Path copy = directory.resolve("backup-of-config.py");

        viewModel.saveAs(copy);

        assertThat(copy).hasContent("DELAY = 250\n");
        assertThat(viewModel.localFileProperty().get()).isEqualTo(copy);
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.SAVED);
        assertThat(viewModel.fileNameProperty().get()).isEqualTo("config.py");
        // The board still has the old text, so the document remains modified.
        assertThat(viewModel.modifiedProperty().get()).isTrue();
    }

    @Test
    void discardingChangesRestoresTheTextTheBoardHas() throws IOException {
        openConfigWith("DELAY = 500\n");
        viewModel.textProperty().set("DELAY = 250\n");
        viewModel.uploadToBoard();
        board.finishUpload();
        viewModel.textProperty().set("DELAY = 1\n");

        viewModel.discardChanges();

        assertThat(viewModel.textProperty().get()).isEqualTo("DELAY = 250\n");
        assertThat(viewModel.modifiedProperty().get()).isFalse();
        assertThat(viewModel.fileNameProperty().get()).isEqualTo("config.py");
    }

    @Test
    void closingDiscardsTheDocumentAndItsWorkingCopyButNotTheSavedCopy() throws IOException {
        openConfigWith("DELAY = 500\n");
        viewModel.textProperty().set("DELAY = 250\n");
        viewModel.uploadToBoard();
        board.finishUpload();
        Path workingCopy = directory.resolve("config.py");
        Path savedCopy = directory.resolve("backup.py");
        viewModel.saveAs(savedCopy);
        assertThat(workingCopy).exists();

        viewModel.close();

        assertThat(workingCopy).doesNotExist();
        assertThat(savedCopy).exists();
        assertThat(viewModel.textProperty().get()).isEmpty();
        assertThat(viewModel.fileNameProperty().get()).isEmpty();
        assertThat(viewModel.localFileProperty().get()).isNull();
        assertThat(viewModel.modifiedProperty().get()).isFalse();
        assertThat(viewModel.canUploadBinding().get()).isFalse();
    }

    @Test
    void aFileThatCannotBeWrittenIsReportedAsAFailure() throws IOException {
        openConfigWith("DELAY = 500\n");

        viewModel.saveAs(directory.resolve("missing-folder").resolve("config.py"));

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.FAILED);
    }

    @Test
    void aFileThatCannotBeReadIsReportedAsAFailure() {
        viewModel.openBoardFile(CONFIG, directory.resolve("does-not-exist.py"));

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.FAILED);
        assertThat(viewModel.fileNameProperty().get()).isEmpty();
    }
}
