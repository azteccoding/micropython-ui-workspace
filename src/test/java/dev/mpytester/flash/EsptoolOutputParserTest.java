package dev.mpytester.flash;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class EsptoolOutputParserTest {

    @Test
    void readsChipTypeFromEsptool5Output() {
        String output = """
                esptool v5.7.0
                Connected to ESP32 on COM3:
                Chip type:          ESP32-D0WD-V3 (revision v3.1)
                Features:           Wi-Fi, BT, Dual Core + LP Core, 240MHz
                """;

        assertThat(EsptoolOutputParser.parseChipDescription(output)).contains("ESP32-D0WD-V3 (revision v3.1)");
    }

    @Test
    void readsChipTypeFromEsptool4Output() {
        String output = """
                Detecting chip type... ESP8266
                Chip is ESP8266EX
                Features: WiFi
                """;

        assertThat(EsptoolOutputParser.parseChipDescription(output)).contains("ESP8266EX");
    }

    @Test
    void returnsEmptyWhenNoChipIsReported() {
        assertThat(EsptoolOutputParser.parseChipDescription("A fatal error occurred: Failed to connect")).isEmpty();
    }

    @Test
    void readsProgressPercentages() {
        assertThat(EsptoolOutputParser.parseProgress("Writing at 0x0005a000 [=====>    ]  45.3% 294912/651264 bytes...")
                .orElseThrow()).isCloseTo(0.453, within(1e-9));
        assertThat(EsptoolOutputParser.parseProgress("Writing at 0x00001000... (100 %)").orElseThrow()).isEqualTo(1.0);
    }

    @Test
    void linesWithoutPercentageCarryNoProgress() {
        assertThat(EsptoolOutputParser.parseProgress("Hash of data verified.")).isEmpty();
    }
}
