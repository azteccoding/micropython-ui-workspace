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
import dev.mpytester.ui.viewmodel.FirmwareViewModel.Status;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.util.StringConverter;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/** Firmware screen: pick an image, flash it and follow the progress in the activity log. */
public final class FirmwareView extends HBox {

    private static final double FORM_WIDTH = 440;
    private static final double LABEL_COLUMN_WIDTH = 110;

    private final FirmwareViewModel viewModel;

    public FirmwareView(FirmwareViewModel viewModel, ActivityLog log) {
        this.viewModel = viewModel;

        VBox form = new VBox(16,
                section("firmware.section.source", createSourceSwitch(), createOnlinePane(), createLocalPane()),
                section("firmware.section.options", createOptionsPane()),
                createFlashPane());
        form.setMinWidth(FORM_WIDTH);
        form.setMaxWidth(FORM_WIDTH);

        Node logPane = createLogPane(log);
        HBox.setHgrow(logPane, Priority.ALWAYS);

        getChildren().addAll(form, logPane);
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

        GridPane grid = formGrid();
        addRow(grid, 0, "firmware.family", family);
        addRow(grid, 1, "firmware.board", new HBox(8, grow(board), reload));
        addRow(grid, 2, "firmware.version", version);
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

        GridPane grid = formGrid();
        addRow(grid, 0, "firmware.folder", new HBox(8, grow(folder), browse));
        addRow(grid, 1, "firmware.file", file);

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

        GridPane grid = formGrid();
        addRow(grid, 0, "firmware.chip", chip);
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

        Label status = new Label();
        status.setWrapText(true);
        status.textProperty().bind(Bindings.createStringBinding(
                () -> Messages.get("firmware.status." + viewModel.statusProperty().get().name().toLowerCase()),
                viewModel.statusProperty()));
        viewModel.statusProperty().addListener((observable, previous, current) -> {
            status.getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER);
            if (current == Status.DONE) {
                status.getStyleClass().add(Styles.SUCCESS);
            } else if (current == Status.FAILED) {
                status.getStyleClass().add(Styles.DANGER);
            }
        });

        return new VBox(10, flash, progress, status);
    }

    private Node createLogPane(ActivityLog log) {
        Label title = new Label(Messages.get("firmware.log"));
        title.getStyleClass().add(Styles.TEXT_BOLD);

        Button clear = new Button(null, new FontIcon(Material2AL.DELETE_SWEEP));
        clear.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        clear.setOnAction(event -> log.clear());

        TextArea output = new TextArea();
        output.setEditable(false);
        output.setWrapText(true);
        output.getStyleClass().add("activity-log");
        // Follow the output: move to the end every time a line is added.
        log.textProperty().addListener((observable, previous, current) -> {
            output.setText(current);
            output.positionCaret(current.length());
        });
        output.setText(log.textProperty().get());
        VBox.setVgrow(output, Priority.ALWAYS);

        HBox header = new HBox(title, new atlantafx.base.controls.Spacer(), clear);
        header.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, header, output);
    }

    // ------------------------------------------------------------------ layout helpers

    private static VBox section(String titleKey, Node... content) {
        Label title = new Label(Messages.get(titleKey));
        title.getStyleClass().add(Styles.TEXT_BOLD);
        VBox box = new VBox(10, title);
        box.getChildren().addAll(content);
        box.getStyleClass().add("form-section");
        return box;
    }

    private static GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        return grid;
    }

    private static void addRow(GridPane grid, int row, String labelKey, Node field) {
        Label label = new Label(Messages.get(labelKey));
        label.setMinWidth(LABEL_COLUMN_WIDTH);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        if (field instanceof ComboBox<?> comboBox) {
            comboBox.setMaxWidth(Double.MAX_VALUE);
        }
    }

    private static <T extends Node> T grow(T node) {
        HBox.setHgrow(node, Priority.ALWAYS);
        if (node instanceof ComboBox<?> comboBox) {
            comboBox.setMaxWidth(Double.MAX_VALUE);
        }
        return node;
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
