package dev.mpytester.terminal;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class Utf8StreamDecoderTest {

    private final Utf8StreamDecoder decoder = new Utf8StreamDecoder();

    @Test
    void decodesPlainAscii() {
        assertThat(decoder.decode(">>> ".getBytes(StandardCharsets.UTF_8))).isEqualTo(">>> ");
    }

    @Test
    void keepsAnIncompleteCharacterUntilTheRestArrives() {
        byte[] bytes = "año".getBytes(StandardCharsets.UTF_8); // 'ñ' takes two bytes
        byte[] firstChunk = Arrays.copyOfRange(bytes, 0, 2);   // 'a' + first half of 'ñ'
        byte[] secondChunk = Arrays.copyOfRange(bytes, 2, bytes.length);

        assertThat(decoder.decode(firstChunk)).isEqualTo("a");
        assertThat(decoder.decode(secondChunk)).isEqualTo("ño");
    }

    @Test
    void replacesInvalidBytesInsteadOfFailing() {
        // Boot ROM noise at another baud rate is not valid UTF-8.
        String decoded = decoder.decode(new byte[] {'o', 'k', (byte) 0xFF, '!'});

        assertThat(decoded).isEqualTo("ok\uFFFD!");
    }
}
