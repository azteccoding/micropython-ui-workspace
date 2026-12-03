package dev.mpytester.process;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Runs the JVM's own {@code java} launcher, the only executable guaranteed to exist everywhere. */
class SystemProcessRunnerTest {

    private static final String JAVA = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final SystemProcessRunner runner = new SystemProcessRunner();

    @Test
    void capturesOutputAndExitCode() throws Exception {
        List<String> lines = new ArrayList<>();

        ProcessResult result = runner.run(List.of(JAVA, "-version"), TIMEOUT, lines::add);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.output()).contains("version");
        assertThat(lines).isNotEmpty();
        assertThat(String.join("\n", lines) + "\n").isEqualTo(result.output());
    }

    @Test
    void reportsFailingExitCode() throws Exception {
        ProcessResult result = runner.run(List.of(JAVA, "--no-such-option"), TIMEOUT);

        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void missingExecutableThrowsIoException() {
        assertThatThrownBy(() -> runner.run(List.of("this-program-does-not-exist-42"), TIMEOUT))
                .isInstanceOf(IOException.class);
    }
}
