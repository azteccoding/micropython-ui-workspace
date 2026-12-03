package dev.mpytester.flash;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ChipFamilyTest {

    @ParameterizedTest
    @CsvSource({
        "ESP32-D0WD-V3 (revision v3.1), ESP32",
        "ESP32-PICO-D4 (revision v1.0), ESP32",
        "ESP32-U4WDH, ESP32",
        "ESP32, ESP32",
        "ESP8266EX, ESP8266",
        "ESP8285, ESP8266",
        "ESP32-S2FNR2 (revision v1.0), ESP32_S2",
        "ESP32-S3 (QFN56) (revision v0.2), ESP32_S3",
        "ESP32-C3 (QFN32) (revision v0.4), ESP32_C3",
        "ESP32-C6FH4 (QFN32), ESP32_C6",
        "ESP32-H2, ESP32_H2",
        "ESP32-P4, ESP32_P4",
    })
    void recognisesEsptoolChipDescriptions(String description, ChipFamily expected) {
        assertThat(ChipFamily.fromChipDescription(description)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ESP32-C61", "ESP32-H21", "ESP32-E22", "STM32F405", ""})
    void rejectsUnsupportedChips(String description) {
        assertThat(ChipFamily.fromChipDescription(description)).isEmpty();
    }

    @Test
    void offsetsMatchTheMicroPythonInstallationInstructions() {
        assertThat(ChipFamily.ESP32.firmwareOffset()).isEqualTo(0x1000);
        assertThat(ChipFamily.ESP32_S2.firmwareOffset()).isEqualTo(0x1000);
        assertThat(ChipFamily.ESP32_S3.firmwareOffset()).isZero();
        assertThat(ChipFamily.ESP32_C3.firmwareOffset()).isZero();
        assertThat(ChipFamily.ESP32_C5.firmwareOffset()).isEqualTo(0x2000);
        assertThat(ChipFamily.ESP32_P4.firmwareOffset()).isEqualTo(0x2000);
        assertThat(ChipFamily.ESP8266.firmwareOffset()).isZero();
    }
}
