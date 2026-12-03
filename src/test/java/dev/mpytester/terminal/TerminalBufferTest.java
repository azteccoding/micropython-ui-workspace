package dev.mpytester.terminal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TerminalBufferTest {

    private static final String ESC = "\u001b";

    private final TerminalBuffer terminal = new TerminalBuffer();

    @Test
    void completedLinesAreDrainedOnce() {
        terminal.write("MicroPython v1.29.0\r\nType \"help()\"\r\n>>> ");

        assertThat(terminal.drainCompletedLines()).isEqualTo("MicroPython v1.29.0\nType \"help()\"\n");
        assertThat(terminal.drainCompletedLines()).isEmpty();
        assertThat(terminal.currentLine()).isEqualTo(">>> ");
        assertThat(terminal.cursorColumn()).isEqualTo(4);
    }

    @Test
    void backspaceIsEchoedAsCursorLeftAndEraseToEndOfLine() {
        terminal.write(">>> prinx");
        terminal.write("\b" + ESC + "[K"); // what MicroPython echoes for the backspace key
        terminal.write("t");

        assertThat(terminal.currentLine()).isEqualTo(">>> print");
        assertThat(terminal.cursorColumn()).isEqualTo(9);
    }

    @Test
    void carriageReturnMovesToLineStartAndOverwrites() {
        terminal.write("Writing 10%\rWriting 55%");

        assertThat(terminal.currentLine()).isEqualTo("Writing 55%");
    }

    @Test
    void cursorMovementSequencesAllowEditingInTheMiddleOfTheLine() {
        terminal.write(">>> abc");
        terminal.write(ESC + "[2D"); // cursor two columns left, now on 'b'
        assertThat(terminal.cursorColumn()).isEqualTo(5);

        terminal.write("X");
        assertThat(terminal.currentLine()).isEqualTo(">>> aXc");

        terminal.write(ESC + "[C"); // one column right, at the end of the line
        assertThat(terminal.cursorColumn()).isEqualTo(7);
    }

    @Test
    void cursorNeverLeavesTheLine() {
        terminal.write("ab" + ESC + "[10D");
        assertThat(terminal.cursorColumn()).isZero();

        terminal.write(ESC + "[10C");
        assertThat(terminal.cursorColumn()).isEqualTo(2);

        terminal.write("\r\b\b");
        assertThat(terminal.cursorColumn()).isZero();
    }

    @Test
    void historyRecallReplacesTheWholeLine() {
        terminal.write(">>> x");
        // Arrow-up echo: go back over the typed text, erase it and print the history entry.
        terminal.write("\b" + ESC + "[K" + "print(1)");

        assertThat(terminal.currentLine()).isEqualTo(">>> print(1)");
    }

    @Test
    void unsupportedEscapeSequencesAndControlCharactersAreIgnored() {
        terminal.write(ESC + "[1;32mgreen" + ESC + "[0m" + "\u0007" + "\u0000" + " text" + ESC + "=");

        assertThat(terminal.currentLine()).isEqualTo("green text");
    }

    @Test
    void escapeSequencesMaySpanSeveralWrites() {
        terminal.write("abc" + ESC);
        terminal.write("[");
        terminal.write("2");
        terminal.write("D");

        assertThat(terminal.cursorColumn()).isEqualTo(1);
    }

    @Test
    void eraseWholeLineResetsTheCursor() {
        terminal.write("abcdef" + ESC + "[2K");

        assertThat(terminal.currentLine()).isEmpty();
        assertThat(terminal.cursorColumn()).isZero();
    }
}
