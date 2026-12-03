package dev.mpytester.ui.viewmodel;

import dev.mpytester.board.BoardFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * State and behaviour of one quick editor tab: a file of the board that can be corrected and
 * sent straight back, and optionally saved to a file of the computer. Every open file has
 * its own instance.
 *
 * <p>It is meant for small fixes (a typo, a constant) that would be tedious to make in an
 * external editor and upload again, not as a replacement for a development environment.
 *
 * <p>The documents are small source files, so reading and writing them happens directly on
 * the calling thread; only the transfer to the board runs in the background, through
 * {@link BoardTransfer}.
 */
public final class EditorViewModel {

    /** What happened last; the view translates it into a status message. */
    public enum Status { EDITING, SAVED, UPLOADING, DONE, FAILED }

    private static final Logger LOG = LoggerFactory.getLogger(EditorViewModel.class);

    private final BoardTransfer board;
    /** Copy of the board file kept on the computer; it is what gets uploaded. */
    private Path workingCopy;
    private final ActivityLog log;

    private final StringProperty text = new SimpleStringProperty("");
    private final ReadOnlyStringWrapper fileName = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper boardDirectory = new ReadOnlyStringWrapper(BoardFile.ROOT_PATH);
    private final ReadOnlyObjectWrapper<Path> localFile = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.EDITING);

    private final BooleanBinding canUpload;

    /** The text as it is on the board: what was last loaded from it or uploaded to it. */
    private String unmodifiedText = "";

    /**
     * @param board sends the document to the board
     */
    public EditorViewModel(BoardTransfer board, ActivityLog log) {
        this.board = board;
        this.log = log;
        this.canUpload = board.readyBinding().and(fileName.isNotEmpty());
        text.addListener((observable, previous, current) -> {
            modified.set(!Objects.equals(current, unmodifiedText));
            if (modified.get() && status.get() != Status.UPLOADING) {
                status.set(Status.EDITING);
            }
        });
    }

    /** Content of the document; bound to the text area. */
    public StringProperty textProperty() {
        return text;
    }

    /** Name the document has on the board; empty while no file is open. */
    public ReadOnlyStringProperty fileNameProperty() {
        return fileName.getReadOnlyProperty();
    }

    /** Absolute path of the document on the board, e.g. {@code /lib/config.py}. */
    public String boardPath() {
        String directory = boardDirectory.get();
        return (directory.endsWith(BoardFile.ROOT_PATH) ? directory : directory + "/") + fileName.get();
    }

    /** Directory of the board the document is uploaded to. */
    public ReadOnlyStringProperty boardDirectoryProperty() {
        return boardDirectory.getReadOnlyProperty();
    }

    /** File of the computer the document is saved to; {@code null} until the user chooses one. */
    public ReadOnlyObjectProperty<Path> localFileProperty() {
        return localFile.getReadOnlyProperty();
    }

    /** True when the text differs from the file on the board. */
    public ReadOnlyBooleanProperty modifiedProperty() {
        return modified.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** True when a file is open and a board is available to receive it. */
    public BooleanBinding canUploadBinding() {
        return canUpload;
    }

    // ------------------------------------------------------------------ opening

    /**
     * Opens a file of the board.
     *
     * @param file      the entry on the board; the document goes back to the same place when uploaded
     * @param localCopy the copy of its content that was downloaded to the computer
     */
    public void openBoardFile(BoardFile file, Path localCopy) {
        try {
            String content = normalizeLineEndings(Files.readString(localCopy, StandardCharsets.UTF_8));
            unmodifiedText = content;
            text.set(content);
            workingCopy = localCopy;
            fileName.set(file.name());
            boardDirectory.set(file.parentPath());
            localFile.set(null);
            modified.set(false);
            status.set(Status.EDITING);
        } catch (IOException e) {
            fail("Could not read " + localCopy, e);
        }
    }

    /** Throws away the changes that were not uploaded: the text goes back to what the board has. */
    public void discardChanges() {
        text.set(unmodifiedText);
        status.set(Status.EDITING);
    }

    /**
     * Closes the document: the text and the working copy kept on the computer are discarded.
     * The file on the board is not touched, so changes that were not uploaded are lost.
     */
    public void close() {
        if (workingCopy != null) {
            try {
                Files.deleteIfExists(workingCopy);
            } catch (IOException e) {
                LOG.debug("Could not delete the working copy", e); // a leftover copy is harmless
            }
        }
        workingCopy = null;
        unmodifiedText = "";
        text.set("");
        fileName.set("");
        boardDirectory.set(BoardFile.ROOT_PATH);
        localFile.set(null);
        modified.set(false);
        status.set(Status.EDITING);
    }

    // ------------------------------------------------------------------ saving and uploading

    /**
     * Saves a copy of the document to the given file of the computer. The document keeps the
     * name and directory it has on the board, whatever the copy is called.
     */
    public void saveAs(Path file) {
        try {
            write(file);
            localFile.set(file);
            status.set(Status.SAVED);
        } catch (IOException e) {
            fail("Could not save " + file, e);
        }
    }

    /** Sends the document to the board, replacing the file of the same name. */
    public void uploadToBoard() {
        if (!canUpload.get()) {
            return;
        }
        Path staged = workingCopy;
        String uploadedText = text.get();
        try {
            write(staged);
        } catch (IOException e) {
            fail("Could not prepare " + staged, e);
            return;
        }
        status.set(Status.UPLOADING);
        board.upload(List.of(staged), boardDirectory.get(), () -> {
            // The user may have kept typing while the transfer was running.
            if (Objects.equals(text.get(), uploadedText)) {
                markUnmodified(Status.DONE);
            } else {
                unmodifiedText = uploadedText;
                status.set(Status.EDITING);
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    /** Files are always written as UTF-8 with Unix line endings, which is what MicroPython expects. */
    private void write(Path file) throws IOException {
        Files.writeString(file, normalizeLineEndings(text.get()), StandardCharsets.UTF_8);
    }

    private void markUnmodified(Status newStatus) {
        unmodifiedText = text.get();
        modified.set(false);
        status.set(newStatus);
    }

    private void fail(String message, IOException cause) {
        LOG.warn(message, cause);
        log.append("ERROR: " + message + ": " + cause.getMessage());
        status.set(Status.FAILED);
    }

    private static String normalizeLineEndings(String content) {
        return content == null ? "" : content.replace("\r\n", "\n").replace('\r', '\n');
    }
}
