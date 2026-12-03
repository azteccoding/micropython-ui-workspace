package dev.mpytester.ui.viewmodel;

import dev.mpytester.firmware.Board;
import dev.mpytester.firmware.BoardFamily;
import dev.mpytester.firmware.FirmwareCatalog;
import dev.mpytester.firmware.FirmwareDownloader;
import dev.mpytester.firmware.FirmwareImage;
import dev.mpytester.firmware.LocalFirmwareFolder;
import dev.mpytester.flash.ChipFamily;
import dev.mpytester.flash.EsptoolCommands;
import dev.mpytester.flash.FlashException;
import dev.mpytester.flash.FlashListener;
import dev.mpytester.flash.FlashRequest;
import dev.mpytester.flash.FlashService;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.AppThreads;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * State and behaviour of the firmware screen: choosing an image (from micropython.org or
 * from a local folder) and flashing it to the selected board.
 */
public final class FirmwareViewModel {

    /** Where the firmware image comes from. */
    public enum Source { ONLINE, LOCAL_FOLDER }

    /** What the screen is currently doing; the view translates it into a status message. */
    public enum Status {
        IDLE, LOADING_BOARDS, LOADING_IMAGES, DOWNLOADING,
        PREPARING_TOOLS, DETECTING_CHIP, ERASING, WRITING, DONE, FAILED
    }

    /** Value of {@link #progressProperty()} when the amount of remaining work is unknown. */
    public static final double INDETERMINATE = -1.0;

    private static final Logger LOG = LoggerFactory.getLogger(FirmwareViewModel.class);

    private final FirmwareCatalog catalog;
    private final FirmwareDownloader downloader;
    private final FlashService flashService;
    private final DeviceViewModel device;
    private final ActivityLog log;
    private final AppThreads threads;

    // Selection of the image
    private final ObjectProperty<Source> source = new SimpleObjectProperty<>(Source.ONLINE);
    private final ObjectProperty<BoardFamily> family = new SimpleObjectProperty<>(BoardFamily.ESP32);
    private final ObservableList<Board> boards = FXCollections.observableArrayList();
    private final ObjectProperty<Board> selectedBoard = new SimpleObjectProperty<>();
    private final BooleanProperty includePreviews = new SimpleBooleanProperty(false);
    private final ObservableList<FirmwareImage> images = FXCollections.observableArrayList();
    private final ObjectProperty<FirmwareImage> selectedImage = new SimpleObjectProperty<>();
    private final ObjectProperty<Path> localFolder = new SimpleObjectProperty<>();
    private final ObservableList<Path> localImages = FXCollections.observableArrayList();
    private final ObjectProperty<Path> selectedLocalImage = new SimpleObjectProperty<>();

    // Flashing options
    private final ObjectProperty<Optional<ChipFamily>> chip = new SimpleObjectProperty<>(Optional.empty());
    private final BooleanProperty eraseFirst = new SimpleBooleanProperty(true);

    // Feedback
    private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.IDLE);
    private final ReadOnlyDoubleWrapper progress = new ReadOnlyDoubleWrapper(0);
    private final BooleanBinding canFlash;

    /** Every image of the selected board, before the preview filter is applied. */
    private List<FirmwareImage> allImages = List.of();

    public FirmwareViewModel(FirmwareCatalog catalog, FirmwareDownloader downloader, FlashService flashService,
                             DeviceViewModel device, ActivityLog log, AppThreads threads) {
        this.catalog = catalog;
        this.downloader = downloader;
        this.flashService = flashService;
        this.device = device;
        this.log = log;
        this.threads = threads;

        family.addListener((observable, previous, current) -> loadBoards());
        selectedBoard.addListener((observable, previous, current) -> loadImages());
        includePreviews.addListener((observable, previous, current) -> applyPreviewFilter());

        canFlash = Bindings.createBooleanBinding(
                () -> !busy.get() && device.selectedPortProperty().get() != null && chosenImageExists(),
                busy, device.selectedPortProperty(), source, selectedImage, selectedLocalImage);
    }

    private boolean chosenImageExists() {
        return source.get() == Source.ONLINE ? selectedImage.get() != null : selectedLocalImage.get() != null;
    }

    // ------------------------------------------------------------------ properties

    public ObjectProperty<Source> sourceProperty() {
        return source;
    }

    public ObjectProperty<BoardFamily> familyProperty() {
        return family;
    }

    public ObservableList<Board> boards() {
        return boards;
    }

    public ObjectProperty<Board> selectedBoardProperty() {
        return selectedBoard;
    }

    public BooleanProperty includePreviewsProperty() {
        return includePreviews;
    }

    public ObservableList<FirmwareImage> images() {
        return images;
    }

    public ObjectProperty<FirmwareImage> selectedImageProperty() {
        return selectedImage;
    }

    public ObjectProperty<Path> localFolderProperty() {
        return localFolder;
    }

    public ObservableList<Path> localImages() {
        return localImages;
    }

    public ObjectProperty<Path> selectedLocalImageProperty() {
        return selectedLocalImage;
    }

    /** Chip family to flash; an empty value means "detect automatically". */
    public ObjectProperty<Optional<ChipFamily>> chipProperty() {
        return chip;
    }

    public BooleanProperty eraseFirstProperty() {
        return eraseFirst;
    }

    public ReadOnlyBooleanProperty busyProperty() {
        return busy.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** Progress of the current operation (0.0 - 1.0) or {@link #INDETERMINATE}. */
    public ReadOnlyDoubleProperty progressProperty() {
        return progress.getReadOnlyProperty();
    }

    /** True when a board and an image are selected and no operation is running. */
    public BooleanBinding canFlashBinding() {
        return canFlash;
    }

    // ------------------------------------------------------------------ catalog

    /** Downloads the list of boards of the selected family. */
    public void loadBoards() {
        BoardFamily requestedFamily = family.get();
        begin(Status.LOADING_BOARDS);
        threads.background().execute(() -> {
            try {
                List<Board> loaded = catalog.listBoards(requestedFamily);
                threads.ui().execute(() -> {
                    finish(Status.IDLE);
                    boards.setAll(loaded);
                    selectedBoard.set(defaultBoard(loaded));
                });
            } catch (IOException e) {
                fail("Could not load the board list from micropython.org", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** The generic board is the right choice for most development kits, so it is preselected. */
    private static Board defaultBoard(List<Board> candidates) {
        return candidates.stream()
                .filter(board -> board.id().endsWith("_GENERIC"))
                .findFirst()
                .orElse(candidates.isEmpty() ? null : candidates.get(0));
    }

    private void loadImages() {
        Board board = selectedBoard.get();
        allImages = List.of();
        applyPreviewFilter();
        if (board == null) {
            return;
        }
        begin(Status.LOADING_IMAGES);
        threads.background().execute(() -> {
            try {
                List<FirmwareImage> loaded = catalog.listFirmwareImages(board);
                threads.ui().execute(() -> {
                    finish(Status.IDLE);
                    // Ignore the answer if the user picked another board in the meantime.
                    if (board.equals(selectedBoard.get())) {
                        allImages = loaded;
                        applyPreviewFilter();
                    }
                });
            } catch (IOException e) {
                fail("Could not load the firmware list of " + board.id(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void applyPreviewFilter() {
        List<FirmwareImage> visible = allImages.stream()
                .filter(image -> includePreviews.get() || !image.details().isPreview())
                .toList();
        images.setAll(visible);
        selectedImage.set(visible.isEmpty() ? null : visible.get(0));
    }

    /** Uses the {@code .bin} files of a local folder as firmware candidates. */
    public void chooseLocalFolder(Path folder) {
        try {
            List<Path> found = LocalFirmwareFolder.listImages(folder);
            localFolder.set(folder);
            localImages.setAll(found);
            // File names start with the build date, so the last one is the newest.
            selectedLocalImage.set(found.isEmpty() ? null : found.get(found.size() - 1));
        } catch (IOException e) {
            LOG.warn("Could not read folder {}", folder, e);
            log.append("Could not read folder " + folder + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ flashing

    /** Downloads the image if needed and flashes it to the selected board. */
    public void flash() {
        if (!canFlash.get()) {
            return;
        }
        SerialPortInfo port = device.selectedPortProperty().get();
        Source chosenSource = source.get();
        FirmwareImage onlineImage = selectedImage.get();
        Path localImage = selectedLocalImage.get();
        Optional<ChipFamily> chosenChip = chip.get();
        boolean erase = eraseFirst.get();

        begin(chosenSource == Source.ONLINE ? Status.DOWNLOADING : Status.PREPARING_TOOLS);
        device.beginExclusiveUse(); // esptool needs the serial port for itself
        threads.background().execute(() -> {
            boolean succeeded = false;
            try {
                Path firmware = chosenSource == Source.ONLINE
                        ? downloader.fetch(onlineImage, this::publishProgress)
                        : localImage;
                log.append("Firmware: " + firmware);
                FlashRequest request = new FlashRequest(port.systemName(), firmware, chosenChip, erase,
                        EsptoolCommands.DEFAULT_FLASH_BAUD);
                ChipFamily flashed = flashService.flash(request, new FlashFeedback());
                log.append("Done: " + firmware.getFileName() + " written to " + flashed.displayName()
                        + " on " + port.systemName());
                succeeded = true;
            } catch (IOException | FlashException e) {
                LOG.warn("Flashing failed", e);
                log.append("ERROR: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                Status result = succeeded ? Status.DONE : Status.FAILED;
                threads.ui().execute(() -> {
                    finish(result);
                    device.endExclusiveUse(true);
                });
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private void begin(Status newStatus) {
        busy.set(true);
        status.set(newStatus);
        progress.set(INDETERMINATE);
    }

    private void finish(Status newStatus) {
        busy.set(false);
        status.set(newStatus);
        progress.set(newStatus == Status.DONE ? 1.0 : 0.0);
    }

    private void fail(String message, Exception cause) {
        LOG.warn(message, cause);
        log.append("ERROR: " + message + " (" + cause.getMessage() + ")");
        threads.ui().execute(() -> finish(Status.FAILED));
    }

    private void publishProgress(double fraction) {
        threads.ui().execute(() -> progress.set(fraction));
    }

    /** Translates the callbacks of {@link FlashService} (background thread) into property updates. */
    private final class FlashFeedback implements FlashListener {

        @Override
        public void onStep(Step step) {
            Status stepStatus = switch (step) {
                case PREPARING_TOOLS -> Status.PREPARING_TOOLS;
                case DETECTING_CHIP -> Status.DETECTING_CHIP;
                case ERASING -> Status.ERASING;
                case WRITING -> Status.WRITING;
            };
            threads.ui().execute(() -> {
                status.set(stepStatus);
                progress.set(INDETERMINATE);
            });
        }

        @Override
        public void onLog(String line) {
            log.append(line);
        }

        @Override
        public void onProgress(double fraction) {
            publishProgress(fraction);
        }
    }
}
