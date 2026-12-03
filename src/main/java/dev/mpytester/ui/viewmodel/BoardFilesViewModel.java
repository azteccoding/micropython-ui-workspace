package dev.mpytester.ui.viewmodel;

import dev.mpytester.board.BoardFile;
import dev.mpytester.board.BoardFileException;
import dev.mpytester.board.BoardFileService;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.AppThreads;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * State and behaviour of the "Board files" screen: the file tree of the connected board,
 * file transfers and installation of MicroPython libraries.
 *
 * <p>Every operation follows the same sequence: release the serial port (mpremote needs it),
 * run the tool in the background, reload the file tree and reconnect the REPL.
 *
 * <p>It also serves the text editor: {@link #editSelected()} fetches a file for editing and
 * {@link BoardTransfer} lets the editor send its content back to the board.
 */
public final class BoardFilesViewModel implements BoardTransfer {

    /** What the screen is doing; the view translates it into a status message. */
    public enum Status { IDLE, LOADING, UPLOADING, DOWNLOADING, DELETING, CREATING_DIRECTORY, INSTALLING, DONE, FAILED }

    /** A step that talks to the board and may fail. */
    @FunctionalInterface
    private interface BoardAction {
        void run(String port) throws BoardFileException, InterruptedException;
    }

    private static final Logger LOG = LoggerFactory.getLogger(BoardFilesViewModel.class);

    private final BoardFileService service;
    private final DeviceViewModel device;
    private final ActivityLog log;
    private final AppThreads threads;
    private final Path editingDirectory;
    private BiConsumer<BoardFile, Path> editHandler = (file, localCopy) -> { };

    private final ObservableList<BoardFile> files = FXCollections.observableArrayList();
    private final ObjectProperty<BoardFile> selectedFile = new SimpleObjectProperty<>();
    private final StringProperty library = new SimpleStringProperty("");
    private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.IDLE);
    private final BooleanBinding ready;

    /**
     * @param editingDirectory folder of the computer that receives the working copies of the
     *                         files opened with {@link #editSelected()}
     */
    public BoardFilesViewModel(BoardFileService service, DeviceViewModel device, ActivityLog log,
                               AppThreads threads, Path editingDirectory) {
        this.service = service;
        this.device = device;
        this.log = log;
        this.threads = threads;
        this.editingDirectory = editingDirectory;
        this.ready = busy.not().and(device.selectedPortProperty().isNotNull());
    }

    /** Every entry of the board, parents before their children. The root itself is not included. */
    public ObservableList<BoardFile> files() {
        return files;
    }

    /** Entry selected in the tree; {@code null} stands for the root directory. */
    public ObjectProperty<BoardFile> selectedFileProperty() {
        return selectedFile;
    }

    /** Text of the "install library" field. */
    public StringProperty libraryProperty() {
        return library;
    }

    public ReadOnlyBooleanProperty busyProperty() {
        return busy.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** True when a board is selected and no operation is running. */
    @Override
    public BooleanBinding readyBinding() {
        return ready;
    }

    // ------------------------------------------------------------------ actions

    /** Reads the file tree of the board again. */
    public void refresh() {
        execute(Status.LOADING, Status.IDLE, port -> { });
    }

    /** Copies files of the computer into the selected directory (or next to the selected file). */
    public void upload(List<Path> localFiles) {
        if (localFiles.isEmpty()) {
            return;
        }
        upload(localFiles, targetDirectory(), () -> { });
    }

    @Override
    public void upload(List<Path> localFiles, String remoteDirectory, Runnable onSuccess) {
        execute(Status.UPLOADING, Status.DONE, onSuccess,
                port -> service.upload(port, localFiles, remoteDirectory, log::append));
    }

    /** Registers who receives a file fetched by {@link #editSelected()}: the entry and its local copy. */
    public void setEditHandler(BiConsumer<BoardFile, Path> editHandler) {
        this.editHandler = editHandler;
    }

    /** Copies the selected file into the editing directory and hands it to the edit handler. */
    public void editSelected() {
        BoardFile selected = selectedFile.get();
        if (selected == null || selected.directory()) {
            return;
        }
        Path localCopy = editingDirectory.resolve(selected.name());
        execute(Status.DOWNLOADING, Status.IDLE, () -> editHandler.accept(selected, localCopy), port -> {
            try {
                Files.createDirectories(editingDirectory);
            } catch (IOException e) {
                throw new BoardFileException("Could not create " + editingDirectory + ": " + e.getMessage(), e);
            }
            service.download(port, selected, editingDirectory, log::append);
        });
    }

    /** Copies the selected file of the board into a folder of the computer. */
    public void download(Path localFolder) {
        BoardFile selected = selectedFile.get();
        if (selected != null && !selected.directory()) {
            execute(Status.DOWNLOADING, Status.DONE,
                    port -> service.download(port, selected, localFolder, log::append));
        }
    }

    public void deleteSelected() {
        BoardFile selected = selectedFile.get();
        if (selected != null && !selected.isRoot()) {
            execute(Status.DELETING, Status.DONE, port -> service.delete(port, selected, log::append));
        }
    }

    /** Creates a directory inside the selected directory (or next to the selected file). */
    public void createDirectory(String name) {
        if (name == null || name.isBlank() || name.contains("/")) {
            return;
        }
        String parent = targetDirectory();
        String path = (parent.endsWith("/") ? parent : parent + "/") + name.trim();
        execute(Status.CREATING_DIRECTORY, Status.DONE, port -> service.makeDirectory(port, path, log::append));
    }

    /** Installs the library written in {@link #libraryProperty()} with mip. */
    public void installLibrary() {
        String wanted = library.get();
        if (wanted == null || wanted.isBlank()) {
            return;
        }
        execute(Status.INSTALLING, Status.DONE, port -> {
            service.installLibrary(port, wanted, log::append);
            threads.ui().execute(() -> library.set(""));
        });
    }

    // ------------------------------------------------------------------ helpers

    private String targetDirectory() {
        BoardFile selected = selectedFile.get();
        return selected == null ? BoardFile.ROOT_PATH : selected.targetDirectory();
    }

    /**
     * Runs an action against the board with exclusive use of the serial port, reloads the
     * file tree and gives the port back to the REPL.
     */
    private void execute(Status running, Status onSuccess, BoardAction action) {
        execute(running, onSuccess, () -> { }, action);
    }

    /**
     * @param afterSuccess runs on the UI thread once the action has succeeded and the port is free again
     */
    private void execute(Status running, Status onSuccess, Runnable afterSuccess, BoardAction action) {
        SerialPortInfo port = device.selectedPortProperty().get();
        if (port == null || busy.get()) {
            return;
        }
        busy.set(true);
        status.set(running);
        device.beginExclusiveUse();
        threads.background().execute(() -> {
            Status result = Status.FAILED;
            try {
                action.run(port.systemName());
                List<BoardFile> listing = service.listFiles(port.systemName(), log::append);
                threads.ui().execute(() -> files.setAll(listing));
                result = onSuccess;
            } catch (BoardFileException | IllegalArgumentException e) {
                LOG.warn("Board operation failed", e);
                log.append("ERROR: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                Status finalStatus = result;
                threads.ui().execute(() -> {
                    busy.set(false);
                    status.set(finalStatus);
                    device.endExclusiveUse(true);
                    if (finalStatus == onSuccess) {
                        afterSuccess.run();
                    }
                });
            }
        });
    }
}
