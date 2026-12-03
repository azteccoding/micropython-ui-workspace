package dev.mpytester.board;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BoardFileListingParserTest {

    @Test
    void readsDirectoriesAndFilesInOrder() {
        String output = """
                MPT|F|139|/boot.py
                MPT|D|0|/lib
                MPT|F|5120|/lib/ssd1306.py
                MPT|F|42|/main.py
                """;

        assertThat(BoardFileListingParser.parse(output)).containsExactly(
                new BoardFile("/boot.py", false, 139),
                new BoardFile("/lib", true, 0),
                new BoardFile("/lib/ssd1306.py", false, 5120),
                new BoardFile("/main.py", false, 42));
    }

    @Test
    void ignoresLinesThatAreNotPartOfTheListing() {
        String output = """
                Connected to MicroPython at COM3
                MPT|F|10|/a.py
                MPT|F|not-a-number|/broken.py
                MPT|incomplete
                Traceback (most recent call last):
                """;

        assertThat(BoardFileListingParser.parse(output)).containsExactly(new BoardFile("/a.py", false, 10));
    }

    @Test
    void keepsPipeCharactersInsideFileNames() {
        assertThat(BoardFileListingParser.parse("MPT|F|1|/odd|name.txt"))
                .containsExactly(new BoardFile("/odd|name.txt", false, 1));
    }

    @Test
    void anEmptyBoardHasNoEntries() {
        assertThat(BoardFileListingParser.parse("")).isEmpty();
    }
}
