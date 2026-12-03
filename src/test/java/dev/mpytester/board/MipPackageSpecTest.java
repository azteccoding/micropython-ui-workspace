package dev.mpytester.board;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MipPackageSpecTest {

    @ParameterizedTest
    @CsvSource({
        "umqtt.simple, umqtt.simple",
        "' aioble '    , aioble",
        "github:peterhinch/micropython-mqtt, github:peterhinch/micropython-mqtt",
        "https://github.com/peterhinch/micropython-mqtt, github:peterhinch/micropython-mqtt",
        "https://github.com/peterhinch/micropython-mqtt.git, github:peterhinch/micropython-mqtt",
        "https://github.com/peterhinch/micropython-mqtt/tree/dev, github:peterhinch/micropython-mqtt@dev",
        "https://example.com/driver.py, https://example.com/driver.py",
    })
    void normalisesLibraryReferences(String input, String expected) {
        assertThat(MipPackageSpec.normalize(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "--target /", "two words"})
    void rejectsInvalidInput(String input) {
        assertThatThrownBy(() -> MipPackageSpec.normalize(input)).isInstanceOf(IllegalArgumentException.class);
    }
}
