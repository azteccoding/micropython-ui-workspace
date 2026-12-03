package dev.mpytester.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class MessagesTest {

    private static Properties load(String resource) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = MessagesTest.class.getResourceAsStream(resource)) {
            properties.load(new InputStreamReader(Objects.requireNonNull(in, resource), StandardCharsets.UTF_8));
        }
        return properties;
    }

    /** Guards against adding a text to one language and forgetting the other. */
    @Test
    void everyLanguageDefinesTheSameKeys() throws IOException {
        Properties english = load("/dev/mpytester/messages.properties");
        Properties spanish = load("/dev/mpytester/messages_es.properties");

        assertThat(spanish.keySet()).containsExactlyInAnyOrderElementsOf(english.keySet());
    }

    @Test
    void formatsArguments() {
        assertThat(Messages.get("environment.state.ready", "C:\\venv")).endsWith("C:\\venv");
    }

    @Test
    void missingKeysAreVisibleInsteadOfThrowing() {
        assertThat(Messages.get("no.such.key")).isEqualTo("!no.such.key!");
    }
}
