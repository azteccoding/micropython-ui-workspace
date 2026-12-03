package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.terminal.KeyMapper;
import dev.mpytester.terminal.TerminalBuffer;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.DeviceViewModel;
import dev.mpytester.ui.viewmodel.DeviceViewModel.ConnectionState;
import dev.mpytester.ui.viewmodel.ReplViewModel;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/**
 * Interactive MicroPython prompt.
 *
 * <p>The text area works as a raw terminal: it never edits its own content. Key strokes are
 * sent to the board and whatever the board echoes back is displayed, exactly like PuTTY or
 * {@code mpremote} would do. This keeps MicroPython's own line editing, history (arrow keys),
 * tab completion and paste mode working.
 */
public final class ReplView extends BorderPane {

    /** Scrollback limit; older output is discarded to keep the text area responsive. */
    private static final int MAX_CHARACTERS = 150_000;

    private final ReplViewModel viewModel;
    private final TextArea screen = new TextArea();
    /** Offset inside the text area where the terminal's current (still editable) line starts. */
    private int currentLineStart;
    /** Set while this class modifies the text area, so that the formatter lets the change pass. */
    private boolean updatingScreen;

    public ReplView(ReplViewModel viewModel, DeviceViewModel device) {
        this.viewModel = viewModel;

        configureScreen();
        setTop(createToolBar(device));
        setCenter(screen);
        BorderPane.setMargin(screen, new Insets(0, 12, 12, 12));

        viewModel.setScreenListener(this::render);
        // Start every connection with the cursor in the terminal, ready to type.
        device.stateProperty().addListener((observable, previous, current) -> {
            if (current == ConnectionState.CONNECTED) {
                screen.requestFocus();
            }
        });
    }

    private void configureScreen() {
        screen.getStyleClass().add("terminal");
        screen.setWrapText(true);
        screen.setPromptText(Messages.get("repl.placeholder"));
        // Reject every edit that does not come from render(): typing, pasting, drag and drop...
        screen.setTextFormatter(new TextFormatter<String>(
                change -> (updatingScreen || !change.isContentChange()) ? change : null));
        screen.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
        screen.addEventFilter(KeyEvent.KEY_TYPED, this::onKeyTyped);
    }

    private ToolBar createToolBar(DeviceViewModel device) {
        Button interrupt = toolButton("repl.interrupt", Material2MZ.STOP, viewModel::interrupt);
        Button softReset = toolButton("repl.softReset", Material2MZ.REFRESH, viewModel::softReset);
        Button hardReset = toolButton("repl.hardReset", Material2MZ.POWER_SETTINGS_NEW, viewModel::hardReset);
        Button paste = toolButton("repl.paste", Material2AL.CONTENT_PASTE, this::pasteClipboard);
        Button clear = toolButton("repl.clear", Material2AL.DELETE_SWEEP, this::clearScreen);

        var disconnected = device.stateProperty().isNotEqualTo(ConnectionState.CONNECTED);
        for (Button button : new Button[] {interrupt, softReset, hardReset, paste}) {
            button.disableProperty().bind(disconnected);
        }
        ToolBar toolBar = new ToolBar(interrupt, softReset, hardReset, paste, clear);
        toolBar.getStyleClass().add("repl-toolbar");
        return toolBar;
    }

    private Button toolButton(String messageKey, Ikon icon, Runnable action) {
        Button button = new Button(Messages.get(messageKey), new FontIcon(icon));
        button.getStyleClass().add(Styles.FLAT);
        button.setTooltip(new Tooltip(Messages.get(messageKey + ".tooltip")));
        button.setFocusTraversable(false); // keep the keyboard focus in the terminal
        button.setOnAction(event -> {
            action.run();
            screen.requestFocus();
        });
        return button;
    }

    // ------------------------------------------------------------------ keyboard

    private void onKeyPressed(KeyEvent event) {
        if (isCopyShortcut(event)) {
            screen.copy();
        } else if (isPasteShortcut(event)) {
            pasteClipboard();
        } else {
            Optional<String> input = KeyMapper.forKeyPressed(event.getCode(), event.isControlDown(), event.isAltDown());
            input.ifPresent(viewModel::sendInput);
        }
        // Always consumed: the text area must not move its caret or edit text on its own.
        event.consume();
    }

    private void onKeyTyped(KeyEvent event) {
        KeyMapper.forKeyTyped(event.getCharacter(), event.isControlDown(), event.isAltDown(), event.isMetaDown())
                .ifPresent(viewModel::sendInput);
        event.consume();
    }

    /** Ctrl+Shift+C always copies; plain Ctrl+C copies only when text is selected (otherwise it interrupts). */
    private boolean isCopyShortcut(KeyEvent event) {
        boolean ctrlC = event.isControlDown() && !event.isAltDown() && event.getCode() == KeyCode.C;
        return ctrlC && (event.isShiftDown() || !screen.getSelectedText().isEmpty());
    }

    /** Ctrl+V (with or without Shift) pastes; MicroPython itself has no use for that key. */
    private static boolean isPasteShortcut(KeyEvent event) {
        return event.isControlDown() && !event.isAltDown() && event.getCode() == KeyCode.V;
    }

    private void pasteClipboard() {
        viewModel.paste(Clipboard.getSystemClipboard().getString());
    }

    // ------------------------------------------------------------------ rendering

    /**
     * Brings the text area in sync with the terminal buffer. Finished lines are appended once;
     * only the current line, the one MicroPython is still editing, is replaced on every update.
     */
    private void render() {
        TerminalBuffer terminal = viewModel.terminal();
        String completedLines = terminal.drainCompletedLines();

        updatingScreen = true;
        try {
            screen.replaceText(currentLineStart, screen.getLength(), completedLines + terminal.currentLine());
            currentLineStart += completedLines.length();
            trimScrollback();
        } finally {
            updatingScreen = false;
        }
        screen.positionCaret(currentLineStart + terminal.cursorColumn());
    }

    private void trimScrollback() {
        int excess = screen.getLength() - MAX_CHARACTERS;
        if (excess <= 0) {
            return;
        }
        // Cut at a line boundary so that the first visible line is complete.
        int lineEnd = screen.getText().indexOf('\n', excess);
        int cut = Math.min(lineEnd < 0 ? excess : lineEnd + 1, currentLineStart);
        screen.deleteText(0, cut);
        currentLineStart -= cut;
    }

    /** Discards the scrollback but keeps the current line, so the prompt stays visible. */
    private void clearScreen() {
        TerminalBuffer terminal = viewModel.terminal();
        terminal.drainCompletedLines();
        updatingScreen = true;
        try {
            screen.setText(terminal.currentLine());
        } finally {
            updatingScreen = false;
        }
        currentLineStart = 0;
        screen.positionCaret(terminal.cursorColumn());
    }
}
