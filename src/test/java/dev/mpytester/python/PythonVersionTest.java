package dev.mpytester.python;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PythonVersionTest {

    @Test
    void parsesVersionBanner() {
        assertThat(PythonVersion.parse("Python 3.12.4\n")).contains(new PythonVersion(3, 12, 4));
    }

    @Test
    void parsesVersionWithoutPatchNumber() {
        assertThat(PythonVersion.parse("Python 3.13")).contains(new PythonVersion(3, 13, 0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Python was not found; run without arguments to install from the Microsoft Store"})
    void rejectsTextThatIsNotAVersion(String output) {
        assertThat(PythonVersion.parse(output)).isEmpty();
    }

    @Test
    void comparesNumerically() {
        PythonVersion minimum = new PythonVersion(3, 10, 0);

        assertThat(new PythonVersion(3, 10, 0).isAtLeast(minimum)).isTrue();
        assertThat(new PythonVersion(3, 9, 18).isAtLeast(minimum)).isFalse();
        assertThat(new PythonVersion(2, 7, 18).isAtLeast(minimum)).isFalse();
        assertThat(new PythonVersion(4, 0, 0).isAtLeast(minimum)).isTrue();
    }
}
