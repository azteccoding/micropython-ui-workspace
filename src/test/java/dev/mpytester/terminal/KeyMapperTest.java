package dev.mpytester.terminal;

import static org.assertj.core.api.Assertions.assertThat;

import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

class KeyMapperTest {

    @Test
    void specialKeysMapToTerminalSequences() {
        assertThat(KeyMapper.forKeyPressed(KeyCode.ENTER, false, false)).contains("\r");
        assertThat(KeyMapper.forKeyPressed(KeyCode.BACK_SPACE, false, false)).contains("\u007f");
        assertThat(KeyMapper.forKeyPressed(KeyCode.TAB, false, false)).contains("\t");
        assertThat(KeyMapper.forKeyPressed(KeyCode.UP, false, false)).contains("\u001b[A");
        assertThat(KeyMapper.forKeyPressed(KeyCode.LEFT, false, false)).contains("\u001b[D");
    }

    @Test
    void controlLettersMapToControlCharacters() {
        assertThat(KeyMapper.forKeyPressed(KeyCode.C, true, false)).contains(KeyMapper.INTERRUPT);
        assertThat(KeyMapper.forKeyPressed(KeyCode.D, true, false)).contains(KeyMapper.SOFT_RESET);
        assertThat(KeyMapper.forKeyPressed(KeyCode.E, true, false)).contains("\u0005"); // paste mode
    }

    @Test
    void plainLettersAreLeftToTheTypedEvent() {
        assertThat(KeyMapper.forKeyPressed(KeyCode.A, false, false)).isEmpty();
        assertThat(KeyMapper.forKeyPressed(KeyCode.SHIFT, false, false)).isEmpty();
    }

    @Test
    void typedCharactersAreSentAsIs() {
        assertThat(KeyMapper.forKeyTyped("a", false, false, false)).contains("a");
        assertThat(KeyMapper.forKeyTyped("ñ", false, false, false)).contains("ñ");
    }

    @Test
    void altGrCharactersPassThrough() {
        // On Windows AltGr is reported as Ctrl+Alt; AltGr+Q types '@' on a Spanish keyboard.
        assertThat(KeyMapper.forKeyTyped("@", true, true, false)).contains("@");
        assertThat(KeyMapper.forKeyPressed(KeyCode.Q, true, true)).isEmpty();
    }

    @Test
    void shortcutsAndControlCharactersAreNotTyped() {
        assertThat(KeyMapper.forKeyTyped("c", true, false, false)).isEmpty();
        assertThat(KeyMapper.forKeyTyped("\r", false, false, false)).isEmpty();
        assertThat(KeyMapper.forKeyTyped("\b", false, false, false)).isEmpty();
        assertThat(KeyMapper.forKeyTyped("\u007f", false, false, false)).isEmpty();
        assertThat(KeyMapper.forKeyTyped("", false, false, false)).isEmpty();
    }

    @Test
    void pastedLineBreaksBecomeCarriageReturns() {
        assertThat(KeyMapper.forPastedText("a = 1\r\nb = 2\nprint(a + b)")).isEqualTo("a = 1\rb = 2\rprint(a + b)");
    }
}
