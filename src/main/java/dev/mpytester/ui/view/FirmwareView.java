package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.firmware.Board;
import dev.mpytester.firmware.BoardFamily;
import dev.mpytester.firmware.FirmwareImage;
import dev.mpytester.flash.ChipFamily;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.ActivityLog;
import dev.mpytester.ui.viewmodel.FirmwareViewModel;
import dev.mpytester.ui.viewmodel.FirmwareViewModel.Source;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.util.StringConverter;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/** Firmware screen: pick an image, flash it and follow the progress in the activity log. */
public final class FirmwareView extends HBox {

    private final FirmwareViewModel viewModel;

    public FirmwareView(FirmwareViewModel viewModel, ActivityLog log) {
        this.viewModel = viewModel;

        VBox form = FormLayout.formColumn(new VBox(16,
                FormLayout.section("firmware.section.source",
                        createSourceSwitch(), createOnlinePane(), createLocalPane()),
                FormLayout.section("firmware.section.options", createOptionsPane()),
                createFlashPane()));

        getChildren().addAll(form, new ActivityLogPane(log));
        setSpacing(16);
        setPadding(new Insets(16));
    }

    // ------------------------------------------------------------------ image source

    /** Two mutually exclusive buttons: "micropython.org" and "Local folder". */
    private Node createSourceSwitch() {
        ToggleButton online = new ToggleButton(Messages.get("firmware.source.online"),
                new FontIcon(Material2AL.CLOUD_DOWNLOAD));
        ToggleButton local = new ToggleButton(Messages.get("firmware.source.local"),
                new FontIcon(Material2AL.FOLDER_OPEN));
        online.getStyleClass().add(Styles.LEFT_PILL);
        local.getStyleClass().add(Styles.RIGHT_PILL);

        ToggleGroup group = new ToggleGroup();
        online.setToggleGroup(group);
        local.setToggleGroup(group);
        online.setUserData(Source.ONLINE);
        local.setUserData(Source.LOCAL_FOLDER);
        group.selectToggle(viewModel.sourceProperty().get() == Source.ONLINE ? online : local);
        group.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null) {
                group.selectToggle(previous); // one of the two must always stay selected
            } else {
                viewModel.sourceProperty().set((Source) current.getUserData());
            }
        });

        HBox box = new HBox(online, local);
        box.disableProperty().bind(viewModel.busyProperty());
        return box;
    }

    private Node createOnlinePane() {
        ComboBox<BoardFamily> family = new ComboBox<>(FXCollections.observableArrayList(BoardFamily.values()));
        family.valueProperty().bindBidirectional(viewModel.familyProperty());

        ComboBox<Board> board = new ComboBox<>(viewModel.boards());
        board.valueProperty().bindBidirectional(viewModel.selectedBoardProperty());
        board.setPromptText(Messages.get("firmware.board.prompt"));

        Button reload = new Button(null, new FontIcon(Material2MZ.REFRESH));
        reload.getStyleClass().add(Styles.BUTTON_ICON);
        reload.setOnAction(event -> viewModel.loadBoards());

        ComboBox<FirmwareImage> version = new ComboBox<>(viewModel.images());
        version.valueProperty().bindBidirectional(viewModel.selectedImageProperty());
        version.setPromptText(Messages.get("firmware.version.prompt"));

        CheckBox previews = new CheckBox(Messages.get("firmware.previews"));
        previews.selectedProperty().bindBidirectional(viewModel.includePreviewsProperty());
        previews.setWrapText(true);

        GridPane grid = FormLayout.grid();
        FormLayout.addRow(grid, 0, "firmware.family", family);
        FormLayout.addRow(grid, 1, "firmware.board", new HBox(8, FormLayout.grow(board), reload));
        FormLayout.addRow(grid, 2, "firmware.version", version);
        grid.add(previews, 1, 3);

        showOnlyFor(grid, Source.ONLINE);
        return grid;
    }

    private Node createLocalPane() {
        TextField folder = new TextField();
        folder.setEditable(false);
        folder.setPromptText(Messages.get("firmware.folder.prompt"));
        folder.textProperty().bind(Bindings.createStringBinding(
                () -> Optional.ofNullable(viewModel.localFolderProperty().get()).map(Path::toString).orElse(""),
                viewModel.localFolderProperty()));

        Button browse = new Button(Messages.get("firmware.folder.browse"), new FontIcon(Material2AL.FOLDER_OPEN));
        browse.setMinWidth(Button.USE_PREF_SIZE);
        browse.setOnAction(event -> browseForFolder());

        ComboBox<Path> file = new ComboBox<>(viewModel.localImages());
        file.valueProperty().bindBidirectional(viewModel.selectedLocalImageProperty());
        file.setPromptText(Messages.get("firmware.file.prompt"));
        file.setConverter(new FileNameConverter());

        GridPane grid = FormLayout.grid();
        FormLayout.addRow(grid, 0, "firmware.folder", new HBox(8, FormLayout.grow(folder), browse));
        FormLayout.addRow(grid, 1, "firmware.file", file);

        showOnlyFor(grid, Source.LOCAL_FOLDER);
        return grid;
    }

    private void browseForFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(Messages.get("firmware.folder.browse"));
        Path current = viewModel.localFolderProperty().get();
        if (current != null && current.toFile().isDirectory()) {
            chooser.setInitialDirectory(current.toFile());
        }
        File chosen = chooser.showDialog(getScene().getWindow());
        if (chosen != null) {
            viewModel.chooseLocalFolder(chosen.toPath());
        }
    }

    /** Makes a pane visible (and part of the layout) only while the given source is selected. */
    private void showOnlyFor(Node pane, Source source) {
        pane.visibleProperty().bind(viewModel.sourceProperty().isEqualTo(source));
        pane.managedProperty().bind(pane.visibleProperty());
        pane.disableProperty().bind(viewModel.busyProperty());
    }

    // ------------------------------------------------------------------ options and action

    private Node createOptionsPane() {
        List<Optional<ChipFamily>> choices = new ArrayList<>();
        choices.add(Optional.empty()); // automatic detection
        for (ChipFamily family : ChipFamily.values()) {
            choices.add(Optional.of(family));
        }
        ComboBox<Optional<ChipFamily>> chip = new ComboBox<>(FXCollections.observableArrayList(choices));
        chip.setConverter(new ChipChoiceConverter());
        chip.valueProperty().bindBidirectional(viewModel.chipProperty());

        CheckBox erase = new CheckBox(Messages.get("firmware.erase"));
        erase.selectedProperty().bindBidirectional(viewModel.eraseFirstProperty());
        erase.setWrapText(true);

        GridPane grid = FormLayout.grid();
        FormLayout.addRow(grid, 0, "firmware.chip", chip);
        grid.add(erase, 1, 1);
        grid.disableProperty().bind(viewModel.busyProperty());
        return grid;
    }

    private Node createFlashPane() {
        Button flash = new Button(Messages.get("firmware.flash"), new FontIcon(Material2AL.FLASH_ON));
        flash.getStyleClass().addAll(Styles.ACCENT, Styles.LARGE);
        flash.setMaxWidth(Double.MAX_VALUE);
        flash.disableProperty().bind(viewModel.canFlashBinding().not());
        flash.setOnAction(event -> viewModel.flash());

        ProgressBar progress = new ProgressBar();
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.progressProperty().bind(viewModel.progressProperty());
        progress.visibleProperty().bind(viewModel.busyProperty());

        StatusLabel status = new StatusLabel("firmware.status", viewModel.statusProperty());

        return new VBox(10, flash, progress, status);
    }

    // ------------------------------------------------------------------ converters

    /** Shows only the file name of a firmware path. */
    private static final class FileNameConverter extends StringConverter<Path> {

        @Override
        public String toString(Path path) {
            return path == null ? "" : path.getFileName().toString();
        }

        @Override
        public Path fromString(String text) {
            throw new UnsupportedOperationException("The combo box is not editable");
        }
    }

    /** Shows the chip name, or "Automatic" for the empty choice. */
    private static final class ChipChoiceConverter extends StringConverter<Optional<ChipFamily>> {

        @Override
        public String toString(Optional<ChipFamily> choice) {
            if (choice == null || choice.isEmpty()) {
                return Messages.get("firmware.chip.auto");
            }
            ChipFamily family = choice.get();
            return String.format("%s (0x%x)", family.displayName(), family.firmwareOffset());
        }

        @Override
        public Optional<ChipFamily> fromString(String text) {
            throw new UnsupportedOperationException("The combo box is not editable");
        }
    }
}
