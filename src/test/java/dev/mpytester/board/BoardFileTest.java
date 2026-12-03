package dev.mpytester.board;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BoardFileTest {

    @Test
    void nameAndParentAreDerivedFromThePath() {
        BoardFile file = new BoardFile("/lib/umqtt/simple.py", false, 1200);

        assertThat(file.name()).isEqualTo("simple.py");
        assertThat(file.parentPath()).isEqualTo("/lib/umqtt");
        assertThat(file.targetDirectory()).isEqualTo("/lib/umqtt");
    }

    @Test
    void topLevelEntriesBelongToTheRoot() {
        assertThat(new BoardFile("/boot.py", false, 139).parentPath()).isEqualTo("/");
    }

    @Test
    void directoriesAreTheirOwnTarget() {
        assertThat(new BoardFile("/lib", true, 0).targetDirectory()).isEqualTo("/lib");
    }

    @Test
    void rootIsNamedSlash() {
        assertThat(BoardFile.root().isRoot()).isTrue();
        assertThat(BoardFile.root().name()).isEqualTo("/");
        assertThat(BoardFile.root().parentPath()).isEqualTo("/");
    }
}
