package dev.mpytester.terminal;

import java.util.Map;
import java.util.Optional;
import javafx.scene.input.KeyCode;

/**
 * Translates keyboard input into the characters a serial terminal sends to the board.
 *
 * <p>JavaFX reports a key stroke twice: as a "pressed" event carrying a {@link KeyCode}, and,
 * for keys that produce text, as a "typed" event carrying the character. Special keys are
 * handled from the first kind and printable characters from the second, so that each key
 * stroke is sent exactly once and keyboard layouts (including dead keys) are respected.
 */
public final class KeyMapper {

    public static final String INTERRUPT = "\u0003";  // Ctrl-C: stop the running program
    public static final String SOFT_RESET = "\u0004"; // Ctrl-D: soft reset MicroPython

    private static final String ESCAPE = "\u001b";
    private static final char DELETE_CHARACTER = '\u007f';

    private static final Map<KeyCode, String> SPECIAL_KEYS = Map.ofEntries(
            Map.entry(KeyCode.ENTER, "\r"),
            Map.entry(KeyCode.BACK_SPACE, String.valueOf(DELETE_CHARACTER)),
            Map.entry(KeyCode.TAB, "\t"),
            Map.entry(KeyCode.ESCAPE, ESCAPE),
            Map.entry(KeyCode.UP, ESCAPE + "[A"),
            Map.entry(KeyCode.DOWN, ESCAPE + "[B"),
            Map.entry(KeyCode.RIGHT, ESCAPE + "[C"),
            Map.entry(KeyCode.LEFT, ESCAPE + "[D"),
            Map.entry(KeyCode.HOME, ESCAPE + "[H"),
            Map.entry(KeyCode.END, ESCAPE + "[F"),
            Map.entry(KeyCode.DELETE, ESCAPE + "[3~"));

    private KeyMapper() {
    }

    /**
     * Maps a "key pressed" event.
     *
     * @return the characters to send, or empty when the key produces nothing by itself
     */
    public static Optional<String> forKeyPressed(KeyCode code, boolean controlDown, boolean altDown) {
        // Ctrl+A .. Ctrl+Z are the ASCII control characters 1..26 (Ctrl-C, Ctrl-D, Ctrl-E...).
        // Ctrl+Alt is excluded because Windows reports the AltGr key that way.
        if (controlDown && !altDown && code.isLetterKey()) {
            char control = (char) (code.getCode() - 'A' + 1);
            return Optional.of(String.valueOf(control));
        }
        return Optional.ofNullable(SPECIAL_KEYS.get(code));
    }

    /**
     * Maps a "key typed" event.
     *
     * @param character text carried by the event
     * @return the text to send, or empty for control characters and keyboard shortcuts
     */
    public static Optional<String> forKeyTyped(String character, boolean controlDown, boolean altDown,
                                               boolean metaDown) {
        if (character == null || character.isEmpty() || metaDown) {
            return Optional.empty();
        }
        // AltGr combinations (Ctrl+Alt on Windows) type real characters such as @ or \ on
        // Spanish keyboards, so they must go through; plain Ctrl or Alt shortcuts must not.
        boolean isAltGr = controlDown && altDown;
        if ((controlDown || altDown) && !isAltGr) {
            return Optional.empty();
        }
        char first = character.charAt(0);
        if (first < ' ' || first == DELETE_CHARACTER) {
            return Optional.empty(); // already handled as a special key
        }
        return Optional.of(character);
    }

    /** Converts pasted text to what a terminal would send: every line break becomes {@code \r}. */
    public static String forPastedText(String text) {
        return text.replace("\r\n", "\r").replace('\n', '\r');
    }
}
