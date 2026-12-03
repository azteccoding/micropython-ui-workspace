package dev.mpytester.firmware;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FirmwareFileNameTest {

    @Test
    void parsesAReleaseOfTheDefaultVariant() {
        FirmwareFileName name = FirmwareFileName.parse("ESP32_GENERIC-20260824-v1.29.0.bin").orElseThrow();

        assertThat(name.boardId()).isEqualTo("ESP32_GENERIC");
        assertThat(name.variant()).isEmpty();
        assertThat(name.buildDate()).isEqualTo(LocalDate.of(2026, 8, 24));
        assertThat(name.version()).isEqualTo("v1.29.0");
        assertThat(name.isPreview()).isFalse();
    }

    @Test
    void parsesTheVariant() {
        FirmwareFileName name = FirmwareFileName.parse("ESP8266_GENERIC-FLASH_2M_ROMFS-20260824-v1.29.0.bin")
                .orElseThrow();

        assertThat(name.boardId()).isEqualTo("ESP8266_GENERIC");
        assertThat(name.variant()).isEqualTo("FLASH_2M_ROMFS");
    }

    @Test
    void recognisesPreviewBuilds() {
        FirmwareFileName name = FirmwareFileName
                .parse("ESP8266_GENERIC-20261123-v1.30.0-preview.318.g1c8e397688.dirty.bin").orElseThrow();

        assertThat(name.version()).isEqualTo("v1.30.0-preview.318.g1c8e397688.dirty");
        assertThat(name.isPreview()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "ESP32_GENERIC_S3-20260824-v1.29.0.uf2",
        "ESP32_GENERIC-20260824-v1.29.0.app-bin",
        "ESP32_GENERIC-20261399-v1.29.0.bin",
        "my-own-build.bin",
    })
    void rejectsNamesOutsideTheOfficialScheme(String fileName) {
        assertThat(FirmwareFileName.parse(fileName)).isEmpty();
    }
}
