package dev.mpytester.terminal;

/**
 * Minimal terminal emulator for the MicroPython REPL.
 *
 * <p>The REPL does its own line editing and echoes every key back, moving the cursor with
 * control characters and a few ANSI escape sequences. This class interprets that stream and
 * keeps the text a terminal would show:
 *
 * <ul>
 *   <li>{@code \r} moves the cursor to the start of the line, {@code \n} finishes the line;</li>
 *   <li>{@code \b} moves the cursor one column to the left;</li>
 *   <li>{@code ESC [ n D} / {@code ESC [ n C} move the cursor left / right;</li>
 *   <li>{@code ESC [ K} erases from the cursor to the end of the line;</li>
 *   <li>any other escape sequence (colours, etc.) is ignored.</li>
 * </ul>
 *
 * <p>Only the last line can change, so finished lines are handed over once through
 * {@link #drainCompletedLines()} and the view only ever has to redraw the current line.
 * The class is not thread-safe; it is meant to be confined to the UI thread.
 */
public final class TerminalBuffer {

    private static final char ESCAPE = '\u001b';
    private static final char BELL = '\u0007';

    private enum ParserState { TEXT, ESCAPE_SEEN, CONTROL_SEQUENCE }

    private final StringBuilder completedLines = new StringBuilder();
    private final StringBuilder currentLine = new StringBuilder();
    private final StringBuilder sequenceParameters = new StringBuilder();
    private int cursorColumn;
    private ParserState state = ParserState.TEXT;

    /** Feeds text received from the board into the terminal. */
    public void write(CharSequence text) {
        for (int i = 0; i < text.length(); i++) {
            accept(text.charAt(i));
        }
    }

    /**
     * Returns the lines finished since the previous call (each terminated by {@code \n})
     * and forgets them.
     */
    public String drainCompletedLines() {
        String lines = completedLines.toString();
        completedLines.setLength(0);
        return lines;
    }

    /** The line the cursor is on; it may still change. */
    public String currentLine() {
        return currentLine.toString();
    }

    /** Zero-based cursor position inside {@link #currentLine()}. */
    public int cursorColumn() {
        return cursorColumn;
    }

    private void accept(char c) {
        switch (state) {
            case TEXT -> acceptText(c);
            case ESCAPE_SEEN -> {
                sequenceParameters.setLength(0);
                state = (c == '[') ? ParserState.CONTROL_SEQUENCE : ParserState.TEXT;
            }
            case CONTROL_SEQUENCE -> acceptControlSequence(c);
        }
    }

    private void acceptText(char c) {
        switch (c) {
            case ESCAPE -> state = ParserState.ESCAPE_SEEN;
            case '\r' -> cursorColumn = 0;
            case '\n' -> {
                completedLines.append(currentLine).append('\n');
                currentLine.setLength(0);
                cursorColumn = 0;
            }
            case '\b' -> cursorColumn = Math.max(0, cursorColumn - 1);
            case BELL -> { /* nothing to show */ }
            default -> put(c);
        }
    }

    /** Writes a character at the cursor, overwriting what is there, like a real terminal. */
    private void put(char c) {
        if (c < ' ' && c != '\t') {
            return; // other control characters are not printable
        }
        if (cursorColumn < currentLine.length()) {
            currentLine.setCharAt(cursorColumn, c);
        } else {
            currentLine.append(c);
        }
        cursorColumn++;
    }

    /** Handles the characters following {@code ESC [}: parameters first, then one final letter. */
    private void acceptControlSequence(char c) {
        boolean isParameter = (c >= '0' && c <= '9') || c == ';' || c == '?';
        if (isParameter) {
            sequenceParameters.append(c);
            return;
        }
        state = ParserState.TEXT;
        switch (c) {
            case 'K' -> eraseInLine(parameter(0));
            case 'D' -> cursorColumn = Math.max(0, cursorColumn - parameter(1));
            case 'C' -> cursorColumn = Math.min(currentLine.length(), cursorColumn + parameter(1));
            default -> { /* unsupported sequence: ignore */ }
        }
    }

    private void eraseInLine(int mode) {
        switch (mode) {
            case 0 -> currentLine.setLength(Math.min(currentLine.length(), cursorColumn));
            case 1 -> {
                for (int i = 0; i < Math.min(cursorColumn, currentLine.length()); i++) {
                    currentLine.setCharAt(i, ' ');
                }
            }
            case 2 -> {
                currentLine.setLength(0);
                cursorColumn = 0;
            }
            default -> { /* unknown mode: ignore */ }
        }
    }

    /** First numeric parameter of the sequence being parsed, or the default when absent. */
    private int parameter(int defaultValue) {
        int end = sequenceParameters.indexOf(";");
        String first = end < 0 ? sequenceParameters.toString() : sequenceParameters.substring(0, end);
        try {
            return first.isEmpty() ? defaultValue : Integer.parseInt(first);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
