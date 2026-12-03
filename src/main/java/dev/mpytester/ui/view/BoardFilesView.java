package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.board.BoardFile;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.ActivityLog;
import dev.mpytester.ui.viewmodel.BoardFilesViewModel;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/**
 * "Board files" tab: the file tree of the board, transfers between the computer and the board,
 * and installation of MicroPython libraries with mip.
 */
public final class BoardFilesView extends HBox {

    private final BoardFilesViewModel viewModel;
    private final TreeView<BoardFile> tree = new TreeView<>();

    public BoardFilesView(BoardFilesViewModel viewModel, ActivityLog log) {
        this.viewModel = viewModel;

        configureTree();
        VBox files = FormLayout.section("board.section.files", createToolBar(), tree);
        VBox.setVgrow(files, Priority.ALWAYS);

        VBox form = FormLayout.formColumn(new VBox(16,
                files,
                FormLayout.section("board.section.library", createLibraryPane()),
                createStatusPane()));

        getChildren().addAll(form, new ActivityLogPane(log));
        setSpacing(16);
        setPadding(new Insets(16));
    }

    // ------------------------------------------------------------------ file tree

    private void configureTree() {
        tree.setCellFactory(view -> new BoardFileCell());
        tree.getSelectionModel().selectedItemProperty().addListener((observable, previous, current) ->
                viewModel.selectedFileProperty().set(current == null ? null : current.getValue()));
        viewModel.files().addListener((ListChangeListener<BoardFile>) change -> rebuildTree());
        VBox.setVgrow(tree, Priority.ALWAYS);
        rebuildTree();
    }

    /**
     * Rebuilds the tree from the flat listing of the view model. The listing places every
     * directory before its content, so a parent item always exists when a child arrives.
     */
    private void rebuildTree() {
        TreeItem<BoardFile> root = new TreeItem<>(BoardFile.root());
        root.setExpanded(true);
        Map<String, TreeItem<BoardFile>> itemsByPath = new HashMap<>();
        itemsByPath.put(BoardFile.ROOT_PATH, root);

        for (BoardFile file : viewModel.files()) {
            TreeItem<BoardFile> item = new TreeItem<>(file);
            item.setExpanded(true);
            itemsByPath.getOrDefault(file.parentPath(), root).getChildren().add(item);
            if (file.directory()) {
                itemsByPath.put(file.path(), item);
            }
        }
        tree.setRoot(root);
    }

    private Node createToolBar() {
        BooleanBinding notReady = viewModel.readyBinding().not();
        BooleanBinding noFileSelected = Bindings.createBooleanBinding(
                () -> viewModel.selectedFileProperty().get() == null
                        || viewModel.selectedFileProperty().get().directory(),
                viewModel.selectedFileProperty());
        BooleanBinding nothingToDelete = Bindings.createBooleanBinding(
                () -> viewModel.selectedFileProperty().get() == null
                        || viewModel.selectedFileProperty().get().isRoot(),
                viewModel.selectedFileProperty());

        Button refresh = toolButton("board.refresh", Material2MZ.REFRESH, viewModel::refresh);
        Button upload = toolButton("board.upload", Material2AL.CLOUD_UPLOAD, this::chooseFilesToUpload);
        Button newFolder = toolButton("board.newFolder", Material2AL.CREATE_NEW_FOLDER, this::askForFolderName);
        Button download = toolButton("board.download", Material2AL.GET_APP, this::chooseDownloadFolder);
        Button edit = toolButton("board.edit", Material2AL.EDIT, viewModel::editSelected);
        Button delete = toolButton("board.delete", Material2AL.DELETE, this::confirmDelete);

        refresh.disableProperty().bind(notReady);
        upload.disableProperty().bind(notReady);
        newFolder.disableProperty().bind(notReady);
        download.disableProperty().bind(notReady.or(noFileSelected));
        edit.disableProperty().bind(notReady.or(noFileSelected));
        delete.disableProperty().bind(notReady.or(nothingToDelete));
        upload.getStyleClass().add(Styles.ACCENT);

        return new FlowPane(8, 8, refresh, upload, newFolder, download, edit, delete);
    }

    private Button toolButton(String messageKey, Ikon icon, Runnable action) {
        Button button = new Button(Messages.get(messageKey), new FontIcon(icon));
        button.setTooltip(new Tooltip(Messages.get(messageKey + ".tooltip")));
        button.setOnAction(event -> action.run());
        return button;
    }

    // ------------------------------------------------------------------ dialogs

    private void chooseFilesToUpload() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(Messages.get("board.upload.tooltip"));
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(Messages.get("board.filter.python"), "*.py", "*.mpy"),
                new FileChooser.ExtensionFilter(Messages.get("board.filter.all"), "*.*"));
        List<File> chosen = chooser.showOpenMultipleDialog(getScene().getWindow());
        if (chosen != null) {
            viewModel.upload(chosen.stream().map(File::toPath).toList());
        }
    }

    private void askForFolderName() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle(Messages.get("board.newFolder"));
        dialog.setHeaderText(Messages.get("board.newFolder.tooltip"));
        dialog.showAndWait().ifPresent(viewModel::createDirectory);
    }

    private void chooseDownloadFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(Messages.get("board.download.tooltip"));
        File folder = chooser.showDialog(getScene().getWindow());
        if (folder != null) {
            viewModel.download(folder.toPath());
        }
    }

    private void confirmDelete() {
        BoardFile selected = viewModel.selectedFileProperty().get();
        if (selected == null) {
            return;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                Messages.get("board.delete.confirm", selected.path()), ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(getScene().getWindow());
        alert.setHeaderText(null);
        alert.showAndWait().filter(ButtonType.OK::equals).ifPresent(button -> viewModel.deleteSelected());
    }

    // ------------------------------------------------------------------ library and status

    private Node createLibraryPane() {
        TextField library = new TextField();
        library.setPromptText(Messages.get("board.library.prompt"));
        library.textProperty().bindBidirectional(viewModel.libraryProperty());
        library.setOnAction(event -> viewModel.installLibrary()); // Enter installs

        Button install = new Button(Messages.get("board.library.install"), new FontIcon(Material2AL.GET_APP));
        install.setMinWidth(Button.USE_PREF_SIZE);
        install.disableProperty().bind(viewModel.readyBinding().not().or(viewModel.libraryProperty().isEmpty()));
        install.setOnAction(event -> viewModel.installLibrary());

        Label hint = new Label(Messages.get("board.library.hint"));
        hint.setWrapText(true);
        hint.setMinHeight(USE_PREF_SIZE); // show every line instead of truncating the text
        hint.getStyleClass().add(Styles.TEXT_MUTED);

        return new VBox(8, new HBox(8, FormLayout.grow(library), install), hint);
    }

    private Node createStatusPane() {
        ProgressBar progress = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.visibleProperty().bind(viewModel.busyProperty());
        return new VBox(8, progress, new StatusLabel("board.status", viewModel.statusProperty()));
    }

    /** Shows an entry as an icon, its name and, for files, its size. */
    private static final class BoardFileCell extends TreeCell<BoardFile> {

        @Override
        protected void updateItem(BoardFile file, boolean empty) {
            super.updateItem(file, empty);
            if (empty || file == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            setText(file.directory() ? file.name() : file.name() + "  (" + formatSize(file.size()) + ")");
            setGraphic(new FontIcon(file.directory() ? Material2AL.FOLDER : Material2AL.INSERT_DRIVE_FILE));
        }

        private static String formatSize(long bytes) {
            return bytes < 1024 ? bytes + " B" : String.format("%.1f kB", bytes / 1024.0);
        }
    }
}
