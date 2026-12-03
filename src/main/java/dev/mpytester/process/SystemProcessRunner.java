package dev.mpytester.process;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@link ProcessRunner} backed by {@link ProcessBuilder}. */
public final class SystemProcessRunner implements ProcessRunner {

    private static final Logger LOG = LoggerFactory.getLogger(SystemProcessRunner.class);

    @Override
    public ProcessResult run(List<String> command, Duration timeout, Consumer<String> lineListener)
            throws IOException, InterruptedException {
        LOG.debug("Running {}", command);

        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        // Make Python flush its output immediately and always speak UTF-8.
        builder.environment().put("PYTHONUNBUFFERED", "1");
        builder.environment().put("PYTHONIOENCODING", "utf-8");

        Process process = builder.start();
        process.getOutputStream().close(); // the child never gets interactive input

        StringBuilder output = new StringBuilder();
        Thread pump = Thread.ofVirtual()
                .name("process-output-pump")
                .start(() -> pumpOutput(process, output, lineListener));
        try {
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                throw new IOException("Process timed out after " + timeout.toSeconds() + " s: " + command);
            }
            pump.join();
        } catch (InterruptedException e) {
            process.destroyForcibly();
            throw e;
        }
        synchronized (output) {
            return new ProcessResult(process.exitValue(), output.toString());
        }
    }

    /**
     * Reads the process output splitting on both {@code \n} and {@code \r}: tools such as esptool
     * redraw their progress indicator with carriage returns only.
     */
    private static void pumpOutput(Process process, StringBuilder output, Consumer<String> lineListener) {
        StringBuilder line = new StringBuilder();
        try (Reader reader = new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)) {
            int value;
            while ((value = reader.read()) != -1) {
                char c = (char) value;
                if (c == '\n' || c == '\r') {
                    emit(line, output, lineListener);
                } else {
                    line.append(c);
                }
            }
        } catch (IOException e) {
            LOG.debug("Process output stream closed: {}", e.getMessage());
        }
        emit(line, output, lineListener);
    }

    private static void emit(StringBuilder line, StringBuilder output, Consumer<String> lineListener) {
        if (line.isEmpty()) {
            return;
        }
        String text = line.toString();
        line.setLength(0);
        synchronized (output) {
            output.append(text).append('\n');
        }
        lineListener.accept(text);
    }
}
