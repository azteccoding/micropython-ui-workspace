package dev.mpytester.ui.view;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.EditorViewModel;
import dev.mpytester.ui.viewmodel.EditorViewModel.Status;
import java.io.File;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.effect.BlendMode;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Path;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/**
 * Editor tab: a quick editor for one file of the board, styled as a green-on-black terminal.
 * Every file being edited has its own tab.
 *
 * <p>It opens from the "Edit" button of the board files tab and is meant for small fixes that
 * are sent straight back to the board.
 */
public final class EditorView extends VBox {

    /** Width in pixels of the blinking caret; the JavaFX default is 1. */
    private static final double CARET_WIDTH = 5;

    /** Space in pixels left between the previous character and the caret. */
    private static final double CARET_GAP = 1;

    private static final KeyCombination UPLOAD_SHORTCUT =
            new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);

    private final EditorViewModel viewModel;
    private final TextArea editor = new TextArea();
    private Runnable onBackToBoardFiles = () -> { };
    private Runnable onClosed = () -> { };
    private boolean caretThickened;

    public EditorView(EditorViewModel viewModel) {
        this.viewModel = viewModel;

        configureEditor();
        getChildren().addAll(createToolBar(), createLocationLabel(), editor, createStatusLabel());
        setSpacing(10);
        setPadding(new Insets(16));
    }

    /** Sets what the "Back to board files" button does; the document stays open. */
    public void setOnBackToBoardFiles(Runnable onBackToBoardFiles) {
        this.onBackToBoardFiles = onBackToBoardFiles;
    }

    /** Sets what happens after the document has been closed with the close button of the tab. */
    public void setOnClosed(Runnable onClosed) {
        this.onClosed = onClosed;
    }

    /** Title for the tab of this editor: the file name, followed by a mark while it has changes. */
    public StringBinding titleBinding() {
        return Bindings.createStringBinding(
                () -> viewModel.fileNameProperty().get() + (viewModel.modifiedProperty().get() ? " *" : ""),
                viewModel.fileNameProperty(), viewModel.modifiedProperty());
    }

    /** Focusing the tab content puts the caret in the text. */
    @Override
    public void requestFocus() {
        editor.requestFocus();
    }

    // ------------------------------------------------------------------ text area

    private void configureEditor() {
        editor.getStyleClass().add("matrix-editor");
        editor.textProperty().bindBidirectional(viewModel.textProperty());
        editor.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (UPLOAD_SHORTCUT.match(event)) {
                viewModel.uploadToBoard();
                event.consume();
            }
        });
        // The caret only exists once the skins of the text area and of its inner scroll pane
        // have built their nodes, which takes a few layout passes after the tab is first shown.
        editor.skinProperty().addListener((observable, previous, current) -> caretThickened = false);
        editor.needsLayoutProperty().addListener((observable, previous, current) -> thickenCaret());
        editor.setStyle("-fx-font-family: \"" + MonospaceFont.family() + "\";");
        VBox.setVgrow(editor, Priority.ALWAYS);
    }

    /**
     * Makes the caret thicker and places it right after the previous character. JavaFX offers no style for it: the caret is the only
     * {@link Path} placed directly inside the content region of the text area. It keeps
     * blinking because the skin animates its opacity, and stays green because its colour
     * follows the text colour.
     */
    private void thickenCaret() {
        if (!caretThickened && editor.lookup(".content") instanceof Parent content) {
            for (Node child : content.getChildrenUnmodifiable()) {
                if (child instanceof Path caret) {
                    caret.setStrokeWidth(CARET_WIDTH);
                    caret.setStrokeLineCap(StrokeLineCap.BUTT);
                    // A stroke is centred on its line, so half of a wide caret would cover the
                    // character just typed. Shifting it puts the whole caret after that character.
                    caret.setTranslateX(CARET_WIDTH / 2 + CARET_GAP);
                    // Where the caret overlaps the next character, show that character in
                    // black instead of hiding it, like the block cursor of a terminal.
                    caret.setBlendMode(BlendMode.DIFFERENCE);
                    caretThickened = true;
                }
            }
        }
    }

    // ------------------------------------------------------------------ tool bar and labels

    private Node createToolBar() {
        Button upload = toolButton("editor.upload", Material2AL.CLOUD_UPLOAD, viewModel::uploadToBoard);
        Button save = toolButton("editor.save", Material2MZ.SAVE, this::chooseFileToSave);
        Button back = toolButton("editor.back", Material2AL.ARROW_BACK, () -> onBackToBoardFiles.run());
        Button discard = toolButton("editor.discard", Material2MZ.UNDO, viewModel::discardChanges);

        upload.getStyleClass().add(Styles.ACCENT);
        upload.disableProperty().bind(viewModel.canUploadBinding().not());
        save.disableProperty().bind(viewModel.fileNameProperty().isEmpty());
        discard.disableProperty().bind(viewModel.modifiedProperty().not());

        HBox toolBar = new HBox(8, upload, save, discard, new Spacer(), back);
        toolBar.setAlignment(Pos.CENTER_LEFT);
        return toolBar;
    }

    private Button toolButton(String messageKey, Ikon icon, Runnable action) {
        Button button = new Button(Messages.get(messageKey), new FontIcon(icon));
        button.setTooltip(new Tooltip(Messages.get(messageKey + ".tooltip")));
        button.setMinWidth(USE_PREF_SIZE);
        button.setOnAction(event -> action.run());
        return button;
    }

    /** Shows where the text goes when uploaded, e.g. {@code /lib/config.py (modified)}. */
    private Node createLocationLabel() {
        Label location = new Label();
        location.getStyleClass().add(Styles.TEXT_MUTED);
        location.textProperty().bind(Bindings.createStringBinding(this::describeLocation,
                viewModel.fileNameProperty(), viewModel.boardDirectoryProperty(), viewModel.modifiedProperty()));
        return location;
    }

    private String describeLocation() {
        String text = Messages.get("editor.location", viewModel.boardPath());
        return viewModel.modifiedProperty().get() ? text + "  (" + Messages.get("editor.modified") + ")" : text;
    }

    private Node createStatusLabel() {
        Label status = new Label();
        status.setWrapText(true);
        status.setMinHeight(USE_PREF_SIZE);
        viewModel.statusProperty().addListener((observable, previous, current) -> showStatus(status, current));
        showStatus(status, viewModel.statusProperty().get());
        return status;
    }

    private void showStatus(Label label, Status status) {
        label.setText(Messages.get("editor.status." + status.name().toLowerCase(),
                viewModel.localFileProperty().get()));
        label.getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER);
        if (status == Status.DONE || status == Status.SAVED) {
            label.getStyleClass().add(Styles.SUCCESS);
        } else if (status == Status.FAILED) {
            label.getStyleClass().add(Styles.DANGER);
        }
    }

    // ------------------------------------------------------------------ dialogs

    /**
     * Closes the document and leaves the tab; used by the close button of the tab. Changes that were not uploaded would be lost, so in that
     * case the user is asked first.
     */
    public void close() {
        if (viewModel.modifiedProperty().get()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, Messages.get("editor.close.confirm"),
                    ButtonType.OK, ButtonType.CANCEL);
            alert.initOwner(getScene().getWindow());
            alert.setHeaderText(null);
            if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
                return;
            }
        }
        viewModel.close();
        onClosed.run();
    }

    private void chooseFileToSave() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(Messages.get("editor.save.title"));
        chooser.setInitialFileName(viewModel.fileNameProperty().get());
        java.nio.file.Path previous = viewModel.localFileProperty().get();
        if (previous != null && previous.getParent() != null) {
            chooser.setInitialDirectory(previous.getParent().toFile());
        }
        File chosen = chooser.showSaveDialog(getScene().getWindow());
        if (chosen != null) {
            viewModel.saveAs(chosen.toPath());
        }
    }
}
